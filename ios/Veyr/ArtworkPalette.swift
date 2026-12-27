import SwiftUI

/// Port of ArtworkPalette.java. Colours are 0xAARRGGBB, as on Android.
struct ArtworkPalette: Equatable {
    let background, surface, elevated, accent, onAccent, text, muted: UInt32

    static let veyr = ArtworkPalette(
        background: 0xff141218, surface: 0xff2b292f, elevated: 0xff36343a,
        accent: 0xffd0bcff, onAccent: 0xff381e72, text: 0xffe6e0e9, muted: 0xffcac4cf)

    static func from(pixels: [UInt32]) -> ArtworkPalette {
        var weights = [Double](repeating: 0, count: 36)
        var x = weights, y = weights
        for pixel in pixels {
            if pixel >> 24 < 128 { continue }
            let r = Double((pixel >> 16) & 255) / 255
            let g = Double((pixel >> 8) & 255) / 255
            let b = Double(pixel & 255) / 255
            let high = max(r, g, b), low = min(r, g, b)
            let delta = high - low
            let saturation = high == 0 ? 0 : delta / high
            if delta < 0.08 || saturation < 0.18 || high < 0.16 { continue }
            var hue = (high == r ? (g - b) / delta : high == g ? (b - r) / delta + 2 : (r - g) / delta + 4) * 60
            hue = (hue + 360).truncatingRemainder(dividingBy: 360)
            let bin = Int(hue / 10)
            let weight = saturation * delta * (0.6 + high)
            weights[bin] += weight
            x[bin] += cos(hue * .pi / 180) * weight
            y[bin] += sin(hue * .pi / 180) * weight
        }
        var best = 0
        var score = 0.0
        for i in 0..<36 {
            let w = weights[i] + 0.65 * (weights[(i + 35) % 36] + weights[(i + 1) % 36])
            if w > score { score = w; best = i }
        }
        if score <= 0 { return veyr }
        let a = (best + 35) % 36, b = (best + 1) % 36
        let angle = atan2(y[best] + y[a] + y[b], x[best] + x[a] + x[b]) * 180 / .pi
        let hue = (angle + 360).truncatingRemainder(dividingBy: 360)
        return ArtworkPalette(
            background: hsl(hue, 0.16, 0.085), surface: hsl(hue, 0.17, 0.14),
            elevated: hsl(hue, 0.22, 0.25), accent: hsl(hue, 0.65, 0.79),
            onAccent: hsl(hue, 0.42, 0.13), text: hsl(hue, 0.23, 0.96), muted: hsl(hue, 0.16, 0.78))
    }

    static func hsl(_ h: Double, _ s: Double, _ l: Double) -> UInt32 {
        let c = (1 - abs(2 * l - 1)) * s
        let p = h / 60
        let x = c * (1 - abs(p.truncatingRemainder(dividingBy: 2) - 1))
        let (r, g, b): (Double, Double, Double)
        switch p {
        case ..<1: (r, g, b) = (c, x, 0)
        case ..<2: (r, g, b) = (x, c, 0)
        case ..<3: (r, g, b) = (0, c, x)
        case ..<4: (r, g, b) = (0, x, c)
        case ..<5: (r, g, b) = (x, 0, c)
        default: (r, g, b) = (c, 0, x)
        }
        let m = l - c / 2
        func byte(_ v: Double) -> UInt32 { UInt32(((v + m) * 255).rounded()) }
        return 0xff000000 | byte(r) << 16 | byte(g) << 8 | byte(b)
    }

    static func contrast(_ a: UInt32, _ b: UInt32) -> Double {
        let x = luminance(a), y = luminance(b)
        return (max(x, y) + 0.05) / (min(x, y) + 0.05)
    }

    private static func luminance(_ color: UInt32) -> Double {
        func linear(_ component: UInt32) -> Double {
            let c = Double(component & 255) / 255
            return c <= 0.04045 ? c / 12.92 : pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * linear(color >> 16) + 0.7152 * linear(color >> 8) + 0.0722 * linear(color)
    }
}

extension Color {
    init(argb: UInt32) {
        self.init(.sRGB,
                  red: Double((argb >> 16) & 255) / 255,
                  green: Double((argb >> 8) & 255) / 255,
                  blue: Double(argb & 255) / 255,
                  opacity: Double(argb >> 24) / 255)
    }
}
