#!/bin/sh
# Does our Java fit another train? Every class, method and field it uses, and every screen of that train opened with our look:
#   tests/train.sh <the train's HMI jar> <folder with the 3D classes' libraries> <asm.jar> [the unit's software]
# The second is the unit's own runtime as loose classes (Audi's, never in here: Tooling/mmi-reskin/firmware/runtime).
# Pictures and fonts are the ones of K3663: only what the Java does is looked at. Run ./build.sh before.
set -eu
[ $# -ge 3 ] || { sed -n 2,6p "$0"; exit 2; }
abs() { echo "$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"; }
Q=$(abs "$1"); RT=$(abs "$2"); ASM=$(abs "$3"); cd "$(dirname "$0")/.."; F=$(cd "${4:-../Tooling/mmi-reskin/firmware}" && pwd)
W=$(mktemp -d "${TMPDIR:-/tmp}/train.XXXXXX"); trap 'rm -rf "${W:?}"' EXIT; mkdir "$W/h" "$W/c"; R=0
java -cp "$ASM" tests/java/Refs.java "$RT" out/MmiReskin.jar "$Q" | tee "$W/refs"; grep -q "missing: 0" "$W/refs" || R=1
javac -nowarn -encoding UTF-8 -d "$W/h" $(find tests/java/screen -name '*.java') 2>&1 | grep -A3 "error" && exit 1
javac -nowarn -XDignore.symbol.file -encoding UTF-8 -cp "$W/h:out/MmiReskin.jar:$Q" -d "$W/c" tests/java/SkinCheck.java tests/java/InnerCheck.java tests/java/LogosCheck.java tests/java/EveryCheck.java tests/java/BarCheck.java 2>&1 | grep -A3 "error" && exit 1
# Each in its own Java with its own copy of the pictures, all at once.
for c in SkinCheck InnerCheck BarCheck EveryCheck; do
    mkdir "$W/$c"; cp -R out/skin "$W/skin$c"
    ( java -Xmx1200m -Xlog:disable -Xverify:none -cp "$W/h:out/MmiReskin.jar:$Q:$W/c" $c "$F/hmi/lsd/images" "$F/hmi/fonts" "$W/skin$c" "$W/$c" > "$W/$c.txt" 2>&1 && echo 0 > "$W/r$c" || echo 1 > "$W/r$c" ) &
done
wait
for c in SkinCheck InnerCheck BarCheck EveryCheck; do
    if [ "$(cat "$W/r$c")" = 0 ]; then echo "ok    $c"; else echo "FAIL  $c"; R=1; fi
    grep "FAIL\|Exception\|screens," "$W/$c.txt" | cut -c1-220 | head -20 || true; done
exit $R
