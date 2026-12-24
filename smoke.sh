#!/usr/bin/env bash
set -euo pipefail
apk=$1
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
image="system-images;android-35;default;x86_64"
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
# Bound offline-device waits while preserving all install, gameplay and crash assertions.
function adb() {
    timeout --kill-after=4s 50s "$ANDROID_HOME/platform-tools/adb" "$@"
}
emulator @citytest -feature -Vulkan -no-window -no-audio -no-snapshot -no-boot-anim -gpu software -memory 3072 -cores 2 > "$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
trap 'tail -50 "$RUNNER_TEMP/emulator.log" | grep -vE "adb.pubkey|Sending adb public key" || true; adb emu kill || true' EXIT
for i in {1..90}; do
 kill -0 "$pid"
 if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; then break; fi
 sleep 2
done
adb shell getprop ro.build.version.sdk
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 1
# Do not let background launcher setup interrupt the first upgrade.
sleep 8
app=com.instantaxtion.zombiesandbox.atlas
adb install ZombieCity-3.8.0.apk
adb install ZombieCity-7.0.1.apk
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
button=next(n for n in nodes if n.get("text")=="Close app" and n.get("package")=="android")
x,y,r,b=map(int,re.findall(r"[0-9]+",button.get("bounds")))
subprocess.run(["adb","shell","input","tap",str((x+r)//2),str((y+b)//2)],check=True)
PYCODE
    sleep 2
done
adb shell dumpsys window | grep -F mCurrentFocus | grep -F "$app"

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
# Canvas exposes virtual buttons. Resolve each target via the current accessibility tree.
tap_ui(){
 python3 - "$1" <<'PY'
import sys,subprocess,re,time,xml.etree.ElementTree as ET
needle=sys.argv[1]
def adb(*args):
 return subprocess.check_output(['adb',*args],timeout=38).decode('utf8','replace')
for attempt in range(9):
 adb('shell','uiautomator','dump','/sdcard/atlas-ui.xml')
 data=adb('exec-out','cat','/sdcard/atlas-ui.xml')
 nodes=list(ET.fromstring(data).iter('node'))
 def bounds(n):return list(map(int,re.findall(r'\d+',n.get('bounds',''))))
 # Only dismiss the known Pixel Launcher overlay, never an Atlas crash.
 if any("Pixel Launcher" in n.get("text","") and "responding" in n.get("text","") for n in nodes):
  close=next(n for n in nodes if n.get("text")=="Close app" and n.get("package")=="android")
  x,y,r,b=bounds(close)
  adb("shell","input","tap",str((x+r)//2),str((y+b)//2))
  time.sleep(2)
  continue
 for n in nodes:
  if n.get('text','').lower().split()!=needle.lower().split():continue
  x,y,r,b=bounds(n)
  if b<=y or r<=x:continue
  print('Tap',needle,n.get('bounds'))
  adb('shell','input','tap',str((x+r)//2),str((y+b)//2))
  sys.exit(0)
 scroller=next((n for n in nodes if n.get('scrollable')=='true'),None)
 if scroller is not None:
  x,y,r,b=bounds(scroller);mid=str((x+r)//2)
  adb('shell','input','swipe',mid,str((y+4*b)//5),mid,str((4*y+b)//5),'400')
 time.sleep(1)
print('Missing target',needle,[(n.get('text'),n.get('bounds')) for n in nodes][:60])
sys.exit(1)
PY
 sleep .4
}
# Compare identical manual Florida settings on one AVD. The two runs use fresh seeds.
measure(){
    echo "FRAME WINDOW $1 45s"
    adb shell dumpsys gfxinfo "$app" reset >/dev/null
    sleep 45
    adb shell dumpsys gfxinfo "$app" > "$RUNNER_TEMP/frames-$1.txt"
    grep -E "Total frames rendered|Janky frames|percentile:" "$RUNNER_TEMP/frames-$1.txt" | head -12
    grep -E 'Total frames rendered: [1-9]' "$RUNNER_TEMP/frames-$1.txt" >/dev/null
    adb shell dumpsys gfxinfo "$app" framestats > "$RUNNER_TEMP/pipeline-$1.txt"
    python3 - "$RUNNER_TEMP/pipeline-$1.txt" <<'STAGES'
import sys,statistics as st
samples={"record":[], "render":[], "finish":[]}
for line in open(sys.argv[1]):
 parts=line.strip().split(",")
 if parts[0]=="Flags": fields=parts
 if parts[0]!="0" or "fields" not in locals(): continue
 row=dict(zip(fields,parts))
 for k,a,b in [("record","DrawStart","SyncQueued"),("render","IssueDrawCommandsStart","SwapBuffers"),("finish","SwapBuffers","FrameCompleted")]:
  if a in row and b in row and row[a].isdigit() and row[b].isdigit():
   d=(int(row[b])-int(row[a]))/1e6
   if 0<=d<5000: samples[k].append(d)
for k,v in samples.items():
 if v:print("FRAME STAGE",k,len(v),"median ms",round(st.median(v),2),"p95 ms",round(sorted(v)[int(.95*len(v))],2))
STAGES
    adb shell dumpsys meminfo "$app" | grep -E "TOTAL PSS|Java Heap:|Graphics:" || true
}
# Save a full outbreak on the preceding release and upgrade it in place.
tap_ui 'Start Florida'
tap_ui Play
tap_ui '100,000'
tap_ui 'Place 100,000 and play'
wait_log 'Placed 100000'
tap_ui '10 min/s'
tap_ui '10 d/min'
measure 701
adb shell input keyevent KEYCODE_HOME
wait_log 'Saved tick'
adb shell am force-stop "$app"
adb install -r "$apk"
adb logcat -c
adb logcat -T 1 -s Atlas:I AndroidRuntime:E &
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
wait_log "READY S12 population 23372215 menu true"
sleep 3
adb exec-out screencap -p > menu.png
tap_ui "Opening book"
tap_ui "Surprise me"
tap_ui "Review and place"
tap_ui Done
tap_ui "Opening book"
tap_ui "Miami   ·   Slow burn"
tap_ui Done
tap_ui Settings
adb exec-out screencap -p > settings.png
tap_ui Updates
tap_ui "Check daily when opened"
tap_ui "Download on unmetered networks"
tap_ui Done
adb shell input keyevent KEYCODE_HOME
sleep 2
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
sleep 5
adb logcat -d -s Atlas:I > "$RUNNER_TEMP/updates.log"
grep -E "Update check completed|Update unavailable" "$RUNNER_TEMP/updates.log" || true
tap_ui 'Saved games'
wait_log 'restored true tick'
grep -E 'restored true tick [1-9]' "$RUNNER_TEMP/atlas.log"
adb shell input keyevent KEYCODE_HOME
sleep 4
adb shell am force-stop "$app"
adb logcat -c
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
wait_log "READY S12 population 23372215 menu true"
sleep 3
tap_ui Settings
tap_ui Performance
tap_ui "Measure next playback"
tap_ui Settings
tap_ui Performance
tap_ui Benchmark
wait_log 'BENCH Florida'
adb shell input keyevent 4
sleep 2
tap_ui "Start Florida"
wait_log "Florida board opened"
tap_ui Play
tap_ui "2,500"
adb exec-out screencap -p > setup.png
tap_ui "Outbreak recipes"
tap_ui Done
tap_ui Explore
tap_ui "Parallel worlds"
tap_ui "No medical care"
tap_ui "1 simulated hour"
wait_log "Two branches compared"
tap_ui Done
tap_ui Explore
tap_ui "Last lights"
tap_ui "Play outbreak history"
tap_ui "Return to live map"
tap_ui Explore
tap_ui "Response"
tap_ui "Civil defense"
tap_ui Done
tap_ui Explore
tap_ui "Response"
tap_ui "Siege desk"
tap_ui Done
tap_ui Explore
tap_ui "City watch"
tap_ui "Follow Miami"
tap_ui Done
tap_ui Explore
tap_ui Lifelines
tap_ui "View network"
tap_ui Explore
tap_ui Lifelines
tap_ui "Return to mixed map"
tap_ui Explore
tap_ui "City dispatches"
tap_ui Done
tap_ui Tune
tap_ui Done
tap_ui Status
tap_ui Done
tap_ui Incoming
tap_ui Done
tap_ui Play
tap_ui "10,000"
tap_ui "Place 10,000 and play"
wait_log "Placed 10000"
wait_log "Clock started"
sleep 4
adb exec-out screencap -p > florida.png
adb logcat -d -s Atlas:I | grep -E "Audio stream active|Sound output unavailable|Audio focus" || true
tap_ui Reports
adb exec-out screencap -p > live.png
wait_log 'Live reports advancing'
tap_ui "Local dispatch"
tap_ui Done
tap_ui Reports
tap_ui "City dispatches"
tap_ui Done
tap_ui Reports
tap_ui "City journeys"
tap_ui "Play journey"
adb exec-out screencap -p > dispatch.png
tap_ui Done
tap_ui Reports
tap_ui "Run report"
adb exec-out screencap -p > outcome.png
tap_ui "Defense and evacuations"
adb exec-out screencap -p > evacuation.png
tap_ui "Run report"
tap_ui "Run archive"
tap_ui Done
tap_ui Reports
tap_ui History
tap_ui "Field reports"
tap_ui Done
tap_ui Reports
tap_ui History
tap_ui "Regional timeline"
tap_ui Done
tap_ui Reports
tap_ui History
tap_ui "Outbreak chronicle"
tap_ui Done
tap_ui Menu
tap_ui Settings
tap_ui Performance
tap_ui "Copy report"
adb shell input keyevent KEYCODE_HOME
wait_log 'Saved tick'
adb shell am force-stop "$app"
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
sleep 5
tap_ui 'Saved games'
wait_log "restored true tick"
grep -E 'restored true tick [1-9]' "$RUNNER_TEMP/atlas.log"

sleep 2
# Fresh World run and cross-border controls. Keep the Florida screenshot.
adb shell input keyevent KEYCODE_HOME
sleep 4
adb shell am force-stop "$app"
adb logcat -c
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
wait_log "READY S12 population 23372215 menu true"
# Stress the same full-state overview that used to draw a ring per empty camp.
tap_ui 'Start Florida'
tap_ui Play
tap_ui '100,000'
tap_ui 'Place 100,000 and play'
wait_log 'Placed 100000'
tap_ui '10 min/s'
tap_ui '10 d/min'
measure 710
adb logcat -d -s Atlas:I | grep 'Overview composition' | tail -10 || true
# Block a release if this APK renders fewer frames than its predecessor
# on the same AVD and manual opening, even when the interaction checks pass.
frames() { awk '/Total frames rendered:/ {print $4;exit}' "$RUNNER_TEMP/frames-$1.txt"; }
oldframes=$(frames 701)
newframes=$(frames 710)
echo "Frame comparison $oldframes to $newframes"
adb exec-out screencap -p > fronts.png
sleep 65
echo "FRAME WINDOW 710 extended"
adb shell dumpsys gfxinfo "$app" | grep -E "Total frames rendered|Janky frames|percentile:" | head -12 || true
adb exec-out screencap -p > late.png
adb shell dumpsys meminfo "$app" | grep -E "TOTAL PSS|Java Heap:|Graphics:" || true
adb shell input keyevent KEYCODE_HOME
sleep 5
adb shell am force-stop "$app"
adb logcat -c
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
wait_log "READY S12 population 23372215 menu true"
tap_ui 'Start World'
wait_log 'READY WORLD population 8218063962 menu false'
tap_ui World
tap_ui 'World benchmark'
wait_log 'BENCH World'
adb shell input keyevent 4
sleep 2
tap_ui "Place Z"
wait_log "Placed 1000"
tap_ui Play
wait_log "Clock started"
sleep 4
adb exec-out screencap -p > reports.png
# Quiesce the clock and restore editor geometry before querying Android.
# A moving ticker can prevent uiautomator from ever returning fresh bounds.
adb shell input keyevent KEYCODE_HOME
wait_log 'Saved tick'
adb shell am force-stop "$app"
adb logcat -c
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
wait_log "READY S12 population 23372215 menu true"
tap_ui 'Saved games'
wait_log "READY WORLD population 8218063962 menu false restored true tick"
tap_ui World
tap_ui 'Scheduled flights'
tap_ui Done
adb logcat -c
adb shell input keyevent KEYCODE_HOME
wait_log 'Saved tick'
adb shell am force-stop "$app"
adb logcat -c
adb shell am start -W -n "$app/com.instantaxtion.zombiesandbox.MainActivity"
wait_log "READY S12 population 23372215 menu true"
tap_ui 'Saved games'
wait_log "READY WORLD population 8218063962 menu false restored true tick"
adb shell monkey -p "$app" -c android.intent.category.LAUNCHER 1
sleep 5
adb shell pidof "$app"
adb logcat -b crash -d > "$RUNNER_TEMP/crashes"
if grep -F "$app" "$RUNNER_TEMP/crashes"; then exit 1; fi
adb logcat -d > "$RUNNER_TEMP/city.log"
if grep -E 'Zombie City: .*failed:' "$RUNNER_TEMP/city.log"; then exit 1; fi
# Detect empty screenshots, missing map layers or a blank menu on the test device.
cat > "$RUNNER_TEMP/ScreenCheck.java" <<'JAVA'
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;
class ScreenCheck {
    public static void main(String[] files)throws Exception{
        for(String file:files){
            BufferedImage image=ImageIO.read(new File(file));
            int w=image.getWidth(),h=image.getHeight(),lit=0,red=0,green=0;
            Set<Integer> tones=new HashSet<>();
            for(int y=h/5;y<h*4/5;y+=3)for(int x=0;x<w;x+=3){
                int rgb=image.getRGB(x,y),r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;
                tones.add(rgb&0xf0f0f0);
                if(r+g+b>390)lit++;
                if(r>105&&r>g+28&&r>b+20)red++;
                if(g>100&&g>r+25&&g>b)green++;
            }
            System.out.printf("VISUAL %s %dx%d tones %d lit %d red %d green %d%n",file,w,h,tones.size(),lit,red,green);
            if(w<320||h<=w||tones.size()<12||lit<25||
                (file.equals("late.png")&&red<25)||(file.equals("florida.png")&&green<25))
                throw new AssertionError(file);
        }
    }
}
JAVA
java "$RUNNER_TEMP/ScreenCheck.java" menu.png settings.png setup.png florida.png dispatch.png reports.png late.png live.png fronts.png outcome.png evacuation.png

test "$newframes" -ge "$oldframes"
