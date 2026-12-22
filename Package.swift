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
            url: "https://github.com/tuckercr/sunny-misty-shared/releases/download/v1.0.0/SunnyMistyRules.xcframework.zip",
            checksum: "96a9a1b741f68c80ec48dc5de700a8c378031be56b44c34ff6e51f461e15aa2c"
        ),
    ]
)
