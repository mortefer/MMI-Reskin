#!/bin/sh
# Memory of the program over a run of the real length: tests/memory.sh <content.kzb>
# Our own peak, what is left at the end, and whether the process grows meanwhile.
set -eu
cd "$(dirname "$0")/.."
K=$(cd "$(dirname "$1")" && pwd)
docker run --rm -v "$PWD":/w:ro -v "$K":/k:ro -w /w mmi-reskin-mesa:1 sh -euc '
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1; : > /tmp/mmi-reskin.go
gcc -std=gnu99 -O2 -o /tmp/m src/main.c src/kzb.c src/scene.c src/anim.c src/menu.c src/live.c src/drive.c src/turn.c tests/window_mesa.c tests/heap.c -Wl,--wrap=malloc,--wrap=calloc,--wrap=realloc,--wrap=free -lEGL -lGLESv2 -lm
/tmp/m 800 480 0 /k/content.kzb 4 7 > /tmp/log 2>&1 &
P=$!
for i in 1 2 3 4 5; do sleep 8; echo "after $((i * 8)) s: $(grep VmRSS /proc/$P/status)"; done
wait $P; grep -E "chip|own heap|ERROR|DONE" /tmp/log'
