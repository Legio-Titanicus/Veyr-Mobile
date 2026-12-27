import SwiftUI
import CoreText

/// The three symbol fonts share one PostScript name, so registering them by name
/// would leave only one usable. Every font is loaded from its own file instead.
enum VeyrFont: String, CaseIterable {
    case light = "google-sans-300"
    case medium = "google-sans-500"
    case bold = "google-sans-700"
    case title = "veyr-title"
    case symbols = "symbols-rounded"
    case symbolsFilled = "symbols-filled"
    case lyrics = "lyrics"

    private static let descriptors: [VeyrFont: CTFontDescriptor] = {
        var result: [VeyrFont: CTFontDescriptor] = [:]
        for font in VeyrFont.allCases {
            guard let url = Bundle.main.url(forResource: font.rawValue, withExtension: "ttf", subdirectory: "fonts"),
                  let list = CTFontManagerCreateFontDescriptorsFromURL(url as CFURL) as? [CTFontDescriptor],
                  let first = list.first else { continue }
            result[font] = first
        }
        return result
    }()

    var available: Bool { Self.descriptors[self] != nil }

    func of(_ size: CGFloat) -> Font {
        guard let descriptor = Self.descriptors[self] else { return .system(size: size) }
        return Font(CTFontCreateWithFontDescriptor(descriptor, size, nil))
    }
}
