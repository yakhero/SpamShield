# SpamShield

A small, open-source spam call blocker for Android 10+, built for Pakistani numbers
(Jazz/Zong/Ufone/Telenor promo lines).

**It does not replace your phone app.** It uses Android's built-in *Caller ID & spam app*
slot (`CallScreeningService`), so your normal dialer, call screen and contacts stay the same.

## What it blocks
- Short codes (default: 6 digits or fewer, e.g. `4444`, `7001`), which is how most operator promo calls arrive
- Your own block list, including whole series with `*` (e.g. `0300123*`) for companies that rotate numbers
- Optional strict mode: everyone not in contacts or the allow list

Saved contacts are never blocked: Android does not send their calls to a screening app that has no
contacts permission, and SpamShield asks for no permissions at all. The allow list overrides every rule.
Blocked calls still show in your call log, and the app keeps a history where you can *Allow* a number.

## What it cannot do (Android limits, not a missing feature)
- **Hidden / private numbers**: Android does not pass these calls to screening apps.
- **Block SMS**: only the default SMS app can do that. Use PTA's Do Not Call Register
  (free; Jazz: SMS `SUB` to `3627`, PTA general instruction: `REG` to `3627`) and the Block/Spam option in your Messages app.
- **Record calls**: Android does not let ordinary apps capture both sides of a call.

## Privacy
No permissions, no internet, no third-party libraries. Lists and history are excluded from cloud backup
and device transfer. See [PRIVACY.md](PRIVACY.md).

## Build
Push to GitHub. The workflow runs the unit tests and lint, builds the APK and publishes it as the
`latest` release, so you can download `SpamShield.apk` straight onto the phone.

Signing: no key is committed. Store a keystore as the `SIGNING_KEYSTORE_B64` repo secret
(plus `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`). Without it, each CI run
signs with a throwaway debug key and an update must be installed after uninstalling the old version.

Not yet done for Google Play: release build type, Android App Bundle (`bundleRelease`), Play App Signing upload key.

Local build: Android SDK + `gradle assembleDebug` (Gradle 8.11.1+, JDK 17).

## Install on a Xiaomi / Redmi (HyperOS)
1. Download `SpamShield.apk` from the Releases page on the phone and open it. Allow "install unknown apps" for your browser/file manager when asked.
2. Open SpamShield → **Turn on spam blocking** → choose SpamShield as the Caller ID & spam app.
3. If calls are not being blocked: Settings → Apps → Manage apps → SpamShield → turn on **Autostart**, and set Battery saver to **No restrictions**.

MIT licensed.
