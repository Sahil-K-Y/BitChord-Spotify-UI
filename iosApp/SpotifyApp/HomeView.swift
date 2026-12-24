import SwiftUI

struct HomeView: View {
    @EnvironmentObject private var store: PlayerStore

    var body: some View {
        ZStack(alignment: .top) {
            LinearGradient(
                stops: [
                    .init(color: SpotifyTheme.greenWash.opacity(0.58), location: 0.0),
                    .init(color: SpotifyTheme.greenWash.opacity(0.14), location: 0.25),
                    .init(color: SpotifyTheme.background, location: 0.45)
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            ScrollView(.vertical, showsIndicators: false) {
                VStack(alignment: .leading, spacing: 20) {
                    brandBar
                    chipRow

                    if store.isLoadingHome && store.shelves.isEmpty {
                        ProgressView()
                            .tint(SpotifyTheme.green)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 60)
                    } else {
                        if !store.quickPicks.isEmpty {
                            quickPickGrid
                        }

                        ForEach(store.shelves) { shelf in
                            shelfSection(shelf)
                        }
                    }
                }
                .padding(.bottom, store.currentTrack == nil ? 96 : 168)
            }
            .refreshable {
                await store.loadHome(chip: store.selectedChip)
            }
        }
    }

    private var brandBar: some View {
        HStack(spacing: 10) {
            Button {
                store.showSettingsSheet = true
            } label: {
                SpotifyAvatarView(size: 32)
            }

            Text("Spotify")
                .font(.system(size: 23, weight: .heavy))
                .tracking(-0.5)
                .foregroundStyle(.white)

            Spacer()

            Button {
                store.showHistorySheet = true
            } label: {
                Image(systemName: "clock.arrow.circlepath")
                    .font(.system(size: 21, weight: .regular))
                    .foregroundStyle(.white)
                    .frame(width: 38, height: 38)
            }

            Button {
                store.showSettingsSheet = true
            } label: {
                Image(systemName: "gearshape")
                    .font(.system(size: 21, weight: .regular))
                    .foregroundStyle(.white)
                    .frame(width: 38, height: 38)
            }
        }
        .padding(.horizontal, SpotifyTheme.pageGutter)
        .padding(.top, 8)
    }

    private var chipRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                chipPill(title: "All", isSelected: store.selectedChip == nil) {
                    Task { await store.loadHome(chip: nil) }
                }
                ForEach(store.homeChips) { chip in
                    chipPill(title: chip.title, isSelected: store.selectedChip?.id == chip.id) {
                        Task { await store.loadHome(chip: chip) }
                    }
                }
                if store.homeChips.isEmpty {
                    ForEach(["Music", "Relax", "Workout", "Party", "Focus"], id: \.self) { label in
                        chipPill(title: label, isSelected: false) {
                            store.selectedTab = .search
                        }
                    }
                }
            }
            .padding(.horizontal, SpotifyTheme.pageGutter)
        }
    }

    private func chipPill(title: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(isSelected ? .black : .white)
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .background(
                    Capsule()
                        .fill(isSelected ? SpotifyTheme.green : SpotifyTheme.surfaceElevated)
                )
        }
    }

    private var quickPickGrid: some View {
        let columns = [
            GridItem(.flexible(), spacing: 8),
            GridItem(.flexible(), spacing: 8)
        ]
        return LazyVGrid(columns: columns, spacing: 8) {
            ForEach(store.quickPicks.prefix(8)) { track in
                Button {
                    store.playTrack(track, in: store.quickPicks, source: "Quick Picks")
                } label: {
                    HStack(spacing: 8) {
                        TrackArtworkView(urlString: track.highResArtworkUrl, cornerRadius: 0, size: 54)
                        Text(track.title)
                            .font(.system(size: 12.5, weight: .bold))
                            .foregroundStyle(.white)
                            .lineLimit(2)
                            .multilineTextAlignment(.leading)
                        Spacer(minLength: 4)
                    }
                    .frame(height: 54)
                    .background(SpotifyTheme.surfaceElevated.opacity(0.92))
                    .clipShape(RoundedRectangle(cornerRadius: 4, style: .continuous))
                }
            }
        }
        .padding(.horizontal, SpotifyTheme.pageGutter)
    }

    private func shelfSection(_ shelf: MusicShelf) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(shelf.title)
                .font(.system(size: 21, weight: .bold))
                .tracking(-0.3)
                .foregroundStyle(.white)
                .padding(.horizontal, SpotifyTheme.pageGutter)

            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(alignment: .top, spacing: 14) {
                    ForEach(shelf.items) { card in
                        Button {
                            store.openCard(card, source: shelf.title)
                        } label: {
                            VStack(alignment: card.isArtist ? .center : .leading, spacing: 8) {
                                if card.isArtist {
                                    TrackArtworkView(urlString: card.thumbnailUrl, cornerRadius: 72, size: 144)
                                } else {
                                    TrackArtworkView(urlString: card.thumbnailUrl, cornerRadius: SpotifyTheme.artCornerRadius, size: 144)
                                }
                                VStack(alignment: card.isArtist ? .center : .leading, spacing: 2) {
                                    Text(card.title)
                                        .font(.system(size: 13.5, weight: .semibold))
                                        .foregroundStyle(.white)
                                        .lineLimit(1)
                                    Text(card.subtitle)
                                        .font(.system(size: 12))
                                        .foregroundStyle(SpotifyTheme.textSecondary)
                                        .lineLimit(1)
                                }
                            }
                            .frame(width: 144)
                        }
                    }
                }
                .padding(.horizontal, SpotifyTheme.pageGutter)
            }
        }
    }
}
