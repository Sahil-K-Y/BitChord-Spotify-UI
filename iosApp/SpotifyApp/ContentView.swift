import SwiftUI

struct ContentView: View {
    @EnvironmentObject private var store: PlayerStore

    var body: some View {
        ZStack(alignment: .bottom) {
            SpotifyTheme.background.ignoresSafeArea()

            Group {
                switch store.selectedTab {
                case .home:
                    HomeView()
                case .search:
                    SearchView()
                case .library:
                    LibraryView()
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)

            VStack(spacing: 0) {
                LinearGradient(
                    colors: [Color.clear, SpotifyTheme.background.opacity(0.92), SpotifyTheme.background],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .frame(height: 18)
                .allowsHitTesting(false)

                if let track = store.currentTrack {
                    MiniPlayerView(track: track)
                        .padding(.horizontal, 8)
                        .padding(.bottom, 6)
                        .background(SpotifyTheme.background.opacity(0.94))
                }

                SpotifyTabBar(selected: $store.selectedTab)
            }
        }
        .fullScreenCover(isPresented: $store.isNowPlayingPresented) {
            NowPlayingView()
                .environmentObject(store)
        }
        .sheet(isPresented: $store.showHistorySheet) {
            HistorySheetView()
                .environmentObject(store)
                .presentationDetents([.large])
                .presentationDragIndicator(.visible)
        }
        .sheet(isPresented: $store.showSettingsSheet) {
            SettingsSheetView()
                .environmentObject(store)
                .presentationDetents([.medium, .large])
                .presentationDragIndicator(.visible)
        }
    }
}

private struct MiniPlayerView: View {
    @EnvironmentObject private var store: PlayerStore
    let track: Track

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 10) {
                TrackArtworkView(urlString: track.highResArtworkUrl, cornerRadius: 4, size: 42)

                VStack(alignment: .leading, spacing: 2) {
                    Text(track.title)
                        .font(.system(size: 13.5, weight: .bold))
                        .foregroundStyle(.white)
                        .lineLimit(1)
                    Text(track.artist)
                        .font(.system(size: 12, weight: .medium))
                        .foregroundStyle(Color.white.opacity(0.75))
                        .lineLimit(1)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Button {
                    store.toggleLike(track)
                } label: {
                    Image(systemName: store.isLiked(track) ? "checkmark.circle.fill" : "plus.circle")
                        .font(.system(size: 22, weight: .regular))
                        .foregroundStyle(store.isLiked(track) ? SpotifyTheme.green : .white)
                        .frame(width: 36, height: 36)
                }

                Button {
                    store.togglePlayPause()
                } label: {
                    Group {
                        if store.isBuffering {
                            ProgressView()
                                .tint(.white)
                                .scaleEffect(0.85)
                        } else {
                            Image(systemName: store.isPlaying ? "pause.fill" : "play.fill")
                                .font(.system(size: 21, weight: .semibold))
                                .foregroundStyle(.white)
                        }
                    }
                    .frame(width: 36, height: 36)
                }
            }
            .padding(.horizontal, 8)
            .padding(.top, 7)
            .padding(.bottom, 6)

            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule()
                        .fill(Color.white.opacity(0.22))
                    Capsule()
                        .fill(SpotifyTheme.green)
                        .frame(width: max(0, geo.size.width * store.progress))
                }
            }
            .frame(height: 2.5)
            .padding(.horizontal, 8)
            .padding(.bottom, 1)
        }
        .background(
            RoundedRectangle(cornerRadius: 8, style: .continuous)
                .fill(store.accentColor.opacity(0.88))
                .overlay(
                    RoundedRectangle(cornerRadius: 8, style: .continuous)
                        .fill(Color.black.opacity(0.22))
                )
        )
        .contentShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
        .onTapGesture {
            store.isNowPlayingPresented = true
        }
    }
}

private struct SpotifyTabBar: View {
    @Binding var selected: AppTab

