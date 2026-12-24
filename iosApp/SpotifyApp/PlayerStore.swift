import AVFoundation
import MediaPlayer
import SwiftUI
import UIKit

@MainActor
final class PlayerStore: ObservableObject {
    @Published var selectedTab: AppTab = .home
    @Published var isNowPlayingPresented = false
    @Published var showHistorySheet = false
    @Published var showSettingsSheet = false

    // Home feed
    @Published var homeChips: [HomeMoodChip] = []
    @Published var selectedChip: HomeMoodChip?
    @Published var quickPicks: [Track] = []
    @Published var shelves: [MusicShelf] = []
    @Published var isLoadingHome = false

    // Playback state
    @Published var currentTrack: Track?
    @Published var playbackSource: String = "YouTube Music"
    @Published var queue: [Track] = []
    @Published var queueIndex: Int = 0
    @Published var isPlaying = false
    @Published var isBuffering = false
    @Published var currentTime: Double = 0
    @Published var duration: Double = 1
    @Published var shuffleEnabled = false
    @Published var repeatMode: RepeatMode = .off
    @Published var playbackError: String?
    @Published var accentColor: Color = Color(hex: 0x2E3757)

    // Lyrics
    @Published var lyricsLines: [LyricLine] = []
    @Published var lyricsSynced = false
    @Published var isLoadingLyrics = false

    // Library persistence
    @Published var likedTracks: [Track] = []
    @Published var historyTracks: [Track] = []
    @Published var playlists: [SavedPlaylist] = []

    private var player: AVPlayer?
    private var timeObserver: Any?
    private var endObserver: NSObjectProtocol?
    private var failObserver: NSObjectProtocol?
    private var statusObservation: NSKeyValueObservation?
    private var playbackTask: Task<Void, Never>?
    private var artworkTask: Task<Void, Never>?
    private var lyricsTask: Task<Void, Never>?
    private var retryCount = 0

    private let likedKey = "spotify_liked_tracks_v1"
    private let historyKey = "spotify_history_tracks_v1"
    private let playlistsKey = "spotify_playlists_v1"

    init() {
        loadPersistence()
        configureAudioSession()
        configureRemoteCommands()
        YouTubeMusicService.shared.warmUp()
        Task {
            await loadHome(chip: nil)
        }
    }

    var progress: Double {
        guard duration > 0 else { return 0 }
        return min(max(currentTime / duration, 0), 1)
    }

    func loadHome(chip: HomeMoodChip?) async {
        selectedChip = chip
        isLoadingHome = true
        let feed = await YouTubeMusicService.shared.fetchHome(chipParams: chip?.params)
        if chip == nil && !feed.chips.isEmpty {
            homeChips = feed.chips
        }
        quickPicks = feed.quickPicks
        shelves = feed.shelves
        isLoadingHome = false
    }

    func playTrack(_ track: Track, in contextQueue: [Track]? = nil, source: String = "YouTube Music") {
        playbackSource = source
        if let contextQueue, !contextQueue.isEmpty {
            queue = contextQueue
            queueIndex = contextQueue.firstIndex(where: { $0.id == track.id }) ?? 0
        } else if let idx = queue.firstIndex(where: { $0.id == track.id }) {
            queueIndex = idx
        } else {
            queue = [track]
            queueIndex = 0
        }

        currentTrack = track
        retryCount = 0
        startPlayback(for: track)
        recordHistory(track)
        loadArtworkAccent(for: track)
        loadLyrics(for: track)

        if queue.count <= 2 {
            Task {
                let radio = await YouTubeMusicService.shared.fetchRadioQueue(for: track)
                if !radio.isEmpty && self.currentTrack?.id == track.id {
                    var existing = Set(self.queue.map(\.id))
                    let extra = radio.filter { existing.insert($0.id).inserted }
                    self.queue.append(contentsOf: extra)
                }
            }
        }
    }

