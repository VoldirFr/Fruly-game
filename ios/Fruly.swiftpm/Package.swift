// swift-tools-version: 5.9
import PackageDescription
import AppleProductTypes

let package = Package(
    name: "Fruly",
    platforms: [.iOS(.v16)],
    products: [
        .iOSApplication(name: "La course aux Früly", targets: ["AppModule"],
            bundleIdentifier: "fruly.game.ios", displayVersion: "0.1", bundleVersion: "1",
            appIcon: .placeholder(icon: .star), accentColor: .presetColor(.green),
            supportedDeviceFamilies: [.phone, .pad],
            supportedInterfaceOrientations: [.portrait, .portraitUpsideDown(.when(deviceFamilies: [.pad]))])
    ],
    targets: [.executableTarget(name: "AppModule", path: ".", resources: [.process("Models")])]
)
