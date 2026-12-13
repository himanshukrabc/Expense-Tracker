# Expense Tracker — step 1

Native Android starter using Kotlin and Jetpack Compose. This stage displays a welcome screen; SMS parsing, local storage, and SMS permissions are not implemented yet.

## Open and run

1. Install Android Studio from https://developer.android.com/studio and complete its setup wizard.
2. Select **Open** and choose this `expense-tracker` folder (not the `app` folder).
3. In **Settings → Build, Execution, Deployment → Build Tools → Gradle**, select/download **JDK 17** as the Gradle JDK. The project's Gradle 8.13 must not run on Java 25/26.
4. In **Tools → SDK Manager**, install Android SDK Platform 36, Android SDK Build-Tools 35.0.0, Platform-Tools, and Android Emulator. Accept SDK license prompts.
5. Sync the project. The first sync downloads Gradle and Maven dependencies and requires internet access.
6. In **Tools → Device Manager**, create a phone emulator with an API 36 system image. On Apple Silicon, choose an ARM64 image.
7. Select the `app` configuration and your emulator, then click Run.

Expected result: a screen titled **Expense Tracker** showing **Project setup complete**. Rotate the emulator and reopen the app; the screen should still render normally.

Alternatively, connect an Android 8.0+ phone with USB debugging enabled, approve its debugging prompt, select the phone, and click Run.

## Command-line build

Set JAVA_HOME to a JDK 17 installation. Let Android Studio create `local.properties` with your SDK path, or set ANDROID_HOME to your Android SDK directory.

```sh
./gradlew :app:assembleDebug
./gradlew :app:lintDebug
```

APK location after a successful build: `app/build/outputs/apk/debug/app-debug.apk`.

## Version control

From this directory:

```sh
git init
git add .
git commit -m "Create Android Compose starter"
```

The ignore file excludes SDK paths, build output, and IDE-specific files. No signing keys or machine-specific SDK paths are included.

## Next milestone

Add a plain Kotlin SMS parser, parser fixtures, Room storage, and a screen to paste sample messages. Connect inbox access only after the sample-message workflow works.

## Setup on this Mac

Android Studio is installed in `/Applications/Android Studio.app`. Local SDK and JDK 17 installations are stored in the chat workspace's `work/android-sdk` and `work/jdk17` directories. Keep `work/` while using this setup. Machine-specific project settings point to these installations and are ignored by Git.

Run `./dev-build.sh` from this directory to build and lint with the configured tools. This helper is specific to the current workspace; use the standard setup above when moving the project to another computer.

## Verification

Debug build and Android lint succeeded. Lint has five warnings (dependency/tool updates, backup rules, missing app icon) and no errors. The APK was installed and launched successfully on ExpenseTracker_API36. The welcome screen was checked through its UI hierarchy and screenshot.

Android Studio was opened with the project; its initial UI setup could not be inspected because the desktop UI tool timed out.
