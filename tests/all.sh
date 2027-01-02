#!/bin/sh
# Everything that can be checked without the car, as much as possible at the same time (12 to 13 minutes); logs of what failed: out/failed/:
#   tests/all.sh [folder with the unit's software]
# The folder (Audi's files, never in here) holds content.kzb, lib/libcgdrv.so and unit/, the unit's libraries.
# What stays for the car: the graphics chip itself, so how fast it draws.
set -u
cd "$(dirname "$0")/.."
F=${1:-../Tooling/mmi-reskin/firmware}
[ -f "$F/content.kzb" ] && [ -f "$F/lib/libcgdrv.so" ] && [ -d "$F/unit" ] || { echo "FAIL: no unit software in $F"; exit 1; }
T=$(mktemp -d "${TMPDIR:-/tmp}/checks.XXXXXX"); trap 'rm -rf "${T:?}"' EXIT
start() { n=$1; shift; ( "$@" > "$T/$n" 2>&1; echo $? > "$T/$n.rc" ) & }
start "every library is found in the unit" python3 tests/libs.py "$F/unit"
start "shaders, the unit's own compiler" tests/shaders.sh "$F/lib"
start "drawing, memory errors, leaks" tests/draw.sh "$F/content.kzb" "$T/pictures"
start "the same picture as before" tests/same.sh "$F/content.kzb" "$T/same"
start "every car in the 3D file" tests/cars.sh "$F/content.kzb"
start "the scenes behind the screens" tests/station.sh "$F/content.kzb" "$T/station"
start "memory over a full run" tests/memory.sh "$F/content.kzb"
start "our Java inside the stock menu" tests/menu.sh "${HMI_JAR:-../Tooling/K3663_MU1425/out/MU1425-lsd.jar}"
start "the inner screens" tests/skin.sh "${HMI_JAR:-../Tooling/K3663_MU1425/out/MU1425-lsd.jar}" "$F/hmi" "$T/screens" "$F/../pictures/stock-screens"
start "movement" tests/move.sh
wait
# These go by the clock, each by itself: beside the thirteen stand-ins of the first the menu draws at half its speed.
start "installs, runs, stops, removes" tests/package.sh
wait
start "the live menu" tests/live.sh "$F/content.kzb" "$T/live"
start "the real car: lights and wheels" tests/live_car.sh "$F/content.kzb"
wait
start "loading in a second thread" tests/threads.sh "$F/content.kzb"       # by itself: it times things and needs the computer
wait
# These two end with 0 also when the program complained: look at what it said.
grep -qE "Sanitizer|runtime error" "$T/drawing, memory errors, leaks" && echo 1 > "$T/drawing, memory errors, leaks.rc"
[ "$(grep -c "shaders: 19 of 19" "$T/drawing, memory errors, leaks")" -ge 2 ] || echo 1 > "$T/drawing, memory errors, leaks.rc"
grep -q "left 0 bytes" "$T/memory over a full run" || echo 1 > "$T/memory over a full run.rc"
BAD=0
for r in "$T"/*.rc; do
    n=$(basename "$r" .rc)
    if [ "$(cat "$r")" = 0 ]; then echo "ok    $n"; else BAD=$((BAD + 1)); echo "FAIL  $n"; mkdir -p out/failed; cp "$T/$n" "out/failed/$n"; { grep "^FAIL" "$T/$n" | head -20; echo ...; tail -8 "$T/$n"; } | sed 's/^/        /'; fi
done
echo "failures $BAD"; [ $BAD = 0 ]
