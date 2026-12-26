// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "EngageSDK",
    platforms: [
        .iOS(.v15),
        .macOS(.v12)
    ],
    products: [
        .library(name: "EngageSDK", targets: ["EngageSDK"]),
        .executable(name: "EngageSDKCheck", targets: ["EngageSDKCheck"])
    ],
    targets: [
        .target(name: "EngageSDK"),
        .executableTarget(name: "EngageSDKCheck", dependencies: ["EngageSDK"])
    ]
)
