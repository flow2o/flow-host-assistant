# FLOW HOST Assistant V1.0

Consent-based Android screen-capture prototype. Min Android 10 (API 29), Kotlin, Jetpack Compose.

## Included
- Dashboard and monitoring status
- User-approved MediaProjection capture session
- Foreground service notification
- Manual screenshot capture from latest captured frame
- In-app screenshot file list and delete action
- Automatic deletion of screenshots older than 7 days

## Not included yet
- Automatic PUBG match start/end detection
- Automatic result-screen classification
- Telegram/backend upload
- Second-device streaming
- PUBG account login or password collection

These are intentionally deferred until real, user-provided PUBG result-screen samples and a verified integration design are available. Closing PUBG removes its screen; the app cannot capture a game screen that no longer exists.

## Build
Open in Android Studio with JDK 17 and Android SDK 35, sync Gradle, then Build > Build APK(s). A Gradle wrapper is not bundled; Android Studio can generate it. For Google Play, prepare a signed AAB, privacy policy, Data safety form, and Play Console review.

## Test on device
1. Install the debug APK on Android 10+.
2. Open app and tap Start.
3. Approve Android's screen-capture prompt.
4. Switch to a screen you are allowed to capture.
5. Return to app and tap "Hozir screenshot olish".
6. Confirm the file appears in the list.
7. Tap Stop to end capture.

Screenshots are stored in the app-specific external files directory and removed after 7 days. Uninstalling the app removes app-specific files.


## V1.1 changes
- Added Usage Access based foreground-app detection for PUBG Global (`com.tencent.ig`) and PUBG KR (`com.pubg.krmobile`).
- Screenshot saving is rejected unless one of the supported PUBG packages is the most recently foregrounded app.
- Added a persistent notification action (`PUBG screenshot`) so capture can be requested while PUBG is in front.
- Added screenshot preview in the app.
- Added a Usage Access settings shortcut and Android 13+ notification permission request.

### First-time setup
1. Install the APK.
2. Open FLOW HOST Assistant and grant notification permission.
3. Open `Usage Access sozlamalari`, find FLOW HOST Assistant, and allow usage access.
4. Return to the app and press `Boshlash`; approve Android screen-capture permission.
5. Open PUBG Global or PUBG KR. Use the ongoing FLOW HOST notification action `PUBG screenshot`.
6. Return to the app to view saved screenshots.

### Limitations
- Android Usage Access reports the foreground app with some delay; it is not a cryptographic guarantee of which pixels are visible. The screenshot may include system overlays if they are visible at capture time.
- This version does not automatically detect match start/end or parse results.
- MediaProjection requires explicit Android user consent and may stop when Android revokes the session.
- Test on both PUBG Global and KR on the target phone before relying on it in a tournament.
