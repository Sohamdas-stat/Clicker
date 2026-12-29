# Clicker

**[Install Clicker on iPhone](https://sohamdas-stat.github.io/Clicker/install.html)** · [Download for Android](https://github.com/Sohamdas-stat/Clicker/tree/main/latest%20release/android)

On iPhone, open the link in Safari. Tap **⋮ → Install app** for instructions, then choose **Share → Add to Home Screen → Add**. Enable **Open as Web App** if shown. Open the new icon once while online. The app stores counters on your device. Use **⋮ → Export backup** to transfer them.

## Releases

Each collection includes the source files for all three platforms, a signed Android APK, an unsigned iOS IPA and a shortcut to the latest web app. The native IPA requires Apple signing. Use the Safari link above for installation without a Mac.

| Collection | Web | iOS | Android |
|---|---|---|---|
| [1.2 · Latest](releases/version%201.2/) | [iPhone installation guide](releases/version%201.2/web/) | [1.2 unsigned](releases/version%201.2/ios/) | [1.2 signed](releases/version%201.2/android/) |
| [1.1](releases/version%201.1/) | [Matching arrow icons](releases/version%201.1/web/) | [1.1 unsigned](releases/version%201.1/ios/) | [1.1 signed](releases/version%201.1/android/) |
| [1.0](releases/version%201.0/) | [Original web app](releases/version%201.0/web/) | [1.0 unsigned](releases/version%201.0/ios/) | [1.0 signed](releases/version%201.0/android/) |

Version 1.1 includes the arrow logo, square period, 12 color swatches, white lettering and reuse of the lowest available counter number on all three platforms.

Use two-part release numbers such as 1.0 and 1.1. Keep fixes in the same release folder and increment the internal build number.

Publishing a stable GitHub release refreshes [latest release](latest%20release/) from the release marked Latest. Include the versioned APK, IPA and SHA256SUMS.txt using the current naming convention. The workflow keeps the web shortcut pointed at the live app and excludes source archives. Run **Sync latest downloads** manually to retry.

## Source

- [Web](web/) includes the offline service worker and manifest. GitHub Pages deploys this folder to [Clicker](https://sohamdas-stat.github.io/Clicker/).
- [iOS](ios/) includes the SwiftUI app, tests and Xcode project.
- [Android](android/) includes the Java app, tests and Gradle wrapper.

Build, test, deployment and download sync workflows live in [.github/workflows](.github/workflows/). Each release folder contains SHA-256 checksums.
