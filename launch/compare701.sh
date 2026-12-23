#!/usr/bin/env bash
# Run inside extracted 7.0.1 with directories for 6.4 and 7.0 as arguments.
set -eu
kit=$(cd "$(dirname "$0")" && pwd)
for base in "$1" "$2" .; do
    (cd "$base"
     mkdir -p build/test
     sed -n '/^javac/p' test.sh | bash
     javac -cp build/test -d build/test "$kit/Observe.java")
done
javac -cp build/test -d build/test "$kit/Compare701.java"
for trial in 0 1 2; do
    echo "Trial $trial"
    for map in S12 WORLD; do
        echo "$map"
        java -XX:ActiveProcessorCount=2 -Xmx384m -Doffset="$trial" -Dmap="$map" -cp build/test Compare701 "$1" "$2" .
    done
done
