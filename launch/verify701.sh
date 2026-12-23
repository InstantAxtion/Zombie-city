#!/usr/bin/env bash
set -eu
kit=$(cd "$(dirname "$0")" && pwd)
pkg=com.instantaxtion.zombiesandbox
mkdir -p build/test
sed -n '/^javac/p' test.sh | bash
javac -cp build/test -d build/test "$kit"/{Check,OriginalRoutes,Endurance,FirstDay,Manual701}.java
java -Xmx128m -cp build/test "$pkg.Check" > routes701.txt
java -Xmx128m -cp build/test "$pkg.Manual701" > manual701.txt
tail -1 manual701.txt
java -Xmx128m -cp build/test "$pkg.FirstDay" > openings701.txt
cmp openings701.txt "$kit/openings70.txt"
for map in S12 WORLD; do
 java -Xmx128m -cp build/test "$pkg.Endurance" "$map" > "repeat-$map.txt"
 cmp "repeat-$map.txt" "$kit/long-$map.txt"
 tail -1 "repeat-$map.txt"
done