    var body: some View {
        HStack(spacing: 0) {
            ForEach(AppTab.allCases, id: \.rawValue) { tab in
                let isSelected = selected == tab
                Button {
                    selected = tab
                } label: {
                    VStack(spacing: 4) {
                        Image(systemName: tab.icon(selected: isSelected))
                            .font(.system(size: 21, weight: isSelected ? .semibold : .regular))
                        Text(tab.title)
                            .font(.system(size: 10.5, weight: isSelected ? .semibold : .medium))
                    }
                    .foregroundStyle(isSelected ? .white : SpotifyTheme.textSecondary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                }
            }
        }
        .background(SpotifyTheme.background.opacity(0.98))
    }
}

private struct HistorySheetView: View {
    @EnvironmentObject private var store: PlayerStore
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ZStack {
                SpotifyTheme.background.ignoresSafeArea()
                if store.historyTracks.isEmpty {
                    Text("Songs you play will show up here.")
                        .foregroundStyle(SpotifyTheme.textSecondary)
                        .font(.system(size: 15))
                } else {
                    List {
                        ForEach(store.historyTracks) { track in
                            Button {
                                store.playTrack(track, in: store.historyTracks, source: "Recently Played")
                                dismiss()
                            } label: {
                                HStack(spacing: 12) {
                                    TrackArtworkView(urlString: track.highResArtworkUrl, cornerRadius: 4, size: 48)
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(track.title)
                                            .font(.system(size: 15, weight: .semibold))
                                            .foregroundStyle(.white)
                                            .lineLimit(1)
                                        Text(track.artist)
                                            .font(.system(size: 13))
                                            .foregroundStyle(SpotifyTheme.textSecondary)
                                            .lineLimit(1)
                                    }
                                    Spacer()
                                }
                            }
                            .listRowBackground(SpotifyTheme.background)
                        }
                    }
                    .listStyle(.plain)
                    .scrollContentBackground(.hidden)
                }
            }
            .navigationTitle("Recently played")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("Clear") { store.clearHistory() }
                        .foregroundStyle(SpotifyTheme.textSecondary)
                        .disabled(store.historyTracks.isEmpty)
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Done") { dismiss() }
                        .foregroundStyle(.white)
                }
            }
        }
    }
}

private struct SettingsSheetView: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ZStack {
                SpotifyTheme.background.ignoresSafeArea()
                ScrollView {
                    VStack(alignment: .leading, spacing: 18) {
                        HStack(spacing: 14) {
                            SpotifyAvatarView(size: 56)
                            VStack(alignment: .leading, spacing: 3) {
                                Text("Spotify")
                                    .font(.system(size: 20, weight: .bold))
                                    .foregroundStyle(.white)
                                Text("Music powered by YouTube Music")
                                    .font(.system(size: 13))
                                    .foregroundStyle(SpotifyTheme.textSecondary)
                            }
                            Spacer()
                        }
                        .padding(16)
                        .background(SpotifyTheme.surface)
                        .clipShape(RoundedRectangle(cornerRadius: 8))

                        VStack(alignment: .leading, spacing: 8) {
                            Text("About")
                                .font(.system(size: 14, weight: .bold))
                                .foregroundStyle(.white)
                                .padding(.leading, 4)

                            VStack(spacing: 0) {
                                settingsRow(title: "Version", value: "1.11.1 (iOS)")
                                Divider().overlay(SpotifyTheme.divider)
                                settingsRow(title: "Audio Engine", value: "AVPlayer + YouTube Music")
                                Divider().overlay(SpotifyTheme.divider)
                                settingsRow(title: "Lyrics", value: "YouTube Music + LRCLIB")
                                Divider().overlay(SpotifyTheme.divider)
                                settingsRow(title: "Background & Lock Screen", value: "Enabled")
                            }
                            .background(SpotifyTheme.surface)
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                        }
                    }
                    .padding(16)
                }
            }
            .navigationTitle("Settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Done") { dismiss() }
                        .foregroundStyle(.white)
                }
            }
        }
    }

    private func settingsRow(title: String, value: String) -> some View {
        HStack {
            Text(title)
                .font(.system(size: 15, weight: .medium))
                .foregroundStyle(.white)
            Spacer()
            Text(value)
                .font(.system(size: 13.5))
                .foregroundStyle(SpotifyTheme.textSecondary)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 14)
    }
}
