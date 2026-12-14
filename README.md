# Easy Sync

[ไทย](README.th.md) | English

Easy Sync is an Android app that reads Mobile Banking notifications on a device you own and forwards each money-in / money-out event to an API you choose.

- The phone that runs the app must stay online.
- You set the API endpoint inside the app. No access code is needed.
- The app reads notifications only after you turn on `Notification Access` yourself.
- Use it only on devices and accounts you are allowed to use.

> **Disclaimer:** This project is not affiliated with any bank. Parsing rules can break when a bank changes its notification format. Do not use it as the only record of your money. Check the laws and the terms of service that apply to you before you use it.

## What works today

- A `NotificationListenerService` receives notifications from banking apps.
- It parses money in / money out, the balance, the app name, title, text and time.
- It sends the data to your API as `POST JSON`.
- If the endpoint is a Discord webhook, it sends a Discord embed instead.
- If no endpoint is set, or sending fails, the event is kept in a local queue and retried later.
- It ignores webhook loops from Discord notifications and skips duplicates within 3 minutes.
- It accepts only known banking and wallet apps. Shopping and social apps (Shopee, TikTok, and others) are dropped.
- It filters out ads and failed transactions (for example a declined card) before saving.
- Sent text has no repeated sentences. The amount comes from context (amount, balance, transfer), not from an ad price.
- It skips the same event when two banking apps report it within 2 minutes.
- Buttons clear the records and the waiting queue.
- The UI has four pages: Home, API, Records, Settings.
- Home shows today's net amount card, the in/out split, and the last 3 events.
- Records filters by all / in / out and groups by day (today, yesterday).
- The dashboard shows money in, money out, event count, sent count, queue, errors and average delay.
- Smooth animation: a still background, short card fade-in, and a slow breathing status dot.
- A `Send test` button posts a sample payload to the API.
- A button opens the `Notification Access` screen.

## Requirements

- Android Studio Stable. The confirmed build used `Android Studio Quail 1 | 2026.1.1 Patch 2`, from <https://developer.android.com/studio>.
- JDK 17 or newer.
- The build below was confirmed with:

| Item | Version |
| --- | --- |
| Gradle Wrapper | 9.5.1 |
| Android Gradle Plugin | 9.2.1 |
| Compile SDK | 36 |
| Build Tools | 36.0.0 |
| WorkManager | 2.9.1 |
| JUnit | 4.13.2 |
| App version | 1.5.0 |

## Build and test

```powershell
.\gradlew.bat --no-daemon assembleDebug testDebugUnitTest
```

The APK is at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Unit tests cover money in/out detection, amount selection, ad filtering, failed transaction filtering, duplicate detection, retry and backoff, queue thresholds, the HTTPS policy, and reading the API response.

## API contract

Set the endpoint to a URL that accepts `POST`:

```text
https://your-domain.example/easysync/webhook
```

Headers the app sends:

```text
Content-Type: application/json; charset=utf-8
User-Agent: EasySync-Android/1.2
Idempotency-Key: <event_id>
```

Example payload:

```json
{
  "event_id": "com.scb.phone:abcd1234:1783500000000",
  "source": "notification",
  "package_name": "com.scb.phone",
  "app_name": "SCB EASY",
  "title": "เงินเข้า",
  "text": "รับโอน 1,234.56 บาท",
  "raw_text": "เงินเข้า รับโอน 1,234.56 บาท",
  "direction": "IN",
  "amount": 1234.56,
  "amount_cents": 123456,
  "amount_text": "1,234.56",
  "currency": "THB",
  "occurred_at": 1783500000000,
  "received_at": 1783500000123,
  "device_id": "generated-device-id",
  "app_version": "1.5.0",
  "idempotency_key": "com.scb.phone:abcd1234:1783500000000"
}
```

`direction` is `IN`, `OUT` or `UNKNOWN`.

### Discord webhook

Paste a Discord webhook URL in the endpoint field. These hosts are supported:

```text
https://discord.com/api/webhooks/...
https://discordapp.com/api/webhooks/...
```

The app then sends an embed: green for money in, red for money out, with the amount, direction, bank app, package name, device ID, event ID and the full message.

## Mock API

`mock-api/` contains a test server.

```powershell
powershell -ExecutionPolicy Bypass -File .\mock-api\start.ps1
Invoke-RestMethod http://127.0.0.1:3000/health
```

For a phone on ADB, reverse the port:

```powershell
.\.android-sdk\platform-tools\adb.exe reverse tcp:3000 tcp:3000
```

Then set the endpoint to `http://127.0.0.1:3000/easysync/webhook`, or press `ใช้ Mock API ผ่าน ADB` in the app. Received events are written to `mock-api/logs/events.jsonl`.

Stop the server with `powershell -ExecutionPolicy Bypass -File .\mock-api\stop.ps1`.

## Install and set up on a phone

1. Install the APK on the Android device you use.
2. Keep the internet connection on.
3. Open Easy Sync and enter the API endpoint.
4. Press `Send test` to check that the API accepts the data.
5. Turn on `Notification Access` for the app.
6. Set the battery setting to `Unrestricted` so background sync keeps running.
7. Send a real money-in or money-out notification from a banking app to test.

## Queue and retry

- Events and their send state are stored in SQLite (`easy_sync_events.db`), not in SharedPreferences.
- The queue no longer stops at 80 items, and old items are never deleted automatically.
- Each item has a state: `PENDING`, `SENDING`, `SUCCESS` or `FAILED`, with an attempt count and the last error.
- `WorkManager` retries in the background with exponential backoff (15 seconds up to 3 hours) and waits for a network.
- Work is unique, so two sends never run at once, and it survives an app close or a reboot.
- Items left in `SENDING` after a crash are set back to `PENDING`.
- Permanent errors (for example HTTP 400) stop automatic retry. The user must press retry in the app.
- Old queue data from earlier versions is imported once and never deleted.

### Idempotency

The app sends the header `Idempotency-Key` and the field `idempotency_key`, both equal to `event_id`.

Limit: your server must check this key and must not store a duplicate. Without server support, the app still prevents duplicates on the phone, but the whole system is not guaranteed.

## Security notes

- The app uses HTTPS only. Plain HTTP is allowed only for `127.0.0.1` and `localhost` (mock API), set in `app/src/main/res/xml/network_security_config.xml`.
- Tokens and endpoint secrets are never written to logcat.
- Keep Play Protect on. Install a signed APK from a source you trust.

## Privacy

The app reads banking notifications on the device. The parsed event is sent only to the endpoint you enter. Nothing is sent to the author. The queue and events stay on the phone in app-private storage.

## Contributing

Issues and pull requests are welcome. Run the tests before you open a PR. Do not add new permissions without a reason.

## License

MIT. See [LICENSE](LICENSE).

## Screenshots

Taken on a real device (Android 16, 720x1608). Personal data is masked: account names, the API endpoint, the device ID and account numbers.

| Home | API |
| --- | --- |
| <img src="docs/screenshots/01-home.png" width="260" alt="Home page with today's net amount"> | <img src="docs/screenshots/02-api.png" width="260" alt="API page with the endpoint field"> |
| **Records** | **Settings** |
| <img src="docs/screenshots/03-records.png" width="260" alt="Records page grouped by day"> | <img src="docs/screenshots/04-settings.png" width="260" alt="Settings page with queue state"> |
