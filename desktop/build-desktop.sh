#!/bin/bash
# ((1.0) Desktop) Builds the desktop version: release/ZombieCitySandbox-desktop.jar (needs Java 11 or newer to run).
# Needs a JDK (javac, jar) and ffmpeg (to turn the recorded loops into raw sound the desktop can play).
set -e
cd "$(dirname "$0")/.."
OUT=build/desktop
rm -rf "$OUT" && mkdir -p "$OUT/raw"
javac -nowarn -encoding UTF-8 --release 11 -d "$OUT" \
    $(find desktop/stubs desktop/src -name '*.java') \
    $(find src -name '*.java' ! -name MainActivity.java ! -name Sound.java ! -name Recorded.java)
for f in res/raw/*.ogg; do
    ffmpeg -loglevel error -y -i "$f" -f s16le -acodec pcm_s16le -ac 1 -ar 22050 "$OUT/raw/$(basename "${f%.ogg}").pcm"
done
cp res/mipmap-xxxhdpi/ic_launcher.png "$OUT/icon.png"
printf 'Main-Class: com.instantaxtion.zombiesandbox.DesktopMain\n' > "$OUT/MANIFEST.MF"
mkdir -p release
jar cfm release/ZombieCitySandbox-desktop.jar "$OUT/MANIFEST.MF" -C "$OUT" com -C "$OUT" android -C "$OUT" raw -C "$OUT" icon.png
echo "==> Built release/ZombieCitySandbox-desktop.jar ($(du -h release/ZombieCitySandbox-desktop.jar | cut -f1))"
