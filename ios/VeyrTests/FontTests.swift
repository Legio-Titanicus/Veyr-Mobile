import XCTest
@testable import Veyr

final class FontTests: XCTestCase {
    func testEveryBundledFontLoads() {
        for font in VeyrFont.allCases {
            XCTAssertTrue(font.available, font.rawValue)
        }
    }
}
