import Foundation

/// Russian and English follow the device language, as in the Android app.
enum I18n {
    static let russian = Locale.preferredLanguages.first?.hasPrefix("ru") ?? false
    static func text(_ ru: String, _ en: String) -> String { russian ? ru : en }
}
