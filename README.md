# NotiLog

NotiLog is an offline-first Android notification manager built with Kotlin, Jetpack Compose, and Room.
It captures notifications on-device and organizes them in a clean, nested view so you can review messages by app and sender.

## Download APK

Use the **Releases** page to download the latest installable APK:

- [GitHub Releases](https://github.com/mahi-ayub/NotiLog/releases)

If a release is available, download the APK asset from the latest release entry.

## Features

- Local Room Database storage for captured notifications.
- Per-app tracking controls with individual toggles.
- Master Toggle in settings to enable/disable tracking for all apps quickly.
- Nested collapsible feed:
1. App-level sections.
2. Contact/title-level sections.
3. Message-level history entries.
- Reverse chronological ordering so latest messages appear first.
- Strict dark mode UI.

## Privacy and Security

- Offline-only architecture: all data stays on your device.
- No internet permission is requested.
- No remote sync or cloud upload.

## Android 13+ Restricted Settings (Sideloaded Install)

On Android 13+, sideloaded apps may require an extra step before Notification Access can be enabled.

1. Open **Phone Settings**.
2. Go to **Apps**.
3. Open **NotiLog**.
4. Tap the **3-dot menu** in the top-right.
5. Tap **Allow restricted settings**.
6. Return to NotiLog and enable **Notification Access**.

## Build from Source

Run from the project root:

```powershell
.\gradlew.bat assembleDebug
```

Generated debug APK path:

- app/build/outputs/apk/debug/app-debug.apk
