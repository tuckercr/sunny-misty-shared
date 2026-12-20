// swift-tools-version:5.9
// The shared rules for the iOS app, as a binary Swift package. For local development it points at
// the XCFramework Gradle builds (./gradlew :rules:assembleSunnyMistyRulesReleaseXCFramework); the
// release workflow publishes the XCFramework and points this at its URL and checksum.
import PackageDescription

let package = Package(
    name: "SunnyMistyRules",
    platforms: [.iOS(.v17)],
    products: [
        .library(name: "SunnyMistyRules", targets: ["SunnyMistyRules"]),
    ],
    targets: [
        .binaryTarget(
            name: "SunnyMistyRules",
            path: "rules/build/XCFrameworks/release/SunnyMistyRules.xcframework"
        ),
    ]
)
