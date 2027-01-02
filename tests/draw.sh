#!/bin/sh
# Runs the same program on a computer against the unit's own 3D file:
#   tests/draw.sh <content.kzb> <folder for pictures>
set -eu
cd "$(dirname "$0")/.."
K=$(cd "$(dirname "$1")" && pwd); O=$(mkdir -p "$2" && cd "$2" && pwd)
docker run --rm -v "$PWD":/w:ro -v "$K":/k:ro -v "$O":/out -w /w mmi-reskin-mesa:1 sh -euc '
S="src/main.c src/kzb.c src/scene.c src/anim.c src/menu.c src/live.c src/drive.c src/turn.c tests/window_mesa.c"; F="-std=gnu99 -g -Wall -Wextra"
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1; : > /tmp/mmi-reskin.go
gcc $F -O2 -o /tmp/plain $S -lEGL -lGLESv2 -lm -lpthread
gcc $F -O1 -fsanitize=address,undefined -fno-omit-frame-pointer -o /tmp/asan $S -lEGL -lGLESv2 -lm -lpthread
echo "== plain"; FRAMES=${FRAMES:-12} /tmp/plain 800 480 0 /k/content.kzb ${SECS:-1.5 6}
echo "== memory and leaks (own code)"; ASAN_OPTIONS=detect_leaks=1 LSAN_OPTIONS=suppressions=/w/tests/mesa.supp /tmp/asan 800 480 0 /k/content.kzb 1 3 || echo "RC $?"
echo "== smooth"; FRAMES=1000 /tmp/plain 800 480 1 /k/content.kzb .5 .5 | grep -E "smooth|ERROR|DONE"
echo "== too little memory"; LOWMEM=1 /tmp/plain 800 480 0 /k/content.kzb || echo "RC $?"
echo "== wrong file"; /tmp/plain 800 480 0 /bin/ls || echo "RC $?"; head -c 9000000 /k/content.kzb > /tmp/cut; /tmp/plain 800 480 0 /tmp/cut || echo "RC $?"
rm -f /tmp/mmi-reskin.go; echo "== nobody shows it"; /tmp/plain 800 480 0 /k/content.kzb | tail -3 || :'
