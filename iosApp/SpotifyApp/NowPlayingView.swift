import SwiftUI

struct NowPlayingView: View {
    @EnvironmentObject private var store: PlayerStore
    @Environment(\.dismiss) private var dismiss

    @State private var isDragging = false
    @State private var dragFraction = 0.0
    @State private var showLyrics = false
    @State private var showQueue = false
    @State private var showActionsSheet = false

    var body: some View {
        ZStack {
            LinearGradient(
                stops: [
                    .init(color: store.accentColor, location: 0.0),
                    .init(color: store.accentColor.opacity(0.62), location: 0.48),
                    .init(color: SpotifyTheme.background, location: 0.92)
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            if let track = store.currentTrack {
                VStack(spacing: 0) {
                    topHeader
                    Spacer(minLength: 10)
                    TrackArtworkView(urlString: track.highResArtworkUrl, cornerRadius: 8, size: artworkSize)
                        .shadow(color: .black.opacity(0.45), radius: 26, y: 14)
                    Spacer(minLength: 18)
                    titleRow(track)
                    scrubber
                    transportRow
                    if let error = store.playbackError {
                        Text(error)
                            .font(.system(size: 12.5, weight: .medium))
                            .foregroundStyle(Color(hex: 0xFFB4A9))
                            .padding(.top, 8)
                    }
                    bottomUtilityRow
                }
                .padding(.horizontal, 22)
                .padding(.bottom, 16)
            }
        }
        .sheet(isPresented: $showLyrics) {
            LyricsSheetView()
                .environmentObject(store)
                .presentationDetents([.large])
                .presentationDragIndicator(.visible)
        }
        .sheet(isPresented: $showQueue) {
            QueueSheetView()
                .environmentObject(store)
                .presentationDetents([.medium, .large])
                .presentationDragIndicator(.visible)
        }
        .sheet(isPresented: $showActionsSheet) {
            if let track = store.currentTrack {
                TrackActionsSheetView(track: track)
                    .environmentObject(store)
                    .presentationDetents([.medium])
                    .presentationDragIndicator(.visible)
            }
        }
    }

    private var artworkSize: CGFloat {
        min(UIScreen.main.bounds.width - 44, 340)
    }

    private var topHeader: some View {
        HStack(spacing: 8) {
            Button {
                dismiss()
            } label: {
                Image(systemName: "chevron.down")
                    .font(.system(size: 22, weight: .semibold))
                    .foregroundStyle(.white)
                    .frame(width: 40, height: 40)
            }

            VStack(spacing: 2) {
                Text("PLAYING FROM")
                    .font(.system(size: 10, weight: .semibold))
                    .tracking(1.4)
                    .foregroundStyle(Color(hex: 0xD0D0D0))
                Text(store.playbackSource)
                    .font(.system(size: 13, weight: .bold))
                    .foregroundStyle(.white)
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity)

            Button {
                showActionsSheet = true
            } label: {
                Image(systemName: "ellipsis")
                    .font(.system(size: 20, weight: .semibold))
                    .foregroundStyle(.white)
                    .rotationEffect(.degrees(90))
                    .frame(width: 40, height: 40)
            }
        }
        .padding(.top, 8)
    }

    private func titleRow(_ track: Track) -> some View {
        HStack(alignment: .center, spacing: 14) {
            VStack(alignment: .leading, spacing: 4) {
                Text(track.title)
                    .font(.system(size: 22, weight: .bold))
                    .foregroundStyle(.white)
                    .lineLimit(1)
                Text(track.artist)
                    .font(.system(size: 16, weight: .medium))
                    .foregroundStyle(SpotifyTheme.textSecondary)
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Button {
                store.toggleLike(track)
            } label: {
                Image(systemName: store.isLiked(track) ? "checkmark.circle.fill" : "plus.circle")
                    .font(.system(size: 26, weight: .regular))
                    .foregroundStyle(store.isLiked(track) ? SpotifyTheme.green : .white)
                    .frame(width: 40, height: 40)
            }
        }
        .padding(.bottom, 16)
    }

    private var scrubber: some View {
        let shownFraction = isDragging ? dragFraction : store.progress
        return VStack(spacing: 6) {
            GeometryReader { geo in
                let width = max(geo.size.width, 1)
                ZStack(alignment: .leading) {
                    Capsule()
                        .fill(Color.white.opacity(0.24))
                        .frame(height: 4)
                    Capsule()
                        .fill(.white)
                        .frame(width: width * shownFraction, height: 4)
                    Circle()
                        .fill(.white)
                        .frame(width: 12, height: 12)
                        .offset(x: max(0, min(width - 12, width * shownFraction - 6)))
                }
                .frame(height: 24)
                .contentShape(Rectangle())
                .gesture(
                    DragGesture(minimumDistance: 0)
                        .onChanged { value in
                            isDragging = true
                            dragFraction = min(max(value.location.x / width, 0), 1)
                        }
                        .onEnded { value in
                            let target = min(max(value.location.x / width, 0), 1)
                            store.seek(to: target)
                            isDragging = false
                        }
                )
            }
            .frame(height: 24)

            HStack {
                Text(formatClock(shownFraction * store.duration))
                Spacer()
                Text("-\(formatClock(max(store.duration - shownFraction * store.duration, 0)))")
            }
            .font(.system(size: 12, weight: .medium).monospacedDigit())
            .foregroundStyle(SpotifyTheme.textSecondary)
        }
        .padding(.bottom, 16)
    }

    private var transportRow: some View {
        HStack {
            Button {
                store.toggleShuffle()
            } label: {
                VStack(spacing: 4) {
                    Image(systemName: "shuffle")
                        .font(.system(size: 20, weight: .semibold))
                        .foregroundStyle(store.shuffleEnabled ? SpotifyTheme.green : .white)
                    Circle()
                        .fill(store.shuffleEnabled ? SpotifyTheme.green : .clear)
                        .frame(width: 4, height: 4)
                }
                .frame(width: 42, height: 42)
            }

            Spacer()

            Button {
                store.skipPrevious()
            } label: {
                Image(systemName: "backward.end.fill")
                    .font(.system(size: 28))
                    .foregroundStyle(.white)
                    .frame(width: 48, height: 48)
            }

            Spacer()

            Button {
                store.togglePlayPause()
            } label: {
                ZStack {
                    Circle()
                        .fill(.white)
                        .frame(width: 66, height: 66)
                    if store.isBuffering {
                        ProgressView()
                            .tint(.black)
                    } else {
                        Image(systemName: store.isPlaying ? "pause.fill" : "play.fill")
                            .font(.system(size: 27, weight: .bold))
                            .foregroundStyle(.black)
                            .offset(x: store.isPlaying ? 0 : 2)
                    }
                }
            }

            Spacer()

            Button {
                store.skipNext()
            } label: {
                Image(systemName: "forward.end.fill")
                    .font(.system(size: 28))
                    .foregroundStyle(.white)
                    .frame(width: 48, height: 48)
            }

            Spacer()

            Button {
                store.cycleRepeat()
            } label: {
                VStack(spacing: 4) {
                    Image(systemName: store.repeatMode == .one ? "repeat.1" : "repeat")
                        .font(.system(size: 20, weight: .semibold))
                        .foregroundStyle(store.repeatMode == .off ? .white : SpotifyTheme.green)
                    Circle()
                        .fill(store.repeatMode == .off ? .clear : SpotifyTheme.green)
                        .frame(width: 4, height: 4)
                }
                .frame(width: 42, height: 42)
            }
        }
        .padding(.bottom, 18)
    }

    private var bottomUtilityRow: some View {
        HStack {
            Button {
                showLyrics = true
            } label: {
                Image(systemName: "quote.bubble")
                    .font(.system(size: 19, weight: .medium))
                    .foregroundStyle(store.lyricsLines.isEmpty ? SpotifyTheme.textSecondary : .white)
                    .frame(width: 40, height: 40)
            }

            Spacer()

            Button {
                showQueue = true
            } label: {
                Image(systemName: "list.bullet")
                    .font(.system(size: 20, weight: .medium))
                    .foregroundStyle(.white)
                    .frame(width: 40, height: 40)
            }
        }
    }
}

private struct LyricsSheetView: View {
    @EnvironmentObject private var store: PlayerStore
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [store.accentColor, SpotifyTheme.background],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            VStack(spacing: 12) {
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(store.currentTrack?.title ?? "Lyrics")
                            .font(.system(size: 16, weight: .bold))
                            .foregroundStyle(.white)
                        Text(store.currentTrack?.artist ?? "")
                            .font(.system(size: 13))
                            .foregroundStyle(Color.white.opacity(0.75))
                    }
                    Spacer()
                    Button("Done") { dismiss() }
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(.white)
                }
                .padding(.horizontal, 20)
                .padding(.top, 16)

                if store.isLoadingLyrics {
                    Spacer()
                    ProgressView().tint(.white)
                    Spacer()
                } else if store.lyricsLines.isEmpty {
                    Spacer()
                    Text("No lyrics found for this song.")
                        .font(.system(size: 16, weight: .medium))
                        .foregroundStyle(Color.white.opacity(0.78))
                    Spacer()
                } else {
                    ScrollViewReader { proxy in
                        ScrollView(showsIndicators: false) {
                            LazyVStack(alignment: .leading, spacing: 18) {
                                ForEach(store.lyricsLines) { line in
                                    let active = isCurrent(line)
                                    Button {
                                        if store.lyricsSynced && store.duration > 0 {
                                            store.seek(to: line.startTime / store.duration)
                                        }
                                    } label: {
                                        Text(line.text)
                                            .font(.system(size: active ? 24 : 21, weight: .bold))
                                            .foregroundStyle(active || !store.lyricsSynced ? .white : Color.white.opacity(0.45))
                                            .multilineTextAlignment(.leading)
                                            .frame(maxWidth: .infinity, alignment: .leading)
                                    }
                                    .id(line.id)
                                }
                            }
                            .padding(.horizontal, 20)
                            .padding(.vertical, 24)
                        }
                        .onChange(of: store.currentTime) { _, _ in
                            if store.lyricsSynced, let active = activeLine {
                                withAnimation(.easeOut(duration: 0.25)) {
                                    proxy.scrollTo(active.id, anchor: .center)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private var activeLine: LyricLine? {
        store.lyricsLines.last(where: { $0.startTime <= store.currentTime + 0.2 })
    }

    private func isCurrent(_ line: LyricLine) -> Bool {
        store.lyricsSynced && activeLine?.id == line.id
    }
}

private struct QueueSheetView: View {
    @EnvironmentObject private var store: PlayerStore
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ZStack {
                SpotifyTheme.surface.ignoresSafeArea()
                List {
                    ForEach(Array(store.queue.enumerated()), id: \.element.id) { index, track in
                        Button {
                            store.playTrack(track, in: store.queue, source: store.playbackSource)
                            dismiss()
                        } label: {
                            HStack(spacing: 12) {
                                TrackArtworkView(urlString: track.highResArtworkUrl, cornerRadius: 4, size: 46)
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(track.title)
                                        .font(.system(size: 15, weight: .semibold))
                                        .foregroundStyle(index == store.queueIndex ? SpotifyTheme.green : .white)
                                        .lineLimit(1)
                                    Text(track.artist)
                                        .font(.system(size: 13))
                                        .foregroundStyle(SpotifyTheme.textSecondary)
                                        .lineLimit(1)
                                }
                                Spacer()
                            }
                        }
                        .listRowBackground(SpotifyTheme.surface)
                    }
                }
                .listStyle(.plain)
                .scrollContentBackground(.hidden)
            }
            .navigationTitle("Queue")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Done") { dismiss() }
                        .foregroundStyle(.white)
                }
            }
        }
    }
}

private struct TrackActionsSheetView: View {
    @EnvironmentObject private var store: PlayerStore
    @Environment(\.dismiss) private var dismiss
    let track: Track

    var body: some View {
        ZStack {
            SpotifyTheme.surface.ignoresSafeArea()
            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: 12) {
                    TrackArtworkView(urlString: track.highResArtworkUrl, cornerRadius: 4, size: 50)
                    VStack(alignment: .leading, spacing: 3) {
                        Text(track.title)
                            .font(.system(size: 16, weight: .bold))
                            .foregroundStyle(.white)
                            .lineLimit(1)
                        Text(track.artist)
                            .font(.system(size: 13))
                            .foregroundStyle(SpotifyTheme.textSecondary)
                            .lineLimit(1)
                    }
                    Spacer()
                }
                .padding(.horizontal, 18)
                .padding(.top, 20)
                .padding(.bottom, 14)

                Divider().overlay(SpotifyTheme.divider)

                Button {
                    store.toggleLike(track)
                    dismiss()
                } label: {
                    actionRow(
                        icon: store.isLiked(track) ? "checkmark.circle.fill" : "plus.circle",
                        iconColor: store.isLiked(track) ? SpotifyTheme.green : SpotifyTheme.textSecondary,
                        title: store.isLiked(track) ? "Remove from Liked Songs" : "Add to Liked Songs"
                    )
                }

                ForEach(store.playlists) { playlist in
                    Button {
                        store.addTrack(track, toPlaylistId: playlist.id)
                        dismiss()
                    } label: {
                        actionRow(
                            icon: "text.badge.plus",
                            iconColor: SpotifyTheme.textSecondary,
                            title: "Add to \(playlist.name)"
                        )
                    }
                }

                ShareLink(item: URL(string: "https://music.youtube.com/watch?v=\(track.id)")!) {
                    actionRow(
                        icon: "square.and.arrow.up",
                        iconColor: SpotifyTheme.textSecondary,
                        title: "Share"
                    )
                }

                Spacer()
            }
        }
    }

    private func actionRow(icon: String, iconColor: Color, title: String) -> some View {
        HStack(spacing: 16) {
            Image(systemName: icon)
                .font(.system(size: 21))
                .foregroundStyle(iconColor)
                .frame(width: 26)
            Text(title)
                .font(.system(size: 15.5, weight: .medium))
                .foregroundStyle(.white)
            Spacer()
        }
        .padding(.horizontal, 18)
        .frame(height: 52)
    }
}
