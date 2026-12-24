import Foundation
import SwiftyTube

struct HomeFeedResult {
    let chips: [HomeMoodChip]
    let quickPicks: [Track]
    let shelves: [MusicShelf]
}

final class YouTubeMusicService {
    static let shared = YouTubeMusicService()

    private let tube = InnerTubeClient(config: .music)
    private let poTokenSessionId = UUID().uuidString
    private var initializedLocale = false

    private init() {}

    func warmUp() {
        CipherExecutor.shared.prewarm(allowNetwork: true)
        PoTokenGenerator.shared.prewarm()
        Task {
            await ensureLocale()
        }
    }

    private func ensureLocale() async {
        guard !initializedLocale else { return }
        initializedLocale = true
        let region = Locale.current.region?.identifier ?? "IN"
        await tube.updateLocale(YouTubeLocale(gl: region, hl: "en"))
    }

    func fetchHome(chipParams: String? = nil) async -> HomeFeedResult {
        await ensureLocale()
        var chips: [HomeMoodChip] = []
        var shelves: [MusicShelf] = []

        do {
            let pageNode = try await tube.browseNode(browseId: "FEmusic_home", params: chipParams)
            if let page = YouTubeMusicHomeParser.page(in: pageNode) {
                if chipParams == nil {
                    chips = page.chips.compactMap { chip in
                        guard !chip.title.isEmpty else { return nil }
                        return HomeMoodChip(id: chip.params ?? chip.title, title: chip.title, params: chip.params)
                    }
                }
                shelves = page.sections.compactMap { section in
                    let cards = section.items.compactMap(Self.card(from:))
                    return cards.isEmpty ? nil : MusicShelf(id: section.title, title: section.title, items: cards)
                }
            }
        } catch {
            // Fall through to live search shelves so Home is always populated when signed out.
        }

        if shelves.isEmpty {
            let fallbackQueries: [(String, String)] = chipParams == nil
                ? [
                    ("Trending in India", "Trending Hindi Bollywood songs 2026"),
                    ("Punjabi Hits", "Punjabi top hits songs"),
                    ("Global Top Songs", "Global top pop hits 2026"),
                    ("Chill & Lo-fi", "Chill lo-fi Hindi English songs")
                ]
                : [("Top Picks", "Popular Hindi English songs")]

            for (title, query) in fallbackQueries {
                let tracks = await searchSongs(query: query, limit: 12)
                if !tracks.isEmpty {
                    let cards = tracks.map {
                        ShelfCard(
                            id: "\(title)-\($0.id)",
                            title: $0.title,
                            subtitle: $0.artist,
                            thumbnailUrl: $0.highResArtworkUrl,
                            track: $0,
                            browseId: nil,
                            isArtist: false
                        )
                    }
                    shelves.append(MusicShelf(id: title, title: title, items: cards))
                }
            }
        }

        var seen = Set<String>()
        var quickPicks: [Track] = []
        for shelf in shelves {
            for item in shelf.items {
                if let track = item.track, seen.insert(track.id).inserted {
                    quickPicks.append(track)
                    if quickPicks.count >= 8 { break }
                }
            }
            if quickPicks.count >= 8 { break }
        }

        return HomeFeedResult(chips: chips, quickPicks: quickPicks, shelves: shelves)
    }

