# Clicker for iPhone

Version 1.1.0 · iOS 17 or later · SwiftUI

Use **+** to add a counter. Each card has independent controls, a custom step in Advanced mode, timestamped history and a menu for names, colors and deletion. The calendar shows daily net changes.

Counters are stored locally in Application Support. The app does not synchronize with Android. To transfer counters, export a backup from Clicker on Android, copy the .properties file to Files and choose **App options → Import counters**. Imports append copies. Export a backup before removing the app.

## Run on your iPhone

Open Clicker.xcodeproj in Xcode. In Settings → Accounts, sign in to your Apple Account. Choose the Clicker target, open Signing & Capabilities, and select your team with automatic signing enabled. Connect and trust your iPhone, select it as the destination and press Run. Follow any Developer Mode prompt on the phone.

The unsigned IPA on GitHub cannot be installed directly. Use the Xcode project for personal signing. For the simulator, select an installed iPhone simulator and press Run.

## Development

The Xcode project is included. XcodeGen is only needed to regenerate it from project.yml. The workflow runs the Swift model checks and launches the app on a simulated iPhone. To run the model checks locally, use the project directory.

```sh
swiftc Clicker/Model.swift Tests/main.swift -o /tmp/clicker-model-check
/tmp/clicker-model-check
```
