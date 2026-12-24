#!/usr/bin/env bash
# End-to-end test on a disposable GitHub Android runner. Run from the APK directory.
set -euo pipefail
apk=${1:?Path to signed APK required}
: "${RUNNER_TEMP:?Requires a disposable Android runner}"
: "${ANDROID_HOME:?Requires the Android SDK}"
test -s "$apk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
app=com.instantaxtion.zombiesandbox.atlas
component="$app/com.instantaxtion.zombiesandbox.MainActivity"
image="system-images;android-35;default;x86_64"
sdkmanager --install emulator "$image" >/dev/null
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$RUNNER_TEMP/streets-avd"
mkdir -p "$ANDROID_AVD_HOME"
avd="$ANDROID_AVD_HOME/streets.avd"
avdmanager create avd -f -n streets -k "$image" -p "$avd" -d pixel_5 <<<no
test -s "$avd/config.ini"
printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-35\n' "$avd" > "$ANDROID_AVD_HOME/streets.ini"
emulator -list-avds | grep -Fx streets
if [[ ! -w /dev/kvm ]]; then
    [[ ${GITHUB_ACTIONS:-} == true ]]
    sudo setfacl -m "u:$(id -un):rw" /dev/kvm || {
        sudo chgrp "$(id -gn)" /dev/kvm
        sudo chmod g+rw /dev/kvm
    }
fi
test -w /dev/kvm
adb start-server
adb(){
    timeout --kill-after=4s 45s "$ANDROID_HOME/platform-tools/adb" "$@"
}
if adb devices | grep -Eq '^[^[:space:]]+[[:space:]]+(device|offline|unauthorized)'; then
    echo 'Refusing to run alongside other connected devices'
    exit 1
fi
export ANDROID_SERIAL=emulator-5554
emulator @streets -port 5554 -feature -Vulkan -no-window -no-audio -no-snapshot \
    -no-boot-anim -gpu software -memory 3072 -cores 2 > "$RUNNER_TEMP/streets-emulator.log" 2>&1 &
emupid=$!
finish(){
    local status=$?
    set +e
    if (( status )); then
        adb exec-out screencap -p > failure.png
        adb shell dumpsys window | grep mCurrentFocus
        adb logcat -d -s Atlas:V Streets:V AndroidRuntime:E | tail -75
        tail -20 "$RUNNER_TEMP/streets-emulator.log" | grep -vE 'adb.pubkey|Sending adb public key'
    fi
    adb emu kill
    exit "$status"
}
trap finish EXIT

