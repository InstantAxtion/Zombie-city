#!/usr/bin/env bash
# End-to-end test on a disposable GitHub Android runner. Run from the APK directory.
set -euo pipefail
apk=${1:?Path to signed APK required}
: "${RUNNER_TEMP:?Requires a disposable Android runner}"
: "${ANDROID_HOME:?Requires the Android SDK}"
test -s "$apk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
app=com.instantaxtion.zombiesandbox.streets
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
        adb logcat -d -s Streets:V AndroidRuntime:E | tail -75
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
adb install ../ZombieCity-7.1.0.apk
adb install ZombieCity-8.0.0.apk
adb shell pm path "$app"
adb logcat -c

wait_log(){
    for attempt in {1..60}; do
        adb logcat -d -s Streets:V AndroidRuntime:E > "$RUNNER_TEMP/streets.log"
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
for attempt in range(6):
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
    adb logcat -d -s ActivityManager:E Streets:V > "$RUNNER_TEMP/streets-status"
    if grep -F "$app" "$RUNNER_TEMP/streets-crash" ||
        grep -F "ANR in $app" "$RUNNER_TEMP/streets-status"; then
        return 1
    fi
    grep 'Streets' "$RUNNER_TEMP/streets-status" | tail -25 || true
}
launch(){
    adb shell am start -W -n "$component"
    wait_log "READY $1"
    adb shell pidof "$app"
}
sample(){
    local name=$1
    echo "Testing $name"
    adb shell dumpsys gfxinfo "$app" reset >/dev/null
    adb shell dumpsys SurfaceFlinger --timestats -enable -clear >/dev/null
    local start=$(date +%s%N)
    sleep 12
    local end=$(date +%s%N)
    adb shell dumpsys SurfaceFlinger --timestats -dump > "$RUNNER_TEMP/timing"
    adb shell dumpsys SurfaceFlinger --timestats -disable >/dev/null
    adb shell dumpsys gfxinfo "$app" > "$RUNNER_TEMP/frames"
    adb shell dumpsys meminfo "$app" > "$RUNNER_TEMP/memory"
    {
        echo "Pixel 5 AVD, Android 15, two cores, software graphics, $name"
        awk -v start="$start" -v end="$end" 'BEGIN{print "Duration",(end-start)/1e9}'
        grep -F -A12 "$app" "$RUNNER_TEMP/timing" || echo 'No per-surface timing available'
        if [[ $name == baseline ]];then
            grep -E 'Total frames rendered|Janky frames|percentile:' "$RUNNER_TEMP/frames" || true
        else
            adb logcat -d -s Streets:I | grep 'PLAYBACK' | tail -4
        fi
        grep -E 'TOTAL PSS|Java Heap:|Graphics:' "$RUNNER_TEMP/memory" || true
    } | tee "$name.txt"
}
launch new
tap_ui "Place 14 walkers"
tap_ui Play
sleep 8
sample baseline
healthy
adb logcat -c
adb shell input keyevent KEYCODE_HOME
wait_log Saved
adb shell am force-stop "$app"
adb install -r "$apk"
adb shell pm path com.instantaxtion.zombiesandbox.atlas
adb shell dumpsys package "$app" | grep 'versionCode=8100 '
adb logcat -c
launch new
ui see Settings
capture menu
tap_ui Settings
ui see Done
capture settings
tap_ui Performance
ui see Detail
capture performance
tap_ui Light
ui see Balanced
tap_ui Balanced
tap_ui Done
ui tap 'Place 14 walkers'
sleep 1.4
capture diner
# Record the opening separately. Start the performance window after recording.
adb shell screenrecord --time-limit 11 --size 720x1560 --bit-rate 5000000 /sdcard/opening.mp4 > "$RUNNER_TEMP/cliplog" 2>&1 &
clip=$!
ui tap Play
sleep 1
capture live
if wait "$clip"; then
    adb pull /sdcard/opening.mp4 opening.mp4 || echo "No clip available"
else
    tail -8 "$RUNNER_TEMP/cliplog"
