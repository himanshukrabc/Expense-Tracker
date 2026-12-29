# Build and share Expense Tracker

## Share a test APK

From the project directory, run:

```sh
./dev-build.sh :app:assembleDebug
```

The APK is `app/build/outputs/apk/debug/app-debug.apk`. The latest verified copy is also saved one directory above this project as `expense-tracker-debug.apk`.

Send that APK as a file or a private download link. The recipient opens it on Android and allows installation from that source when prompted. This is a debug-signed build for testing, not a production release. Building with Gradle's assembleDebug task creates an installable artifact; Android Studio's Run action can instead produce a test-only APK. [Android build documentation](https://developer.android.com/build/build-for-release)

## Create a release

In Android Studio, use **Build → Generate Signed App Bundle or APK → APK**. Create or select your keystore, choose the `app` module and the `release` variant, then build. Keep the keystore outside this repository and retain its passwords for future updates. Do not send the keystore with your APK. For Google Play, choose **Android App Bundle** in the same wizard. [Android signing guide](https://developer.android.com/studio/publish/app-signing)

Your Samsung currently runs the debug-signed build. A release signed with a different key cannot replace it in place. Do not uninstall the existing app just to change keys: its transactions are stored locally and app backup is disabled. Keep using the test APK on that phone until an export/restore flow is available. [Signing and updates](https://developer.android.com/studio/publish/app-signing)

Increase `versionCode` in `app/build.gradle.kts` for subsequent distributed releases.

Because this app reads SMS, Google Play distribution requires the SMS-permission declaration and policy review. SMS-based money management is a listed exception category, subject to approval. [Google Play SMS policy](https://support.google.com/googleplay/android-developer/answer/10208820?hl=en)

## Icon assets

The launcher uses a native mint ledger/receipt mark on the Midnight background, with money-in/out arrows. Android adaptive icons support launcher masks; Android 13+ has a monochrome themed variant. The editable source is `design/launcher-icon.svg`; Android vectors are in `app/src/main/res/drawable/`. The rendered 512px artwork is `design/launcher-icon.png`.

Design brief: “A minimal mint receipt/ledger with opposing money-in and money-out arrows on a near-black Midnight background. Flat, no words, centered within Android's adaptive-icon safe area.” Created as native vectors following the imagegen skill's native-icon guidance; no image-generation model or API was used.
