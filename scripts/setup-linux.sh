#!/usr/bin/env bash
set -euo pipefail

ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
PROJECT_ROOT="${PROJECT_ROOT:-$(pwd)}"

echo "==> Installing JDK 17"
if ! command -v java >/dev/null 2>&1; then
  sudo apt-get update
  sudo apt-get install -y openjdk-17-jdk curl unzip
fi

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
export PATH="$JAVA_HOME/bin:$PATH"

echo "==> Installing Android command line tools"
mkdir -p "$ANDROID_SDK_ROOT"
cd "$ANDROID_SDK_ROOT"
if [ ! -f commandlinetools-linux.zip ]; then
  curl -L "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip" -o commandlinetools-linux.zip
fi
unzip -o commandlinetools-linux.zip
mkdir -p "$ANDROID_SDK_ROOT/cmdline-tools/latest"
if [ -d "$ANDROID_SDK_ROOT/cmdline-tools/cmdline-tools" ]; then
  cp -r "$ANDROID_SDK_ROOT/cmdline-tools/cmdline-tools"/* "$ANDROID_SDK_ROOT/cmdline-tools/latest/"
fi

export ANDROID_HOME="$ANDROID_SDK_ROOT"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"

echo "==> Accepting Android SDK licenses"
yes | sdkmanager --sdk_root="$ANDROID_HOME" --licenses

echo "==> Installing SDK packages"
sdkmanager --sdk_root="$ANDROID_HOME" "platform-tools" "platforms;android-34" "build-tools;34.0.0"

echo "==> Writing local.properties"
echo "sdk.dir=$ANDROID_SDK_ROOT" > "$PROJECT_ROOT/local.properties"

echo "==> Done. You can now run: ./gradlew testDebugUnitTest or ./gradlew assembleDebug"
