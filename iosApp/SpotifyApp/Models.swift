import SwiftUI

enum AppTab: String, CaseIterable {
    case home
    case search
    case library

    var title: String {
        switch self {
        case .home: return "Home"
        case .search: return "Search"
        case .library: return "Your Library"
        }
    }

    func icon(selected: Bool) -> String {
        switch self {
        case .home: return selected ? "house.fill" : "house"
        case .search: return "magnifyingglass"
        case .library: return selected ? "books.vertical.fill" : "books.vertical"
        }
    }
}

enum RepeatMode: String, Codable, CaseIterable {
    case off
    case all
    case one

    func next() -> RepeatMode {
        switch self {
        case .off: return .all
        case .all: return .one
        case .one: return .off
        }
    }
}

struct Track: Identifiable, Codable, Hashable {
    let id: String
    let title: String
    let artist: String
    let album: String?
    let durationSeconds: Int
    let thumbnailUrl: String?
    let browseId: String?

    init(
        id: String,
        title: String,
        artist: String,
        album: String? = nil,
        durationSeconds: Int = 0,
        thumbnailUrl: String? = nil,
        browseId: String? = nil
    ) {
        self.id = id
        self.title = title
        self.artist = artist
        self.album = album
        self.durationSeconds = durationSeconds
        self.thumbnailUrl = thumbnailUrl
        self.browseId = browseId
    }

    var highResArtworkUrl: String? {
        guard let url = thumbnailUrl else { return nil }
        if url.contains("lh3.googleusercontent.com") || url.contains("googleusercontent.com") {
            let pattern = "=w\\d+-h\\d+[^&]*"
            if let range = url.range(of: pattern, options: .regularExpression) {
                return url.replacingCharacters(in: range, with: "=w600-h600-l90-rj")
            }
        }
        return url
    }
}

struct ShelfCard: Identifiable, Hashable {
    let id: String
    let title: String
    let subtitle: String
    let thumbnailUrl: String?
    let track: Track?
    let browseId: String?
    let isArtist: Bool
}

struct MusicShelf: Identifiable, Hashable {
    let id: String
    let title: String
    let items: [ShelfCard]
}

struct HomeMoodChip: Identifiable, Hashable {
    let id: String
    let title: String
    let params: String?
}

struct SavedPlaylist: Identifiable, Codable, Hashable {
    let id: String
    var name: String
    var tracks: [Track]
    var createdAt: Date

    init(id: String = UUID().uuidString, name: String, tracks: [Track] = [], createdAt: Date = Date()) {
        self.id = id
        self.name = name
        self.tracks = tracks
        self.createdAt = createdAt
    }
}

struct LyricLine: Identifiable, Hashable {
    let id: Int
    let startTime: Double
    let text: String
}

struct BrowseCategory: Identifiable, Hashable {
    let id: String
    let title: String
    let query: String
    let colorHex: UInt32
    let iconName: String

    static let defaults: [BrowseCategory] = [
        BrowseCategory(id: "bollywood", title: "Bollywood", query: "Bollywood hits songs", colorHex: 0xDC148C, iconName: "sparkles"),
        BrowseCategory(id: "punjabi", title: "Punjabi", query: "Punjabi top hits", colorHex: 0xE8115B, iconName: "flame.fill"),
        BrowseCategory(id: "pop", title: "Pop", query: "Pop hits 2026", colorHex: 0x148A08, iconName: "music.mic"),
        BrowseCategory(id: "hiphop", title: "Hip-Hop", query: "Hip Hop rap hits", colorHex: 0xBC5900, iconName: "waveform"),
        BrowseCategory(id: "chill", title: "Chill", query: "Chill vibes lo-fi songs", colorHex: 0x0D73EC, iconName: "cloud.moon.fill"),
        BrowseCategory(id: "workout", title: "Workout", query: "Workout gym music", colorHex: 0x777777, iconName: "bolt.fill"),
        BrowseCategory(id: "party", title: "Party", query: "Party dance hits", colorHex: 0x8D67AB, iconName: "party.popper.fill"),
        BrowseCategory(id: "romantic", title: "Love", query: "Romantic hindi love songs", colorHex: 0xE91429, iconName: "heart.fill"),
        BrowseCategory(id: "focus", title: "Focus", query: "Focus study instrumental", colorHex: 0x503750, iconName: "headphones"),
        BrowseCategory(id: "devotional", title: "Devotional", query: "Bhakti devotional songs", colorHex: 0xC67B00, iconName: "sun.max.fill"),
        BrowseCategory(id: "indie", title: "Indie", query: "Indian indie acoustic songs", colorHex: 0xE13300, iconName: "guitars.fill"),
        BrowseCategory(id: "retro", title: "90s Hits", query: "90s Bollywood classic songs", colorHex: 0x1E3264, iconName: "opticaldisc.fill")
    ]
}
