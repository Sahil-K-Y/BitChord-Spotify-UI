import SwiftUI

struct LibraryView: View {
    @EnvironmentObject private var store: PlayerStore
    @State private var filter = "All"
    @State private var showCreateAlert = false
    @State private var newPlaylistName = ""

    var body: some View {
        NavigationStack {
            ZStack {
                SpotifyTheme.background.ignoresSafeArea()

                ScrollView(.vertical, showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 14) {
                        header
                        filterChips
                        libraryRows
                    }
                    .padding(.bottom, store.currentTrack == nil ? 96 : 168)
                }
            }
            .navigationBarHidden(true)
            .alert("New playlist", isPresented: $showCreateAlert) {
                TextField("Playlist name", text: $newPlaylistName)
                Button("Create") {
                    store.createPlaylist(name: newPlaylistName)
                    newPlaylistName = ""
                }
                Button("Cancel", role: .cancel) {
                    newPlaylistName = ""
                }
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

            Text("Your Library")
                .font(.system(size: 24, weight: .bold))
                .foregroundStyle(.white)

            Spacer()

            Button {
                showCreateAlert = true
            } label: {
                Image(systemName: "plus")
                    .font(.system(size: 22, weight: .regular))
                    .foregroundStyle(.white)
                    .frame(width: 38, height: 38)
            }
        }
        .padding(.horizontal, SpotifyTheme.pageGutter)
        .padding(.top, 8)
    }

    private var filterChips: some View {
        HStack(spacing: 8) {
            ForEach(["All", "Playlists", "Liked"], id: \.self) { item in
                let selected = filter == item
                Button {
                    filter = item
                } label: {
                    Text(item)
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(selected ? .black : .white)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 8)
                        .background(Capsule().fill(selected ? SpotifyTheme.green : SpotifyTheme.surfaceElevated))
                }
            }
            Spacer()
        }
        .padding(.horizontal, SpotifyTheme.pageGutter)
    }

    private var libraryRows: some View {
        VStack(spacing: 6) {
            NavigationLink {
                PlaylistDetailView(
                    title: "Liked Songs",
                    subtitle: "\(store.likedTracks.count) songs",
                    gradientColors: [Color(hex: 0x450AF5), Color(hex: 0xBFE2FF)],
                    iconName: "heart.fill",
                    tracks: store.likedTracks,
                    playlistId: nil
                )
            } label: {
                libraryTileRow(
                    title: "Liked Songs",
                    subtitle: "Playlist · \(store.likedTracks.count) songs",
                    gradientColors: [Color(hex: 0x450AF5), Color(hex: 0xBFE2FF)],
                    iconName: "heart.fill"
                )
            }

            if filter != "Liked" {
                NavigationLink {
                    PlaylistDetailView(
                        title: "Recently Played",
                        subtitle: "\(store.historyTracks.count) songs",
                        gradientColors: [Color(hex: 0x045143), Color(hex: 0x009D74)],
                        iconName: "clock.fill",
                        tracks: store.historyTracks,
                        playlistId: nil
                    )
                } label: {
                    libraryTileRow(
                        title: "Recently Played",
                        subtitle: "History · \(store.historyTracks.count) songs",
                        gradientColors: [Color(hex: 0x045143), Color(hex: 0x009D74)],
                        iconName: "clock.fill"
                    )
                }

                ForEach(store.playlists) { playlist in
                    NavigationLink {
                        PlaylistDetailView(
                            title: playlist.name,
                            subtitle: "\(playlist.tracks.count) songs",
                            gradientColors: [Color(hex: 0x124D27), SpotifyTheme.green],
                            iconName: "music.note.list",
                            tracks: playlist.tracks,
                            playlistId: playlist.id
                        )
                    } label: {
                        libraryTileRow(
                            title: playlist.name,
                            subtitle: "Playlist · \(playlist.tracks.count) songs",
                            gradientColors: [Color(hex: 0x124D27), SpotifyTheme.green],
                            iconName: "music.note.list"
                        )
                    }
                }
            }
        }
        .padding(.horizontal, SpotifyTheme.pageGutter)
    }

    private func libraryTileRow(title: String, subtitle: String, gradientColors: [Color], iconName: String) -> some View {
        HStack(spacing: 14) {
            ZStack {
                LinearGradient(colors: gradientColors, startPoint: .topLeading, endPoint: .bottomTrailing)
                Image(systemName: iconName)
                    .font(.system(size: 23, weight: .semibold))
                    .foregroundStyle(.white)
            }
            .frame(width: 58, height: 58)
            .clipShape(RoundedRectangle(cornerRadius: SpotifyTheme.artCornerRadius, style: .continuous))

            VStack(alignment: .leading, spacing: 3) {
                Text(title)
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundStyle(.white)
                    .lineLimit(1)
                Text(subtitle)
                    .font(.system(size: 13))
                    .foregroundStyle(SpotifyTheme.textSecondary)
                    .lineLimit(1)
            }
            Spacer()
        }
        .padding(.vertical, 4)
    }
}

