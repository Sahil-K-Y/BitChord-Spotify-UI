import SwiftUI
import UIKit

enum SpotifyTheme {
    static let background = Color(hex: 0x121212)
    static let surface = Color(hex: 0x181818)
    static let surfaceElevated = Color(hex: 0x282828)
    static let surfaceHighlight = Color(hex: 0x333333)
    static let green = Color(hex: 0x8B5CF6)
    static let greenBright = Color(hex: 0xA78BFA)
    static let greenWash = Color(hex: 0x164E2D)
    static let textPrimary = Color.white
    static let textSecondary = Color(hex: 0xB3B3B3)
    static let divider = Color.white.opacity(0.08)

    static let artCornerRadius: CGFloat = 4
    static let cardCornerRadius: CGFloat = 6
    static let sheetCornerRadius: CGFloat = 14
    static let pageGutter: CGFloat = 16
}

extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }

    init(uiColorSafe uiColor: UIColor) {
        self.init(uiColor: uiColor)
    }
}

enum ArtworkColorExtractor {
    private static var cache: [String: Color] = [:]

    static func cachedColor(for urlString: String?) -> Color? {
        guard let urlString else { return nil }
        return cache[urlString]
    }

    static func extractColor(from urlString: String?) async -> Color {
        guard let urlString, let url = URL(string: urlString) else {
            return Color(hex: 0x2E3757)
        }
        if let hit = cache[urlString] { return hit }
        do {
            let (data, _) = try await URLSession.shared.data(from: url)
            guard let uiImage = UIImage(data: data),
                  let average = uiImage.averageMutedColor() else {
                return Color(hex: 0x2E3757)
            }
            let color = Color(uiColor: average)
            cache[urlString] = color
            return color
        } catch {
            return Color(hex: 0x2E3757)
        }
    }
}

private extension UIImage {
    func averageMutedColor() -> UIColor? {
        guard let cg = self.cgImage else { return nil }
        let width = 8
        let height = 8
        var bitmap = [UInt8](repeating: 0, count: width * height * 4)
        let colorSpace = CGColorSpaceCreateDeviceRGB()
        guard let context = CGContext(
            data: &bitmap,
            width: width,
            height: height,
            bitsPerComponent: 8,
            bytesPerRow: width * 4,
            space: colorSpace,
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        ) else { return nil }
        context.draw(cg, in: CGRect(x: 0, y: 0, width: width, height: height))

        var rSum = 0.0, gSum = 0.0, bSum = 0.0, count = 0.0
        for i in stride(from: 0, to: bitmap.count, by: 4) {
            let r = Double(bitmap[i]) / 255.0
            let g = Double(bitmap[i + 1]) / 255.0
            let b = Double(bitmap[i + 2]) / 255.0
            let maxC = max(r, g, b)
            let minC = min(r, g, b)
            let weight = 0.4 + (maxC - minC) * 1.6
            rSum += r * weight
            gSum += g * weight
            bSum += b * weight
            count += weight
        }
        guard count > 0 else { return nil }
        var h: CGFloat = 0, s: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
        let raw = UIColor(red: rSum / count, green: gSum / count, blue: bSum / count, alpha: 1.0)
        raw.getHue(&h, saturation: &s, brightness: &b, alpha: &a)
        return UIColor(hue: h, saturation: min(max(s, 0.25), 0.72), brightness: min(max(b, 0.24), 0.56), alpha: 1.0)
    }
}

struct SpotifyAvatarView: View {
    var size: CGFloat = 32

    var body: some View {
        Image("AvatarImage")
            .resizable()
            .scaledToFill()
            .frame(width: size, height: size)
            .clipShape(Circle())
            .overlay(Circle().stroke(Color.white.opacity(0.12), lineWidth: 0.75))
    }
}

struct TrackArtworkView: View {
    let urlString: String?
    var cornerRadius: CGFloat = SpotifyTheme.artCornerRadius
    var size: CGFloat? = nil

    var body: some View {
        Group {
            if let urlString, let url = URL(string: urlString) {
                AsyncImage(url: url) { phase in
                    switch phase {
                    case .success(let image):
                        image
                            .resizable()
                            .scaledToFill()
                    default:
                        placeholder
                    }
                }
            } else {
                placeholder
            }
        }
        .frame(width: size, height: size)
        .clipped()
        .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
    }

    private var placeholder: some View {
        ZStack {
            SpotifyTheme.surfaceElevated
            Image(systemName: "music.note")
                .font(.system(size: (size ?? 64) * 0.34, weight: .semibold))
                .foregroundStyle(SpotifyTheme.textSecondary.opacity(0.7))
        }
    }
}

func formatClock(_ seconds: Double) -> String {
    guard seconds.isFinite && seconds >= 0 else { return "0:00" }
    let total = Int(seconds.rounded(.down))
    let mins = total / 60
    let secs = total % 60
    return String(format: "%d:%02d", mins, secs)
}
