#!/usr/bin/env bash
# After compare701.sh, repeat Florida on the two 7.0 builds without the third loader.
set -eu
kit=$(cd "$(dirname "$0")" && pwd)
javac -cp build/test -d build/test "$kit/Compare70.java"
for trial in 0 1 2 3; do
    echo "Trial $trial"
    java -XX:ActiveProcessorCount=2 -Xmx256m -Doffset="$trial" -Dmap=S12 -Dbase="$1" -cp build/test Compare70 |
        sed -e 's/^7\.0 /7.0.1 /' -e 's/^6\.4 /7.0.0 /'
done
