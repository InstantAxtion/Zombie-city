#!/usr/bin/env bash
set -eu
kit=$(cd "$(dirname "$0")" && pwd)
# Run from the extracted 7.0.0 project with the 6.4.0 project as the argument.
base=$(cd "$1" && pwd)
mkdir -p build/test "$base/build/test"
(cd "$base" && sed -n '/^javac/p' test.sh | bash)
sed -n '/^javac/p' test.sh | bash
javac -J-XX:TieredStopAtLevel=1 -cp "$base/build/test" -d "$base/build/test" "$kit/Observe.java"
javac -J-XX:TieredStopAtLevel=1 -cp build/test -d build/test "$kit/Observe.java" "$kit/Compare70.java"
for trial in 0 1 2 3; do
    echo "Trial $trial"
for map in S12 WORLD; do
    echo "$map"
    java -XX:ActiveProcessorCount=2 -Xmx256m -Doffset="$trial" -Dmap="$map" -Dbase="$base" -cp build/test Compare70
done
done
