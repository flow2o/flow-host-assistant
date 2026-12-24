# FLOW HOST Assistant V1.2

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

## V1.2
- Floating capture button (hidden while capturing) replaces the notification action.
- Supports single-app sharing (Android 14 QPR2+) and rotation.
- Frames are converted only on demand.
- In full-screen mode, banners and other overlays can still appear in a screenshot.
