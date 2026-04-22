# NotiLog

NotiLog is an offline-first Android notification manager that captures notifications locally and organizes them into a readable history.

## Core Features

- Local Room Database storage for all captured notifications.
- Per-App Tracking controls with individual switches and a Master Toggle in the Tracked Apps settings screen.
- Nested Collapsible UI architecture:
  - App-level collapsible sections.
  - Contact/title-level collapsible sections.
  - Message-level history entries.
- Reverse Chronological Sorting so newest notifications and messages appear first.
- Strict Dark Mode UI for consistent visual behavior.

## Privacy and Security

- Offline-only app design: all data remains on-device.
- No internet permissions are used.
- Notification content is stored locally in Room.

## Android 13+ Restricted Settings (Sideloaded APK)

When sideloading on Android 13 or newer, Notification Access can be blocked until restricted settings are enabled.

Use these steps:

1. Open **Phone Settings**.
2. Go to **Apps**.
3. Select **NotiLog**.
4. Tap the **3-dot menu** in the top-right.
5. Tap **Allow restricted settings**.
6. Return to NotiLog and enable **Notification Access**.

## Build

From the project root:

```powershell
.\gradlew.bat assembleDebug
```

APK output:

- `app/build/outputs/apk/debug/app-debug.apk`