    func openCard(_ card: ShelfCard, source: String) {
        if let track = card.track {
            let related = shelves.first(where: { $0.title == source })?.items.compactMap(\.track)
            playTrack(track, in: related, source: source)
            return
        }
        guard let browseId = card.browseId else { return }
        playbackSource = card.title
        Task {
            let tracks = await YouTubeMusicService.shared.fetchCollectionTracks(browseId: browseId)
            if let first = tracks.first {
                playTrack(first, in: tracks, source: card.title)
            }
        }
    }

    private func startPlayback(for track: Track) {
        playbackTask?.cancel()
        cleanupPlayerObservers()
        player?.pause()
        isPlaying = false
        isBuffering = true
        playbackError = nil
        currentTime = 0
        duration = max(Double(track.durationSeconds), 1)
        updateNowPlayingInfo(track: track, artwork: nil)

        playbackTask = Task {
            do {
                let streamURL = try await YouTubeMusicService.shared.resolvePlayableURL(videoId: track.id)
                guard !Task.isCancelled else { return }
                let asset = AVURLAsset(url: streamURL)
                let item = AVPlayerItem(asset: asset)
                let newPlayer = AVPlayer(playerItem: item)
                newPlayer.automaticallyWaitsToMinimizeStalling = true
                self.player = newPlayer
                attachObservers(to: newPlayer, item: item, track: track)
                newPlayer.play()
                self.isPlaying = true
                self.isBuffering = false
                self.updateNowPlayingInfo(track: track, artwork: nil)
                self.loadLockScreenArtwork(for: track)
            } catch {
                guard !Task.isCancelled else { return }
                self.isBuffering = false
                self.isPlaying = false
                self.playbackError = "Couldn't load stream. Tap play to retry."
            }
        }
    }

    func togglePlayPause() {
        guard let track = currentTrack else { return }
        if player == nil {
            startPlayback(for: track)
            return
        }
        if isPlaying {
            player?.pause()
            isPlaying = false
        } else {
            configureAudioSession()
            player?.play()
            isPlaying = true
        }
        updateNowPlayingInfo(track: track, artwork: nil)
    }

    func seek(to fraction: Double) {
        let clamped = min(max(fraction, 0), 1)
        let targetSeconds = clamped * duration
        currentTime = targetSeconds
        let cmTime = CMTime(seconds: targetSeconds, preferredTimescale: 600)
        player?.seek(to: cmTime, toleranceBefore: .zero, toleranceAfter: .zero)
        if let track = currentTrack {
            updateNowPlayingInfo(track: track, artwork: nil)
        }
    }

    func skipNext() {
        guard !queue.isEmpty else { return }
        if repeatMode == .one, let track = currentTrack {
            seek(to: 0)
            player?.play()
            isPlaying = true
            updateNowPlayingInfo(track: track, artwork: nil)
            return
        }
        if shuffleEnabled && queue.count > 1 {
            var nextIdx = Int.random(in: 0..<queue.count)
            if nextIdx == queueIndex { nextIdx = (nextIdx + 1) % queue.count }
            queueIndex = nextIdx
        } else if queueIndex + 1 < queue.count {
            queueIndex += 1
        } else if repeatMode == .all {
            queueIndex = 0
        } else {
            isPlaying = false
            return
        }
        let nextTrack = queue[queueIndex]
        currentTrack = nextTrack
        retryCount = 0
        startPlayback(for: nextTrack)
        recordHistory(nextTrack)
        loadArtworkAccent(for: nextTrack)
        loadLyrics(for: nextTrack)
    }

    func skipPrevious() {
        guard !queue.isEmpty else { return }
        if currentTime > 3.0 {
            seek(to: 0)
            return
        }
        if queueIndex > 0 {
            queueIndex -= 1
        } else if repeatMode == .all {
            queueIndex = queue.count - 1
        } else {
            seek(to: 0)
            return
        }
        let prev = queue[queueIndex]
        currentTrack = prev
        retryCount = 0
        startPlayback(for: prev)
        recordHistory(prev)
        loadArtworkAccent(for: prev)
        loadLyrics(for: prev)
    }

