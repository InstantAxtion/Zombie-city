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
app=com.instantaxtion.zombiesandbox.atlas
adb install ZombieCity-3.8.0.apk
adb install -r "$apk"
adb shell settings put secure immersive_mode_confirmations confirmed
adb logcat -c
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
for i in {1..60}; do
 adb logcat -d > "$RUNNER_TEMP/city.log"
 if grep -q 'READY S12 population 23372215 menu true' "$RUNNER_TEMP/city.log"; then break; fi
 sleep 2
done
grep -E 'Atlas|Zombie City:|FATAL EXCEPTION|AndroidRuntime' "$RUNNER_TEMP/city.log" | tail -40 || true
grep 'READY S12 population 23372215 menu true' "$RUNNER_TEMP/city.log"
adb shell pidof "$app"
# Wait for Android to present the first frames after app startup.
sleep 10
# A slow cold boot can leave a Pixel Launcher dialog over the foreground game.
# Only dismiss that specific launcher dialog on this disposable emulator.
for attempt in 1 2 3; do
    adb shell uiautomator dump /sdcard/city-view.xml >/dev/null
    adb exec-out cat /sdcard/city-view.xml > "$RUNNER_TEMP/city-view.xml"
    if ! grep -q "Pixel Launcher.*responding" "$RUNNER_TEMP/city-view.xml"; then break; fi
    python3 - "$RUNNER_TEMP/city-view.xml" <<'PYCODE'
import re, subprocess, sys, xml.etree.ElementTree as ET
nodes=list(ET.parse(sys.argv[1]).iter("node"))
assert any("Pixel Launcher" in n.get("text","") and "responding" in n.get("text","") for n in nodes)
button=next(n for n in nodes if n.get("text")=="Wait" and n.get("package")=="android")
x,y,r,b=map(int,re.findall(r"[0-9]+",button.get("bounds")))
subprocess.run(["adb","shell","input","tap",str((x+r)//2),str((y+b)//2)],check=True)
PYCODE
    sleep 2
done
adb shell dumpsys window | grep -F mCurrentFocus | grep -F "$app"
adb exec-out screencap -p > menu.png
adb shell pm path com.instantaxtion.zombiesandbox.mobile
adb shell pm path "$app"
wait_log(){
 for i in $(seq 1 90);do
  adb logcat -d -s Atlas:I AndroidRuntime:E > "$RUNNER_TEMP/atlas.log"
  if grep -F "$1" "$RUNNER_TEMP/atlas.log"; then return; fi
  if grep -F 'FATAL EXCEPTION' "$RUNNER_TEMP/atlas.log";then break;fi
  sleep 2
 done
 cat "$RUNNER_TEMP/atlas.log"
 exit 1
}
tap_layout(){
 wait_log "LAYOUT $1 "
 read -r x y < <(awk -v mode="$1" -v fraction="$2" -v offset="$3" '/LAYOUT/ && $(NF-3)==mode { x=int($(NF-2)*fraction);y=int($(NF-1)+$NF*offset) } END{print x,y}' "$RUNNER_TEMP/atlas.log")
 adb shell input tap "$x" "$y"
 sleep 2
}
tap_layout 1 .75 145
wait_log 'BENCH Florida'
adb shell input keyevent 4
sleep 2
tap_layout 1 .5 35
wait_log "Florida board opened"
tap_layout 2 .5 73
wait_log "Placed 1000"
tap_layout 2 .16 127
wait_log "Clock started"
sleep 4
adb exec-out screencap -p > florida.png
adb shell input keyevent KEYCODE_HOME
wait_log 'Saved tick'
adb shell am force-stop "$app"
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
sleep 5
tap_layout 1 .75 91
wait_log "restored true tick"
grep -E 'restored true tick [1-9]' "$RUNNER_TEMP/atlas.log"

sleep 2
adb shell monkey -p "$app" -c android.intent.category.LAUNCHER 1
sleep 5
adb shell pidof "$app"
adb logcat -b crash -d > "$RUNNER_TEMP/crashes"
if grep -F "$app" "$RUNNER_TEMP/crashes"; then exit 1; fi
adb logcat -d > "$RUNNER_TEMP/city.log"
if grep -E 'Zombie City: .*failed:' "$RUNNER_TEMP/city.log"; then exit 1; fi