    func searchSongs(query: String, limit: Int = 25) async -> [Track] {
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return [] }
        await ensureLocale()
        do {
            let node = try await tube.musicSearchNode(query: trimmed, filter: .songs)
            let parsed = YouTubeMusicShelfParser.songs(in: node)
            if !parsed.isEmpty {
                return parsed.prefix(limit).map(Self.track(from:))
            }
            let fallbackNode = try await tube.musicSearchNode(query: trimmed)
            return YouTubeMusicShelfParser.songs(in: fallbackNode).prefix(limit).map(Self.track(from:))
        } catch {
            return []
        }
    }

    func fetchCollectionTracks(browseId: String) async -> [Track] {
        await ensureLocale()
        do {
            let page = try await tube.browseNode(browseId: browseId)
            if browseId.hasPrefix("MPRE") {
                let album = YouTubeMusicAlbumParser.page(in: page)
                if !album.songs.isEmpty {
                    return album.songs.map { song in
                        Track(
                            id: song.videoId,
                            title: song.title,
                            artist: song.artists.map(\.name).joined(separator: ", ").ifEmpty("Unknown artist"),
                            album: album.title ?? song.album,
                            durationSeconds: song.duration,
                            thumbnailUrl: song.thumbnailUrl ?? album.thumbnailUrl ?? ArtworkURLs.fallback(for: song.videoId),
                            browseId: nil
                        )
                    }
                }
            }
            return YouTubeMusicShelfParser.songs(in: page).map(Self.track(from:))
        } catch {
            return []
        }
    }

    func fetchRadioQueue(for track: Track) async -> [Track] {
        await ensureLocale()
        do {
            let node = try await tube.musicQueueNode(videoId: track.id, playlistId: "RDAMVM\(track.id)")
            let parsed = YouTubeMusicQueueParser.queue(in: node)
            let merged = (parsed.items + parsed.autoplay).filter { $0.videoId != track.id }
            var seen = Set<String>()
            return merged.compactMap { song in
                guard seen.insert(song.videoId).inserted else { return nil }
                return Self.track(from: song)
            }
        } catch {
            return []
        }
    }

    func resolvePlayableURL(videoId: String) async throws -> URL {
        await ensureLocale()
        var request = StreamResolveRequest.playback(videoId: videoId)
        request.options.audioQuality = .high
        request.policy = FallbackPolicy(
            useCache: true,
            storeInCache: true,
            validateStreams: true,
            expiredCacheFallback: true,
            preferAAC: true,
            trustRecentlyValidatedClients: true
        )
        var providers = StreamResolveProviders.live
        let sessionId = poTokenSessionId
        providers.poTokenProvider = { id in
            try? await PoTokenGenerator.shared.generate(videoId: id, sessionId: sessionId)
        }
        let result = try await StreamFallback.resolveFirstValid(request, using: tube, providers: providers)
        if result.mimeType.lowercased().contains("webm"), let muxed = result.muxedStreamUrl, let url = URL(string: muxed) {
            return url
        }
        guard let url = URL(string: result.streamUrl) else {
            throw URLError(.badURL)
        }
        return url
    }

    func reportStreamFailure(videoId: String) async {
        await StreamFallback.streamFailed(videoId: videoId, using: tube)
    }

    func fetchLyrics(for track: Track) async -> (lines: [LyricLine], isSynced: Bool) {
        await ensureLocale()
        if let ytLyrics = try? await tube.youTubeMusicLyrics(videoId: track.id) {
            if ytLyrics.isSynced {
                let lines = ytLyrics.lines.enumerated().map { idx, line in
                    LyricLine(id: idx, startTime: line.start, text: line.text)
                }
                return (lines, true)
            }
        }

        // Fall back to LRCLIB for free time-synced lyrics.
        var components = URLComponents(string: "https://lrclib.net/api/get")!
        components.queryItems = [
            URLQueryItem(name: "track_name", value: track.title),
            URLQueryItem(name: "artist_name", value: track.artist.components(separatedBy: ",").first?.trimmingCharacters(in: .whitespaces) ?? track.artist)
        ]
        if let url = components.url,
           let (data, response) = try? await URLSession.shared.data(from: url),
           let http = response as? HTTPURLResponse, http.statusCode == 200,
           let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            if let synced = json["syncedLyrics"] as? String, !synced.isEmpty {
                let parsed = Self.parseLRC(synced)
                if !parsed.isEmpty { return (parsed, true) }
            }
            if let plain = json["plainLyrics"] as? String, !plain.isEmpty {
                let lines = plain.components(separatedBy: .newlines).enumerated().compactMap { idx, raw -> LyricLine? in
                    let text = raw.trimmingCharacters(in: .whitespaces)
                    return text.isEmpty ? nil : LyricLine(id: idx, startTime: 0, text: text)
                }
                return (lines, false)
            }
        }

        if let ytLyrics = try? await tube.youTubeMusicLyrics(videoId: track.id), !ytLyrics.text.isEmpty {
            let lines = ytLyrics.text.components(separatedBy: .newlines).enumerated().compactMap { idx, raw -> LyricLine? in
                let text = raw.trimmingCharacters(in: .whitespaces)
                return text.isEmpty ? nil : LyricLine(id: idx, startTime: 0, text: text)
            }
            return (lines, false)
        }

        return ([], false)
    }

    private static func parseLRC(_ lrc: String) -> [LyricLine] {
        let pattern = #"\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\](.*)"#
        guard let regex = try? NSRegularExpression(pattern: pattern) else { return [] }
        var lines: [LyricLine] = []
        for rawLine in lrc.components(separatedBy: .newlines) {
            let ns = rawLine as NSString
            guard let match = regex.firstMatch(in: rawLine, range: NSRange(location: 0, length: ns.length)) else { continue }
            let mins = Double(ns.substring(with: match.range(at: 1))) ?? 0
            let secs = Double(ns.substring(with: match.range(at: 2))) ?? 0
            var frac = 0.0
            if match.range(at: 3).location != NSNotFound {
                let fracStr = ns.substring(with: match.range(at: 3))
                frac = (Double(fracStr) ?? 0) / pow(10.0, Double(fracStr.count))
            }
            let text = ns.substring(with: match.range(at: 4)).trimmingCharacters(in: .whitespaces)
            if !text.isEmpty {
                lines.append(LyricLine(id: lines.count, startTime: mins * 60 + secs + frac, text: text))
            }
        }
        return lines.sorted { $0.startTime < $1.startTime }
    }

    private static func track(from song: ParsedSong) -> Track {
        Track(
            id: song.videoId,
            title: song.title,
            artist: song.artists.joined(separator: ", ").ifEmpty("Unknown artist"),
            album: song.album,
            durationSeconds: song.duration,
            thumbnailUrl: song.thumbnailUrl ?? ArtworkURLs.fallback(for: song.videoId),
            browseId: nil
        )
    }

    private static func card(from item: YouTubeMusicItem) -> ShelfCard? {
        switch item {
        case .song(let song):
            let artist = song.artists.map(\.name).joined(separator: ", ").ifEmpty("Song")
            let track = Track(
                id: song.videoId,
                title: song.title,
                artist: artist,
                album: song.album,
                durationSeconds: song.duration,
                thumbnailUrl: song.thumbnailUrl ?? ArtworkURLs.fallback(for: song.videoId),
                browseId: nil
            )
            return ShelfCard(
                id: "song-\(song.videoId)",
                title: song.title,
                subtitle: artist,
                thumbnailUrl: track.highResArtworkUrl,
                track: track,
                browseId: nil,
                isArtist: false
            )
        case .album(let album):
            let artist = album.artists.map(\.name).joined(separator: ", ").ifEmpty("Album")
            return ShelfCard(
                id: "album-\(album.browseId)",
                title: album.title,
                subtitle: artist,
                thumbnailUrl: album.thumbnailUrl,
                track: nil,
                browseId: album.browseId,
                isArtist: false
            )
        case .playlist(let playlist):
            return ShelfCard(
                id: "playlist-\(playlist.browseId)",
                title: playlist.title,
                subtitle: playlist.author ?? "Playlist",
                thumbnailUrl: playlist.thumbnailUrl,
                track: nil,
                browseId: playlist.browseId,
                isArtist: false
            )
        case .artist(let artist):
            return ShelfCard(
                id: "artist-\(artist.browseId)",
                title: artist.name,
                subtitle: "Artist",
                thumbnailUrl: artist.thumbnailUrl,
                track: nil,
                browseId: artist.browseId,
                isArtist: true
            )
        case .episode(let episode):
            let track = Track(
                id: episode.videoId,
                title: episode.title,
                artist: episode.publishDate ?? "Podcast",
                album: nil,
                durationSeconds: episode.duration,
                thumbnailUrl: episode.thumbnailUrl ?? ArtworkURLs.fallback(for: episode.videoId),
                browseId: nil
            )
            return ShelfCard(
                id: "ep-\(episode.videoId)",
                title: episode.title,
                subtitle: track.artist,
                thumbnailUrl: track.highResArtworkUrl,
                track: track,
                browseId: nil,
                isArtist: false
            )
        case .podcast:
            return nil
        }
    }
}

private extension String {
    func ifEmpty(_ fallback: String) -> String {
        isEmpty ? fallback : self
    }
}