    func toggleShuffle() {
        shuffleEnabled.toggle()
    }

    func cycleRepeat() {
        repeatMode = repeatMode.next()
    }

    func isLiked(_ track: Track) -> Bool {
        likedTracks.contains(where: { $0.id == track.id })
    }

    func toggleLike(_ track: Track) {
        if let idx = likedTracks.firstIndex(where: { $0.id == track.id }) {
            likedTracks.remove(at: idx)
        } else {
            likedTracks.insert(track, at: 0)
        }
        save(likedTracks, key: likedKey)
    }

    func createPlaylist(name: String) {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        playlists.insert(SavedPlaylist(name: trimmed), at: 0)
        save(playlists, key: playlistsKey)
    }

    func addTrack(_ track: Track, toPlaylistId playlistId: String) {
        guard let idx = playlists.firstIndex(where: { $0.id == playlistId }) else { return }
        if !playlists[idx].tracks.contains(where: { $0.id == track.id }) {
            playlists[idx].tracks.append(track)
            save(playlists, key: playlistsKey)
        }
    }

    func deletePlaylist(id: String) {
        playlists.removeAll(where: { $0.id == id })
        save(playlists, key: playlistsKey)
    }

    func clearHistory() {
        historyTracks = []
        save(historyTracks, key: historyKey)
    }

    private func recordHistory(_ track: Track) {
        historyTracks.removeAll(where: { $0.id == track.id })
        historyTracks.insert(track, at: 0)
        if historyTracks.count > 60 {
            historyTracks = Array(historyTracks.prefix(60))
        }
        save(historyTracks, key: historyKey)
    }

    private func loadArtworkAccent(for track: Track) {
        artworkTask?.cancel()
        if let cached = ArtworkColorExtractor.cachedColor(for: track.highResArtworkUrl) {
            accentColor = cached
            return
        }
        artworkTask = Task {
            let color = await ArtworkColorExtractor.extractColor(from: track.highResArtworkUrl)
            guard !Task.isCancelled, self.currentTrack?.id == track.id else { return }
            withAnimation(.easeInOut(duration: 0.45)) {
                self.accentColor = color
            }
        }
    }

    private func loadLyrics(for track: Track) {
        lyricsTask?.cancel()
        lyricsLines = []
        lyricsSynced = false
        isLoadingLyrics = true
        lyricsTask = Task {
            let result = await YouTubeMusicService.shared.fetchLyrics(for: track)
            guard !Task.isCancelled, self.currentTrack?.id == track.id else { return }
            self.lyricsLines = result.lines
            self.lyricsSynced = result.isSynced
            self.isLoadingLyrics = false
        }
    }

    private func attachObservers(to player: AVPlayer, item: AVPlayerItem, track: Track) {
        let interval = CMTime(seconds: 0.25, preferredTimescale: 600)
        timeObserver = player.addPeriodicTimeObserver(forInterval: interval, queue: .main) { [weak self] time in
            guard let self else { return }
            let sec = time.seconds
            if sec.isFinite && sec >= 0 {
                Task { @MainActor in
                    self.currentTime = sec
                    let itemDur = item.duration.seconds
                    if itemDur.isFinite && itemDur > 1 {
                        self.duration = itemDur
                    }
                }
            }
        }

        endObserver = NotificationCenter.default.addObserver(
            forName: .AVPlayerItemDidPlayToEndTime,
            object: item,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor in
                self?.skipNext()
            }
        }

