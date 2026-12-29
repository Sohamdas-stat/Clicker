# Clicker

**[Install Clicker on iPhone](https://sohamdas-stat.github.io/clicker-pwa/)** · [Download for Android](https://github.com/Sohamdas-stat/Clicker/releases/latest/download/Clicker-1.1.1.apk)

On iPhone, open the link in Safari and choose **Share → Add to Home Screen → Add**. Enable **Open as Web App** if shown. Open the new icon once while online. The app stores counters on your device. Use **⋮ → Export backup** to transfer them.

## Releases

Each collection includes the source files for all three platforms, a signed Android APK, an unsigned iOS IPA and a shortcut to the latest web app. The native IPA requires Apple signing. Use the Safari link above for installation without a Mac.

| Collection | Web | iOS | Android |
|---|---|---|---|
| [1.1.1 · Latest](releases/version%201.1.1/) | [Matching arrow icons](releases/version%201.1.1/web/) | [1.1.1 unsigned](releases/version%201.1.1/ios/) | [1.1.1 signed](releases/version%201.1.1/android/) |
| [1.1](releases/version%201.1/) | [Arrow logo, 12 colors, reusable counter names](releases/version%201.1/web/) | [1.1.0 unsigned](releases/version%201.1/ios/) | [1.1.0 signed](releases/version%201.1/android/) |
| [1.0](releases/version%201.0/) | [Original web app](releases/version%201.0/web/) | [1.0.0 unsigned](releases/version%201.0/ios/) | [1.0.0 signed](releases/version%201.0/android/) |

Version 1.1 includes the arrow logo, square period, 12 color swatches, white lettering and reuse of the lowest available counter number on all three platforms.

## Source

- [Web](web/) includes the offline service worker and manifest. The public site continues to deploy from [clicker-pwa](https://github.com/Sohamdas-stat/clicker-pwa).
- [iOS](ios/) includes the SwiftUI app, tests and Xcode project.
- [Android](android/) includes the Java app, tests and Gradle wrapper.

The original workflows are preserved within each project. They are archived copies and do not run from these subdirectories. Each release folder contains SHA-256 checksums for its packages.
