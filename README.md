# SpamShield

A small, open-source spam call blocker for Android 10+, built for Pakistani numbers
(Jazz/Zong/Ufone/Telenor promo lines).

**It does not replace your phone app.** It uses Android's built-in *Caller ID & spam app*
slot (`CallScreeningService`), so your normal dialer, call screen and contacts stay the same.

## What it blocks
- Short codes (off by default; when turned on, 4 digits or fewer, adjustable up to 6), e.g. `4444`, `7001`.
  Emergency numbers 911, 15, 16, 115, 1122, 130 and 1915 are never blocked (this list is not exhaustive: use the allow list)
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
Push to GitHub. The workflow (actions pinned to commit SHAs, write access only in the publish job) runs
the unit tests and lint, builds a non-debuggable release APK with a SHA-256 checksum, and publishes it as a
versioned `vX.Y` release plus a rolling `latest` pre-release.

Signing: no key is committed. Store a keystore as the `SIGNING_KEYSTORE_B64` repo secret
(plus `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`). Without it, each CI run
signs with a throwaway debug key and an update must be installed after uninstalling the old version.

Not yet done for Google Play: Android App Bundle (`bundleRelease`) signed with a separate Play upload key,
Play App Signing, store listing and Data Safety form, real-device QA.

Local build: Android SDK + `./gradlew assembleRelease` (wrapper pins Gradle 8.11.1, JDK 17).

## Install on a Xiaomi / Redmi (HyperOS)
1. Download `SpamShield.apk` from the Releases page on the phone and open it. Allow "install unknown apps" for your browser/file manager when asked.
2. Open SpamShield → **Turn on spam blocking** → choose SpamShield as the Caller ID & spam app.
3. If calls are not being blocked: Settings → Apps → Manage apps → SpamShield → turn on **Autostart**, and set Battery saver to **No restrictions**.

MIT licensed.
