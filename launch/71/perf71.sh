#!/usr/bin/env bash
# From 7.1, pass the extracted 7.0.1 project as the first argument.
set -eu
kit=$(cd "$(dirname "$0")" && pwd)
for dir in "$1" .;do
    (cd "$dir"
     mkdir -p build/test
     sed -n '/^javac/p' test.sh|bash
     javac -cp build/test -d build/test "$kit/Observe.java")
done
javac -cp build/test -d build/test "$kit/Compare71.java"
for trial in 0 1;do
    echo "Trial $trial"
    for map in S12 WORLD;do
        echo "$map"
        java -XX:ActiveProcessorCount=2 -Xmx256m -Doffset="$trial" -Dmap="$map" -Dbase="$1" -cp build/test Compare71
    done
done
