import SwiftUI

@main
struct SpotifyApp: App {
    @StateObject private var store = PlayerStore()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(store)
                .preferredColorScheme(.dark)
                .tint(SpotifyTheme.green)
        }
    }
}