struct PlaylistDetailView: View {
    @EnvironmentObject private var store: PlayerStore
    @Environment(\.dismiss) private var dismiss

    let title: String
    let subtitle: String
    let gradientColors: [Color]
    let iconName: String
    let tracks: [Track]
    let playlistId: String?

    var body: some View {
        ZStack(alignment: .top) {
            LinearGradient(
                stops: [
                    .init(color: gradientColors.first?.opacity(0.62) ?? SpotifyTheme.greenWash, location: 0.0),
                    .init(color: SpotifyTheme.background, location: 0.42)
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            ScrollView(.vertical, showsIndicators: false) {
                VStack(alignment: .leading, spacing: 16) {
                    HStack {
                        Button { dismiss() } label: {
                            Image(systemName: "chevron.left")
                                .font(.system(size: 20, weight: .semibold))
                                .foregroundStyle(.white)
                                .frame(width: 40, height: 40)
                        }
                        Spacer()
                        if let playlistId {
                            Button(role: .destructive) {
                                store.deletePlaylist(id: playlistId)
                                dismiss()
                            } label: {
                                Image(systemName: "trash")
                                    .font(.system(size: 18))
                                    .foregroundStyle(SpotifyTheme.textSecondary)
                                    .frame(width: 40, height: 40)
                            }
                        }
                    }

                    HStack {
                        Spacer()
                        ZStack {
                            LinearGradient(colors: gradientColors, startPoint: .topLeading, endPoint: .bottomTrailing)
                            Image(systemName: iconName)
                                .font(.system(size: 72, weight: .semibold))
                                .foregroundStyle(.white)
                        }
                        .frame(width: 210, height: 210)
                        .clipShape(RoundedRectangle(cornerRadius: 6, style: .continuous))
                        .shadow(color: .black.opacity(0.45), radius: 18, y: 10)
                        Spacer()
                    }

                    VStack(alignment: .leading, spacing: 6) {
                        Text(title)
                            .font(.system(size: 25, weight: .bold))
                            .foregroundStyle(.white)
                        Text(subtitle)
                            .font(.system(size: 13.5))
                            .foregroundStyle(SpotifyTheme.textSecondary)
                    }
                    .padding(.horizontal, SpotifyTheme.pageGutter)

                    HStack {
                        Spacer()
                        Button {
                            guard !tracks.isEmpty else { return }
                            store.shuffleEnabled = true
                            store.playTrack(tracks.randomElement()!, in: tracks, source: title)
                        } label: {
                            Image(systemName: "shuffle")
                                .font(.system(size: 22, weight: .semibold))
                                .foregroundStyle(store.shuffleEnabled ? SpotifyTheme.green : SpotifyTheme.textSecondary)
                                .frame(width: 44, height: 44)
                        }
                        Button {
                            guard let first = tracks.first else { return }
                            store.playTrack(first, in: tracks, source: title)
                        } label: {
                            Image(systemName: "play.fill")
                                .font(.system(size: 22, weight: .bold))
                                .foregroundStyle(.black)
                                .frame(width: 56, height: 56)
                                .background(Circle().fill(SpotifyTheme.green))
                        }
                    }
                    .padding(.horizontal, SpotifyTheme.pageGutter)

                    if tracks.isEmpty {
                        Text("No songs yet.")
                            .foregroundStyle(SpotifyTheme.textSecondary)
                            .font(.system(size: 15))
                            .padding(.horizontal, SpotifyTheme.pageGutter)
                            .padding(.top, 16)
                    } else {
                        LazyVStack(spacing: 4) {
                            ForEach(tracks) { track in
                                Button {
                                    store.playTrack(track, in: tracks, source: title)
                                } label: {
                                    HStack(spacing: 12) {
                                        TrackArtworkView(urlString: track.highResArtworkUrl, cornerRadius: 4, size: 48)
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(track.title)
                                                .font(.system(size: 15, weight: .semibold))
                                                .foregroundStyle(store.currentTrack?.id == track.id ? SpotifyTheme.green : .white)
                                                .lineLimit(1)
                                            Text(track.artist)
                                                .font(.system(size: 13))
                                                .foregroundStyle(SpotifyTheme.textSecondary)
                                                .lineLimit(1)
                                        }
                                        Spacer()
                                    }
                                    .padding(.horizontal, SpotifyTheme.pageGutter)
                                    .padding(.vertical, 6)
                                }
                            }
                        }
                    }
                }
                .padding(.bottom, store.currentTrack == nil ? 96 : 168)
            }
        }
        .navigationBarHidden(true)
    }
}
