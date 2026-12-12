# Clock (`si.f5.hamusata.clock`)

Android clock application inspired by [`hamuzon/clock-app`](https://github.com/hamuzon/clock-app) (`https://clock.hamusata.f5.si/`) and [`1unarw/clock_app`](https://github.com/1unarw/clock_app).

## Features

- **Main Clock (時計)**: Pure black (`#000000`) & white (`#FFFFFF`) display using the **Potta One** font (`HH:mm:ss` and `yy/MM/dd`), automatically synchronized with `api-time.hamusata.f5.si` and `api-time.hamuzon-jp.f5.si` (`/api/sync` NTP latency compensation + `/api/ip` fallback, refreshed every 5 minutes).
- **Automatic Desk Clock Mode (置き時計モード)**: Rotating the device to landscape on the Clock tab hides system bars and navigation chrome automatically, keeps the screen awake, and applies a subtle 1-minute OLED burn-in shift.
- **World Clock (世界時計)**: Track global timezones with live day/night status, selectable date/offset display modes (Date, Date + Diff, Time Only), and UTC offsets.
- **Timer (タイマー)**: Countdown ring with presets, custom hour/minute/second steppers, `+1 min`, and sound/vibration/notification alerts.
- **Stopwatch (計測)**: High-precision centisecond elapsed time (`MM:SS.cc`), lap splits, and automatic fastest/slowest lap highlights.
- **Alarm (アラーム)**: Persistent local alarms with weekday repeat schedules, labels, sound/vibration toggles, and ringtone preview.

## F-Droid Preparation

This repository includes F-Droid-ready Fastlane metadata under `fastlane/metadata/android/` (`ja-JP` and `en-US`), an OSI-approved `LICENSE` (MIT), and `dependenciesInfo.includeInApk = false` in `app/build.gradle.kts`.

### Example `fdroiddata` Metadata (`metadata/si.f5.hamusata.clock.yml`)

```yaml
Categories:
  - Time
License: MIT
AuthorName: hamusata
AuthorWebSite: https://hamusata.f5.si/
WebSite: https://clock.hamusata.f5.si/
SourceCode: https://github.com/hamuzon/clock-app
IssueTracker: https://github.com/hamuzon/clock-app/issues

AutoName: Clock

RepoType: git
Repo: https://github.com/hamuzon/clock-app.git

Builds:
  - versionName: '1.0'
    versionCode: 1
    commit: v1.0
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: '1.0'
CurrentVersionCode: 1
```

> **Note before submitting to `fdroiddata`**:
> 1. Tag a release (e.g., `v1.0`) in your GitHub repository matching `versionName` and `versionCode` in `app/build.gradle.kts`.
> 2. Verify that `Repo` and `SourceCode` point to the exact GitHub repository containing this Android project.
> 3. Optionally add phone screenshots to `fastlane/metadata/android/ja-JP/images/phoneScreenshots/` and `en-US/images/phoneScreenshots/`.
