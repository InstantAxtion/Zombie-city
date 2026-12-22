#!/usr/bin/env bash
set -eu
kit=$(cd "$(dirname "$0")" && pwd)
mkdir -p build/test
sed -n '/^javac/p' test.sh | bash
sed 's/MapStats/OriginalStats/g' "$1/src/MapStats.java" >build/OriginalStats.java
javac -cp build/test -d build/test build/OriginalStats.java "$kit/RouteCost.java"
java -XX:ActiveProcessorCount=2 -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.RouteCost