fi
sample perf
grep -Eq 'PLAYBACK .*posts=[1-9].*placed=14' perf.txt
capture rescue
tap_ui Pause
tap_ui 'Pin person'
ui see Unpin
tap_ui 'Maya Ortiz'
ui see Done
capture story
tap_ui Done
tap_ui 'Close card'
tap_ui 'Add zombies'
tap_ui '250'
capture brush
tap_ui 'Place here'
ui resume Play
sleep 1
capture crowd
adb logcat -c
sample crowd-perf
grep -Eq 'PLAYBACK .*placed=264' crowd-perf.txt
tap_ui Pause
tap_ui 'Street menu'
tap_ui 'Run report'
ui see Done
capture report
tap_ui Done
healthy
# Clear earlier markers so an unrelated autosave cannot satisfy this check.
adb logcat -c
adb shell input keyevent KEYCODE_HOME
wait_log Saved
grep -Eq 'Saved [1-9][0-9]+' "$RUNNER_TEMP/streets.log"
healthy
adb shell am force-stop "$app"
adb logcat -c
launch restored
# A fresh world would have time zero, even if the title screen worked.
awk '/READY restored/ && ($NF+0)>0 {ok=1} END {exit !ok}' "$RUNNER_TEMP/streets.log"
tap_ui Continue
ui resume Play
sleep 1
ui see Pause
capture restored
tap_ui Pause
tap_ui "Street menu"
tap_ui "Find someone"
ui see "Pinned"
capture pinned
tap_ui Done
for block in 'Firehouse Plaza:fire' 'Guard Post:guard' 'Pelican Pier:pier' 'Banyan Grove:grove' 'Freight Yard:freight' 'Coral Court:coral';do
    tap_ui "Street menu"
    tap_ui "Jump to a block"
    tap_ui "${block%:*}"
    sleep .8
    capture "${block#*:}"
done
tap_ui "Street menu"
tap_ui "Jump to a block"
tap_ui "Ocean Drive"
sleep .8
capture ocean
tap_ui "Street menu"
tap_ui "Jump to a block"
tap_ui "Market Square"
sleep .8
capture market
tap_ui "Street menu"
tap_ui "Jump to a block"
tap_ui "Whole neighborhood"
sleep .8
capture overview
tap_ui "Street menu"
tap_ui "Save and exit"
ui see Continue
capture continue
tap_ui "Palm Diner   ›"
ui see "Market Square"
capture setup
tap_ui "Fast"
tap_ui "36"
tap_ui "Market Square"
ui see "Place 36 walkers"
tap_ui "Start quiet"
tap_ui Continue
ui see Play
tap_ui Play
sleep 1
capture quiet
adb logcat -d -s Streets:I | grep 'New district=1 placed=0'
healthy

cat > "$RUNNER_TEMP/CheckStreets.java" <<'JAVA'
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;
class CheckStreets {
    public static void main(String[] files)throws Exception{
        for(String file:files){
            BufferedImage image=ImageIO.read(new File(file));
            int w=image.getWidth(),h=image.getHeight(),bright=0;
            HashSet<Integer> tones=new HashSet<>();
            for(int y=h/5;y<h*4/5;y+=4)for(int x=0;x<w;x+=4){
                int rgb=image.getRGB(x,y);
                tones.add(rgb&0xf0f0f0);
                if(((rgb>>16)&255)+((rgb>>8)&255)+(rgb&255)>390)bright++;
            }
            System.out.printf("%s %dx%d tones %d bright %d%n",file,w,h,tones.size(),bright);
            if(w<320||h<=w||tones.size()<12||bright<25)
                throw new AssertionError("Blank or unreadable frame "+file);
        }
    }
}
JAVA
java "$RUNNER_TEMP/CheckStreets.java" menu.png settings.png diner.png live.png \
    rescue.png story.png crowd.png report.png restored.png brush.png ocean.png market.png overview.png setup.png continue.png quiet.png performance.png pinned.png fire.png guard.png pier.png grove.png freight.png coral.png
if cmp -s live.png rescue.png; then echo "Identical playback frames"; exit 1; fi
echo 'Passed Android 15 launch, manual placement, gameplay, reports and cold restore.'