        failObserver = NotificationCenter.default.addObserver(
            forName: .AVPlayerItemFailedToPlayToEndTime,
            object: item,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor in
                await self?.handleStreamFailure(for: track)
            }
        }

        statusObservation = item.observe(\.status, options: [.new]) { [weak self] observed, _ in
            if observed.status == .failed {
                Task { @MainActor in
                    await self?.handleStreamFailure(for: track)
                }
            } else if observed.status == .readyToPlay {
                let d = observed.duration.seconds
                if d.isFinite && d > 1 {
                    Task { @MainActor in
                        self?.duration = d
                        self?.isBuffering = false
                        self?.updateNowPlayingInfo(track: track, artwork: nil)
                    }
                }
            }
        }
    }

    private func handleStreamFailure(for track: Track) async {
        guard currentTrack?.id == track.id else { return }
        if retryCount < 1 {
            retryCount += 1
            await YouTubeMusicService.shared.reportStreamFailure(videoId: track.id)
            startPlayback(for: track)
        } else {
            isBuffering = false
            isPlaying = false
            playbackError = "Stream unavailable. Try another song."
        }
    }

    private func cleanupPlayerObservers() {
        if let timeObserver, let player {
            player.removeTimeObserver(timeObserver)
        }
        timeObserver = nil
        if let endObserver {
            NotificationCenter.default.removeObserver(endObserver)
        }
        endObserver = nil
        if let failObserver {
            NotificationCenter.default.removeObserver(failObserver)
        }
        failObserver = nil
        statusObservation?.invalidate()
        statusObservation = nil
    }

    private func configureAudioSession() {
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playback, mode: .default, policy: .longFormAudio, options: [])
            try session.setActive(true)
        } catch {
            // Audio session activation may fail in simulator environments without audio hardware.
        }
    }

    private func configureRemoteCommands() {
        let center = MPRemoteCommandCenter.shared()
        center.playCommand.addTarget { [weak self] _ in
            Task { @MainActor in
                if self?.isPlaying == false { self?.togglePlayPause() }
            }
            return .success
        }
        center.pauseCommand.addTarget { [weak self] _ in
            Task { @MainActor in
                if self?.isPlaying == true { self?.togglePlayPause() }
            }
            return .success
        }
        center.nextTrackCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.skipNext() }
            return .success
        }
        center.previousTrackCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.skipPrevious() }
            return .success
        }
        center.changePlaybackPositionCommand.addTarget { [weak self] event in
            guard let self, let pos = event as? MPChangePlaybackPositionCommandEvent else {
                return .commandFailed
            }
            Task { @MainActor in
                if self.duration > 0 {
                    self.seek(to: pos.positionTime / self.duration)
                }
            }
            return .success
        }
    }

    private func updateNowPlayingInfo(track: Track, artwork: MPMediaItemArtwork?) {
        var info = MPNowPlayingInfoCenter.default().nowPlayingInfo ?? [:]
        info[MPMediaItemPropertyTitle] = track.title
        info[MPMediaItemPropertyArtist] = track.artist
        if let album = track.album {
            info[MPMediaItemPropertyAlbumTitle] = album
        }
        info[MPMediaItemPropertyPlaybackDuration] = duration
        info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = currentTime
        info[MPNowPlayingInfoPropertyPlaybackRate] = isPlaying ? 1.0 : 0.0
        if let artwork {
            info[MPMediaItemPropertyArtwork] = artwork
        }
        MPNowPlayingInfoCenter.default().nowPlayingInfo = info
    }

    private func loadLockScreenArtwork(for track: Track) {
        guard let urlStr = track.highResArtworkUrl, let url = URL(string: urlStr) else { return }
        Task {
            guard let (data, _) = try? await URLSession.shared.data(from: url),
                  let image = UIImage(data: data),
                  self.currentTrack?.id == track.id else { return }
            let mpArtwork = MPMediaItemArtwork(boundsSize: image.size) { _ in image }
            self.updateNowPlayingInfo(track: track, artwork: mpArtwork)
        }
    }

    private func loadPersistence() {
        likedTracks = load(key: likedKey) ?? []
        historyTracks = load(key: historyKey) ?? []
        playlists = load(key: playlistsKey) ?? []
    }

    private func save<T: Encodable>(_ value: T, key: String) {
        if let data = try? JSONEncoder().encode(value) {
            UserDefaults.standard.set(data, forKey: key)
        }
    }

    private func load<T: Decodable>(key: String) -> T? {
        guard let data = UserDefaults.standard.data(forKey: key) else { return nil }
        return try? JSONDecoder().decode(T.self, from: data)
    }
}