for attempt in {1..90}; do
    kill -0 "$emupid"
    if [[ $(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; then break; fi
    sleep 2
done
[[ $(adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]]
[[ $(adb shell getprop ro.build.version.sdk | tr -d '\r') == 35 ]]
adb shell wm size
adb shell wm density
adb shell input keyevent KEYCODE_MENU
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put secure immersive_mode_confirmations confirmed
adb install ../../ZombieCity-7.1.0.apk
adb shell pm path "$app"
adb logcat -c

wait_log(){
    for attempt in {1..60}; do
        adb logcat -d -s Atlas:V Streets:V AndroidRuntime:E > "$RUNNER_TEMP/streets.log"
        if grep -F 'FATAL EXCEPTION' "$RUNNER_TEMP/streets.log"; then return 1; fi
        if grep -F "$1" "$RUNNER_TEMP/streets.log"; then return 0; fi
        sleep 1
    done
    echo "Timed out waiting for $1"
    return 1
}

# Resolve every target against the latest accessibility tree, including virtual
# buttons on the game canvas. No device-specific screenshot coordinates.
ui(){
    python3 - "$app" "$@" <<'PY'
import re, subprocess, sys, time, xml.etree.ElementTree as ET
app, operation, needle = sys.argv[1:4]
def adb(*args):
    return subprocess.check_output(["adb", *args],timeout=30)
def bounds(n):
    return tuple(map(int,re.findall(r"-?\d+",n.get("bounds",""))))
def tap(n):
    x,y,r,b=bounds(n)
    print("Tap",n.get("text"),n.get("bounds"),flush=True)
    adb("shell","input","tap",str((x+r)//2),str((y+b)//2))
def matches(nodes, key):
    for n in nodes:
        if n.get("package") != app or n.get("enabled")=="false": continue
        if n.get("text","").lower().split()!=key.lower().split(): continue
        x,y,r,b=bounds(n)
        if r>x and b>y:return n
nodes=[]
for attempt in range(33 if needle=="Install Streets" and operation=="see" else 8):
    path="/sdcard/streets-ui-"+str(time.monotonic_ns())+".xml"
    try:
        adb("shell","uiautomator","dump",path)
        nodes=list(ET.fromstring(adb("exec-out","cat",path)).iter("node"))
    except (ET.ParseError,subprocess.CalledProcessError):
        time.sleep(.4)
        continue
    # Dismiss only a Pixel Launcher cold-boot ANR. The game must never show one.
    if any("Pixel Launcher" in n.get("text","") and "responding" in n.get("text","") for n in nodes):
        close=next(n for n in nodes if n.get("text")=="Close app" and n.get("package")=="android")
        tap(close)
        time.sleep(1)
        continue
    n=matches(nodes,needle)
    if n is not None:
        if operation=="see": print("Found",needle,n.get("bounds"))
        else: tap(n)
        sys.exit(0)
    if operation=="resume" and matches(nodes,"Pause") is not None:
        print("Already playing")
        sys.exit(0)
    if any("Try Download in browser" in n.get("text","") for n in nodes):print("Download failed");sys.exit(1)
    scroll=next((n for n in nodes if n.get("package")==app and n.get("scrollable")=="true"),None)
    if scroll is not None:
        x,y,r,b=bounds(scroll)
        mid=str((x+r)//2)
        adb("shell","input","swipe",mid,str((y+4*b)//5),mid,str((4*y+b)//5),"350")
    time.sleep(.45)
print("Missing",needle,[(n.get("text"),n.get("bounds")) for n in nodes if n.get("text")][:40])
sys.exit(1)
PY
}
tap_ui(){ ui tap "$1"; sleep .35; }
capture(){
    echo "Capture $1 at $(date -u +%T)"
    adb exec-out screencap -p > "$1.png"
    test -s "$1.png"
}
healthy(){
    adb shell pidof "$app"
    adb logcat -b crash -d > "$RUNNER_TEMP/streets-crash"
    adb logcat -d -s ActivityManager:E Atlas:V Streets:V > "$RUNNER_TEMP/streets-status"
    if grep -F "$app" "$RUNNER_TEMP/streets-crash" ||
        grep -F "ANR in $app" "$RUNNER_TEMP/streets-status"; then
        return 1
    fi
    grep -E 'Atlas|Streets' "$RUNNER_TEMP/streets-status" | tail -25 || true
}
launch(){
    adb shell am start -W -n "$component"
    wait_log "READY S12 population 23372215 menu true"
    adb shell pidof "$app"
}

# Limit system-dialog interactions to the expected package on the new emulator.
system_button(){
    python3 - "$1" "$2" <<'PY'
import time,sys,re,subprocess,xml.etree.ElementTree as ET
target,text=sys.argv[1:]
def shell(*args):return subprocess.check_output(['adb',*args],timeout=35)
for _ in range(7):
    try:
        shell('shell','uiautomator','dump','/sdcard/system.xml')
        nodes=list(ET.fromstring(shell("exec-out","cat","/sdcard/system.xml")).iter('node'))
    except Exception:
        time.sleep(.45)
        continue
    if not any(target in n.get("text","") for n in nodes):
        time.sleep(.5)
        continue
    for n in nodes:
        if n.get('package') not in ('com.android.packageinstaller','com.google.android.packageinstaller','com.android.permissioncontroller','com.android.settings','com.google.android.permissioncontroller'):continue
        if n.get('enabled')!='true' or n.get('text','').lower().strip()!=text.lower():continue
        x,y,r,b=map(int,re.findall(r"-?\d+",n.get('bounds')))
        print('Android',target,text,flush=True)
        shell('shell','input','tap',str((x+r)//2),str((y+b)//2))
        sys.exit(0)
print("System screen",[(n.get('package'),n.get('text')) for n in nodes if n.get('text')])
sys.exit(1)
PY
    sleep .8
}
launch
tap_ui Settings
tap_ui Updates
tap_ui "Check now"
sleep 4
adb logcat -d -s Atlas:I | tail -12
adb shell input keyevent KEYCODE_HOME
adb shell am force-stop "$app"
adb install -r "$apk"
adb logcat -c
launch
adb shell dumpsys package "$app" | grep 'versionCode=7101 '
tap_ui Settings
tap_ui Updates
ui see "Download Streets"
capture editions
tap_ui "Check Atlas"
ui see "Download Streets"
capture checked
adb logcat -d -s Atlas:I | tail -10
tap_ui "Download Streets"
ui see "Install Streets"
capture ready
tap_ui "Install Streets"
ui see "Allow installs from Atlas?"
tap_ui Confirm
system_button 'Zombie City Atlas' 'Allow from this source'
adb shell input keyevent KEYCODE_BACK
ui see "Install Streets"
tap_ui "Install Streets"
sleep 1.1
capture confirm
system_button "Zombie City Streets" Cancel
ui see "Install Streets"
capture cancelled
tap_ui "Install Streets"
system_button "Zombie City Streets" Install
ui see "Open Streets"
capture installed
adb shell pm path "$app"
adb shell dumpsys package com.instantaxtion.zombiesandbox.streets | grep 'versionCode=8100 '
tap_ui "Open Streets"
wait_log 'READY new'
adb shell dumpsys window | grep mCurrentFocus | grep 'zombiesandbox.streets'
healthy
echo "PASS Atlas 7.1 -> 7.1.1, separate signed Streets install, cancel, retry and launch"
