import SwiftUI

struct SearchView: View {
    @EnvironmentObject private var store: PlayerStore
    @State private var query = ""
    @State private var results: [Track] = []
    @State private var isSearching = false
    @State private var searchTask: Task<Void, Never>?

    var body: some View {
        ZStack {
            SpotifyTheme.background.ignoresSafeArea()

            ScrollView(.vertical, showsIndicators: false) {
                VStack(alignment: .leading, spacing: 16) {
                    header
                    searchField

                    if !query.trimmingCharacters(in: .whitespaces).isEmpty {
                        resultsSection
                    } else {
                        browseAllSection
                    }
                }
                .padding(.bottom, store.currentTrack == nil ? 96 : 168)
            }
        }
    }

    private var header: some View {
        HStack(spacing: 12) {
            Button {
                store.showSettingsSheet = true
            } label: {
                SpotifyAvatarView(size: 32)
            }
            Text("Search")
                .font(.system(size: 24, weight: .bold))
                .foregroundStyle(.white)
            Spacer()
        }
        .padding(.horizontal, SpotifyTheme.pageGutter)
        .padding(.top, 8)
    }

    private var searchField: some View {
        HStack(spacing: 10) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 18, weight: .semibold))
                .foregroundStyle(Color(hex: 0x121212))

            TextField(
                "",
                text: $query,
                prompt: Text("What do you want to listen to?")
                    .foregroundColor(Color(hex: 0x535353))
            )
            .font(.system(size: 15.5, weight: .medium))
            .foregroundStyle(Color(hex: 0x121212))
            .autocorrectionDisabled()
            .textInputAutocapitalization(.never)
            .submitLabel(.search)
            .onSubmit { triggerSearch(query, immediate: true) }
            .onChange(of: query) { _, newValue in
                triggerSearch(newValue, immediate: false)
            }

            if !query.isEmpty {
                Button {
                    query = ""
                    results = []
                    searchTask?.cancel()
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .font(.system(size: 18))
                        .foregroundStyle(Color(hex: 0x535353))
                }
            }
        }
        .padding(.horizontal, 14)
        .frame(height: 48)
        .background(RoundedRectangle(cornerRadius: 6, style: .continuous).fill(Color.white))
        .padding(.horizontal, SpotifyTheme.pageGutter)
    }

    private var resultsSection: some View {
        VStack(alignment: .leading, spacing: 6) {
            if isSearching && results.isEmpty {
                ProgressView()
                    .tint(SpotifyTheme.green)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 40)
            } else if results.isEmpty {
                Text("No songs found for \"\(query)\"")
                    .font(.system(size: 15))
                    .foregroundStyle(SpotifyTheme.textSecondary)
                    .padding(.horizontal, SpotifyTheme.pageGutter)
                    .padding(.top, 20)
            } else {
                ForEach(results) { track in
                    Button {
                        store.playTrack(track, in: results, source: "Search")
                    } label: {
                        HStack(spacing: 12) {
                            TrackArtworkView(urlString: track.highResArtworkUrl, cornerRadius: 4, size: 50)
                            VStack(alignment: .leading, spacing: 3) {
                                Text(track.title)
                                    .font(.system(size: 15, weight: .semibold))
                                    .foregroundStyle(store.currentTrack?.id == track.id ? SpotifyTheme.green : .white)
                                    .lineLimit(1)
                                Text("Song · \(track.artist)")
                                    .font(.system(size: 13))
                                    .foregroundStyle(SpotifyTheme.textSecondary)
                                    .lineLimit(1)
                            }
                            Spacer()
                            Button {
                                store.toggleLike(track)
                            } label: {
                                Image(systemName: store.isLiked(track) ? "checkmark.circle.fill" : "plus.circle")
                                    .font(.system(size: 20))
                                    .foregroundStyle(store.isLiked(track) ? SpotifyTheme.green : SpotifyTheme.textSecondary)
                                    .frame(width: 36, height: 36)
                            }
                        }
                        .padding(.horizontal, SpotifyTheme.pageGutter)
                        .padding(.vertical, 6)
                    }
                }
            }
        }
    }

    private var browseAllSection: some View {
        let columns = [
            GridItem(.flexible(), spacing: 12),
            GridItem(.flexible(), spacing: 12)
        ]
        return VStack(alignment: .leading, spacing: 14) {
            Text("Browse all")
                .font(.system(size: 17, weight: .bold))
                .foregroundStyle(.white)
                .padding(.horizontal, SpotifyTheme.pageGutter)

            LazyVGrid(columns: columns, spacing: 12) {
                ForEach(BrowseCategory.defaults) { cat in
                    Button {
                        query = cat.query
                        triggerSearch(cat.query, immediate: true)
                    } label: {
                        ZStack(alignment: .topLeading) {
                            RoundedRectangle(cornerRadius: 6, style: .continuous)
                                .fill(Color(hex: cat.colorHex))
                            Text(cat.title)
                                .font(.system(size: 16, weight: .bold))
                                .foregroundStyle(.white)
                                .padding(.top, 12)
                                .padding(.leading, 12)
                            HStack {
                                Spacer()
                                VStack {
                                    Spacer()
                                    RoundedRectangle(cornerRadius: 6, style: .continuous)
                                        .fill(Color.black.opacity(0.22))
                                        .frame(width: 60, height: 60)
                                        .overlay(
                                            Image(systemName: cat.iconName)
                                                .font(.system(size: 26, weight: .bold))
                                                .foregroundStyle(.white.opacity(0.92))
                                        )
                                        .rotationEffect(.degrees(22))
                                        .offset(x: 10, y: 10)
                                }
                            }
                        }
                        .frame(height: 98)
                        .clipped()
                    }
                }
            }
            .padding(.horizontal, SpotifyTheme.pageGutter)
        }
    }

    private func triggerSearch(_ raw: String, immediate: Bool) {
        searchTask?.cancel()
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else {
            results = []
            isSearching = false
            return
        }
        isSearching = true
        searchTask = Task {
            if !immediate {
                try? await Task.sleep(nanoseconds: 320_000_000)
            }
            guard !Task.isCancelled else { return }
            let tracks = await YouTubeMusicService.shared.searchSongs(query: trimmed, limit: 25)
            guard !Task.isCancelled else { return }
            results = tracks
            isSearching = false
        }
    }
}
