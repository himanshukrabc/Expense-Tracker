#!/bin/sh
set -eu
PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
export JAVA_HOME="$PROJECT_DIR/../../work/jdk17/Contents/Home"
export ANDROID_HOME="$PROJECT_DIR/../../work/android-sdk"
export GRADLE_USER_HOME="$PROJECT_DIR/../../work/gradle-home"
cd "$PROJECT_DIR"
if [ "$#" -eq 0 ]; then
    set -- :app:assembleDebug :app:lintDebug
fi
exec ./gradlew "$@" --console=plain
