# SpamShield

A small, open-source spam call blocker for Android 10+, built for Pakistani numbers
(Jazz/Zong/Ufone/Telenor promo lines).

**It does not replace your phone app.** It uses Android's built-in *Caller ID & spam app*
slot (`CallScreeningService`), so your normal dialer, call screen and contacts stay the same.

## What it blocks
- Short codes (default: 6 digits or fewer, e.g. `4444`, `7001`), which is how most operator promo calls arrive
- Hidden / private numbers
- Your own block list, including whole series with `*` (e.g. `0300123*`) for companies that rotate numbers
- Optional strict mode: everyone not in contacts or the allow list

Saved contacts and the allow list are never blocked. Blocked calls still show in your call log,
and the app keeps a history where you can *Allow* a number or *Report* it to PTA (SMS to 9000).

## What it cannot do (Android limits, not a missing feature)
- **Block SMS**: only the default SMS app can do that. Use PTA's Do Not Call Register
  (SMS `REG` to `3627`, free) and the Block/Spam option in your Messages app.
- **Record calls**: Android does not let ordinary apps capture both sides of a call.

## Privacy
No internet permission. Settings and history are stored only on the phone.

## Build
Push to GitHub. The workflow in `.github/workflows/build.yml` builds the APK and publishes it
as the `latest` release, so you can download `SpamShield.apk` straight onto the phone.

Local build: Android SDK + `gradle assembleDebug` (Gradle 8.10+, JDK 17).

## Install on a Xiaomi / Redmi (HyperOS)
1. Download `SpamShield.apk` from the Releases page on the phone and open it. Allow "install unknown apps" for your browser/file manager when asked.
2. Open SpamShield → **Turn on spam blocking** → choose SpamShield as the Caller ID & spam app.
3. Allow contacts access.
4. If calls are not being blocked: Settings → Apps → Manage apps → SpamShield → turn on **Autostart**, and set Battery saver to **No restrictions**.

MIT licensed.
