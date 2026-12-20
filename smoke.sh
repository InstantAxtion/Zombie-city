#!/usr/bin/env bash
set -euo pipefail
apk=$1
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
image="system-images;android-35;google_apis;x86_64"
sdkmanager --install "emulator" "$image" >/dev/null
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
avd="$ANDROID_AVD_HOME/citytest.avd"
avdmanager create avd -f -n citytest -k "$image" -p "$avd" -d pixel_5 <<<no
test -s "$avd/config.ini"
printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-35\n' "$avd" > "$ANDROID_AVD_HOME/citytest.ini"
emulator -list-avds | grep -Fx citytest
sudo chmod 666 /dev/kvm
adb start-server
emulator @citytest -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader -memory 3072 -cores 2 > "$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
trap 'tail -50 "$RUNNER_TEMP/emulator.log"; adb emu kill || true' EXIT
for i in {1..90}; do
 kill -0 "$pid"
 if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; then break; fi
 sleep 2
done
adb shell getprop ro.build.version.sdk
adb shell input keyevent 82
if [[ "$apk" == ZombieCity-3.12.apk ]]; then
  echo "c8dcf8d70bb22c09d6e07e6064d0d990e1c319ef42a091ef0595400dd6075bf2  ZombieCity-3.11.apk" | sha256sum -c -
  adb install ZombieCity-3.11.apk
  adb install -r "$apk"
  adb shell dumpsys package com.instantaxtion.zombiecity3 > "$RUNNER_TEMP/installed.txt"
  grep -F "versionName=3.12" "$RUNNER_TEMP/installed.txt"
else
  adb install "$apk"
fi
app=com.instantaxtion.zombiecity3
adb logcat -c
adb shell monkey -p "$app" -c android.intent.category.LAUNCHER 1
for i in {1..60}; do
 adb logcat -d > "$RUNNER_TEMP/city.log"
 if grep -q 'ZCS simulation running' "$RUNNER_TEMP/city.log"; then break; fi
 sleep 2
done
grep -Ei 'Godot|ZCS |FATAL EXCEPTION|Fatal signal' "$RUNNER_TEMP/city.log" | tail -40 || true
grep 'ZCS ready' "$RUNNER_TEMP/city.log"
grep 'ZCS simulation running' "$RUNNER_TEMP/city.log"
adb shell pidof "$app"
adb shell input keyevent KEYCODE_HOME
sleep 2
adb shell monkey -p "$app" -c android.intent.category.LAUNCHER 1
sleep 4
adb shell pidof "$app"
adb logcat -b crash -d > "$RUNNER_TEMP/crashes"
if grep -F "$app" "$RUNNER_TEMP/crashes"; then exit 1; fi
