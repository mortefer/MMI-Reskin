#!/bin/sh
# The look of the inner screens: Audi's own list, window, corner button and scroll bar classes draw it here, on a
# small stand-in for the unit's drawing library (tests/java/screen). First with Audi's pictures, compared with real
# screens, so that the stand-in is known to draw as the unit does; then with ours. The pictures go to <out>.
#   tests/skin.sh <lsd.jar of the train> <the unit's /eso/hmi: lsd/images and fonts> <out> [folder with real screens]
#   SCENES=<folder from tests/station.sh>: the pictures show our 3D scenes behind them
set -eu
J=$(cd "$(dirname "$1")" && pwd)/$(basename "$1"); H=$(cd "$2" && pwd); mkdir -p "$3"; O=$(cd "$3" && pwd); R=${4:+$(cd "$4" && pwd)}
cd "$(dirname "$0")/.."
T=$(mktemp -d "${TMPDIR:-/tmp}/skin.XXXXXX"); trap 'rm -rf "${T:?}"' EXIT
mkdir "$T/hwg" "$T/c"; cp -R out/skin "$T/skin"
javac -nowarn -encoding UTF-8 -d "$T/hwg" $(find tests/java/screen -name '*.java')
javac -nowarn -XDignore.symbol.file -encoding UTF-8 -cp "$T/hwg:out/MmiReskin.jar:$J" -d "$T/c" tests/java/SkinCheck.java tests/java/InnerCheck.java tests/java/EveryCheck.java tests/java/LogosCheck.java 2> "$T/said" || { cat "$T/said"; exit 1; }
java -Xlog:disable -Xverify:none -cp "$T/hwg:out/MmiReskin.jar:$J:$T/c" SkinCheck "$H/lsd/images" "$H/fonts" "$T/skin" "$O" ${R:+"$R"} 2>&1
# Sound, phone and media: Audi's own screens, taken from their factories, filled with invented names.
java ${SCENES:+-Dscenes="$SCENES"} -Xlog:disable -Xverify:none -cp "$T/hwg:out/MmiReskin.jar:$J:$T/c" InnerCheck "$H/lsd/images" "$H/fonts" "$T/skin" "$O" 2>&1 | tee "$T/inner"
grep -q "ALL OK" "$T/inner" || exit 1
# Every screen there is: nothing alive (map, video, the 3D car) may be covered.
java -Xmx1500m -Xlog:disable -Xverify:none -cp "$T/hwg:out/MmiReskin.jar:$J:$T/c" EveryCheck "$H/lsd/images" "$H/fonts" "$T/skin" "$O" > "$T/every" 2>&1 || { tail -40 "$T/every"; exit 1; }
grep -v "^MmiReskin\|^Test" "$T/every"
cp -R out/skin "$T/logos"; java -Xlog:disable -cp "out/MmiReskin.jar:$J:$T/c" LogosCheck "$T/logos" "$T" 2>&1
