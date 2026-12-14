# Clock (`si.f5.hamusata.clock`)

Android clock application inspired by [`hamuzon/clock-app`](https://github.com/hamuzon/clock-app) (`https://clock.hamusata.f5.si/`) and [`1unarw/clock_app`](https://github.com/1unarw/clock_app).

## Features

- **Main Clock (時計)**: Pure black (`#000000`) & white (`#FFFFFF`) display using the **Potta One** font (`HH:mm:ss` and `yy/MM/dd`), automatically synchronized with `api-time.hamusata.f5.si` and `api-time.hamuzon-jp.f5.si` (`/api/sync` NTP latency compensation + `/api/ip` fallback, refreshed every 5 minutes).
- **Automatic Desk Clock Mode (置き時計モード)**: Rotating the device to landscape on the Clock tab hides system bars and navigation chrome automatically, keeps the screen awake, and applies a subtle 1-minute OLED burn-in shift.
- **World Clock (世界時計)**: Track global timezones with live day/night status, selectable date/offset display modes (Date, Date + Diff, Time Only), and UTC offsets.
- **Timer (タイマー)**: Countdown ring with presets, custom hour/minute/second steppers, `+1 min`, and sound/vibration/notification alerts.
- **Stopwatch (計測)**: High-precision centisecond elapsed time (`MM:SS.cc`) and horizontal lap split cards.
- **Alarm (アラーム)**: Persistent local alarms with weekday repeat schedules, dial/keyboard time picker switcher in portrait & landscape, labels, sound/vibration toggles, and ringtone preview.

---

## 日本語

[`hamuzon/clock-app`](https://github.com/hamuzon/clock-app)（`https://clock.hamusata.f5.si/`）および [`1unarw/clock_app`](https://github.com/1unarw/clock_app) に着想を得た Android 向け時計アプリです。

### 主な機能

- **時計（Main Clock）**: **Potta One** フォントを用いた純黒（`#000000`）× 白（`#FFFFFF`）の高コントラスト表示（`HH:mm:ss` / `yy/MM/dd`）に対応し、`api-time.hamusata.f5.si` と `api-time.hamuzon-jp.f5.si`（`/api/sync` のレイテンシ補正付き時刻同期＋`/api/ip` フォールバック、5分ごとに自動更新）で正確な時刻を同期します。
- **自動置き時計モード（Automatic Desk Clock Mode）**: 時計タブ表示中に端末を横向きにするとシステムバーとナビゲーションバーを自動で非表示にし、画面を常時点灯したまま1分ごとの微細な OLED 焼き付き防止シフトを適用します。
- **世界時計（World Clock）**: 世界各地のタイムゾーンを昼夜アイコン・UTC オフセット付きで管理でき、表示形式（日付・時差付き日付・時刻のみ）を切り替えられます。
- **タイマー（Timer）**: カウントダウンリング、プリセットボタン、時・分・秒の個別ステップ操作、`+1分` ボタン、およびサウンド・バイブレーション・通知アラートに対応しています。
- **計測（Stopwatch）**: 1/100秒単位（`MM:SS.cc`）の高精度計測と、横スクロール／横画面対応のラップタイム記録カードを備えています。
- **アラーム（Alarm）**: 曜日ごとの繰り返し設定、縦・横画面対応のダイヤル／数値入力切り替え、ラベル設定、サウンド／バイブレーション切り替え、着信音プレビューに対応したローカルアラーム機能です。
