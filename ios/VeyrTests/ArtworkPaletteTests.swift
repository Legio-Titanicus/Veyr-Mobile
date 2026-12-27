import XCTest
@testable import Veyr

/// Port of the palette part of tests/PaletteTest.java.
final class ArtworkPaletteTests: XCTestCase {
    private func check(_ p: ArtworkPalette, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertGreaterThanOrEqual(ArtworkPalette.contrast(p.text, p.surface), 4.5, "primary text", file: file, line: line)
        XCTAssertGreaterThanOrEqual(ArtworkPalette.contrast(p.muted, p.surface), 4.5, "secondary text", file: file, line: line)
        XCTAssertGreaterThanOrEqual(ArtworkPalette.contrast(p.text, p.elevated), 4.5, "elevated text", file: file, line: line)
        XCTAssertGreaterThanOrEqual(ArtworkPalette.contrast(p.onAccent, p.accent), 4.5, "primary control", file: file, line: line)
        XCTAssertGreaterThanOrEqual(ArtworkPalette.contrast(p.accent, p.surface), 3.0, "active icon", file: file, line: line)
    }

    private func palette(filledWith color: UInt32) -> ArtworkPalette {
        .from(pixels: [UInt32](repeating: color, count: 1600))
    }

    func testEveryHueKeepsContrast() {
        check(.veyr)
        for hue in 0..<360 {
            check(palette(filledWith: ArtworkPalette.hsl(Double(hue), 0.8, 0.55)))
        }
    }

    func testHuesAndFallbacks() {
        XCTAssertNotEqual(palette(filledWith: 0xfff64738).accent, palette(filledWith: 0xff128eff).accent)
        XCTAssertEqual(palette(filledWith: 0xff555555), .veyr)
        XCTAssertEqual(palette(filledWith: 0x00ff0000), .veyr)
    }
}
