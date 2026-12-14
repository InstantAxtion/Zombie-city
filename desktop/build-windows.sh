#!/bin/bash
# ((1.0) Desktop) Builds the Windows version: release/ZombieCitySandbox-windows.zip, a folder with
# ZombieCitySandbox.exe, the game (app\) and the Java it runs on (runtime\), so nothing needs installing.
# Needs what build-desktop.sh needs, plus the MinGW cross-compiler (gcc-mingw-w64-x86-64) and curl.
set -e
cd "$(dirname "$0")/.."
./desktop/build-desktop.sh
W=build/windows
DL=build/win-dl
mkdir -p "$DL"
if [ ! -d "$DL"/jdk-*-jre ]; then
    curl -sL -o "$DL/jre.zip" https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jre/hotspot/normal/eclipse
    (cd "$DL" && unzip -q -o jre.zip)
fi
rm -rf "$W" && mkdir -p "$W/ZombieCitySandbox/app"
x86_64-w64-mingw32-windres desktop/windows/launcher.rc -O coff -o "$W/launcher.res"
x86_64-w64-mingw32-gcc -O2 -municode -mwindows -s -o "$W/ZombieCitySandbox/ZombieCitySandbox.exe" \
    desktop/windows/launcher.c "$W/launcher.res"
cp -r "$DL"/jdk-*-jre "$W/ZombieCitySandbox/runtime"
cp release/ZombieCitySandbox-desktop.jar "$W/ZombieCitySandbox/app/ZombieCitySandbox.jar"
cp desktop/windows/README.txt "$W/ZombieCitySandbox/README.txt"
rm -f release/ZombieCitySandbox-windows.zip
(cd "$W" && zip -q -r -9 ../../release/ZombieCitySandbox-windows.zip ZombieCitySandbox)
echo "==> Built release/ZombieCitySandbox-windows.zip ($(du -h release/ZombieCitySandbox-windows.zip | cut -f1))"
# The single-file installer (needs NSIS: makensis).
if command -v makensis >/dev/null; then
    rm -f release/ZombieCitySandbox-Setup.exe
    (cd desktop/windows && makensis -V2 installer.nsi)
    echo "==> Built release/ZombieCitySandbox-Setup.exe ($(du -h release/ZombieCitySandbox-Setup.exe | cut -f1))"
fi
