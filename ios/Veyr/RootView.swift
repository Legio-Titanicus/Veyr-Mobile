import SwiftUI

/// Placeholder for stage 1: proves that the build installs and the shared fonts load.
struct RootView: View {
    private let palette = ArtworkPalette.veyr

    var body: some View {
        ZStack {
            Color(argb: palette.background).ignoresSafeArea()
            VStack(spacing: 16) {
                Text("Veyr")
                    .font(VeyrFont.title.of(72))
                    .foregroundColor(Color(argb: palette.text))
                HStack(spacing: 24) {
                    Text("\u{e8b6}")
                    Text("\u{e030}")
                    Text("\u{e8b8}")
                }
                .font(VeyrFont.symbols.of(36))
                .foregroundColor(Color(argb: palette.accent))
                Text(I18n.text("Версия для iOS в разработке", "iOS version in progress"))
                    .font(VeyrFont.medium.of(17))
                    .foregroundColor(Color(argb: palette.muted))
                Text("iOS \(UIDevice.current.systemVersion)")
                    .font(VeyrFont.light.of(14))
                    .foregroundColor(Color(argb: palette.muted))
            }
            .padding()
        }
    }
}
