#!/usr/bin/env bash
set -euo pipefail
ROOT=/tmp/android-toolchain
mkdir -p "$ROOT/sdk/cmdline-tools" "$ROOT/gradle"

echo "== JDK =="
curl -fsSL -o /tmp/jdk17.tar.gz "https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.13%2B11/OpenJDK17U-jdk_x64_linux_hotspot_17.0.13_11.tar.gz"
mkdir -p "$ROOT/jdk"
tar -xzf /tmp/jdk17.tar.gz -C "$ROOT/jdk" --strip-components=1
rm /tmp/jdk17.tar.gz

echo "== cmdline-tools =="
curl -fsSL -o /tmp/cmdline-tools.zip "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
rm -rf /tmp/cmdline-tools
mkdir -p /tmp/cmdline-tools
unzip -q /tmp/cmdline-tools.zip -d /tmp/cmdline-tools
rm -rf "$ROOT/sdk/cmdline-tools/latest"
mv /tmp/cmdline-tools/cmdline-tools "$ROOT/sdk/cmdline-tools/latest"
rm /tmp/cmdline-tools.zip

echo "== SDK packages =="
export JAVA_HOME="$ROOT/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
(yes || true) | "$ROOT/sdk/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ROOT/sdk" --licenses >/dev/null || true
(yes || true) | "$ROOT/sdk/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ROOT/sdk" "platform-tools" "platforms;android-35" "build-tools;35.0.0"

echo "== Gradle =="
curl -fsSL -o /tmp/gradle.zip "https://services.gradle.org/distributions/gradle-8.9-bin.zip"
unzip -q /tmp/gradle.zip -d "$ROOT/gradle"
rm /tmp/gradle.zip

echo "== DONE =="
"$ROOT/jdk/bin/java" -version
ls "$ROOT/gradle"
