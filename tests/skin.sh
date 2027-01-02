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
mkdir "$T/hwg" "$T/c"
javac -nowarn -encoding UTF-8 -d "$T/hwg" $(find tests/java/screen -name '*.java')
javac -nowarn -XDignore.symbol.file -encoding UTF-8 -cp "$T/hwg:out/MmiReskin.jar:$J" -d "$T/c" tests/java/SkinCheck.java tests/java/InnerCheck.java tests/java/EveryCheck.java tests/java/LogosCheck.java tests/java/BarCheck.java 2> "$T/said" || { cat "$T/said"; exit 1; }
# Five parts, each in its own Java with its own copy of the pictures, all at once; what they say comes in this order:
#   look: lists, windows, corner buttons. inner: sound, phone and media, Audi's own screens from their factories, filled with invented names.
#   bar: the bar with the clock, and the car's height in drive select. every: each screen there is, nothing alive (map, video, the 3D car) may be covered.
#   logos: which station gets which.
part() {
    n=$1; shift; cp -R out/skin "$T/skin-$n"
    ( java -Xlog:disable -Xverify:none "$@" > "$T/$n" 2>&1 && echo 0 > "$T/r-$n" || echo 1 > "$T/r-$n" ) &
}
P="$T/hwg:out/MmiReskin.jar:$J:$T/c"
part look -cp "$P" SkinCheck "$H/lsd/images" "$H/fonts" "$T/skin-look" "$O" ${R:+"$R"}
part inner ${SCENES:+-Dscenes="$SCENES"} -cp "$P" InnerCheck "$H/lsd/images" "$H/fonts" "$T/skin-inner" "$O"
part bar -cp "$P" BarCheck "$H/lsd/images" "$H/fonts" "$T/skin-bar" "$O"
part every -Xmx1500m -cp "$P" EveryCheck "$H/lsd/images" "$H/fonts" "$T/skin-every" "$O"
part logos -cp "out/MmiReskin.jar:$J:$T/c" LogosCheck "$T/skin-logos" "$T"
wait; E=0
for n in look inner bar every logos; do grep -v "^MmiReskin\|^Test" "$T/$n" || true; [ "$(cat "$T/r-$n")" = 0 ] || { echo "FAIL  the part $n"; E=1; }; done
exit $E
