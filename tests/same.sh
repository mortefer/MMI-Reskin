#!/bin/sh
# Every scene as 0.5 drew it and as now, and whether leaving out what is off the screen ever shows:
#   tests/same.sh <content.kzb> <folder for pictures>
set -eu
cd "$(dirname "$0")/.."
K=$(cd "$(dirname "$1")" && pwd); O=$(mkdir -p "$2" && cd "$2" && pwd)
docker run --rm -v "$PWD":/w:ro -v "$K":/k:ro -v "$O":/out -w /w mmi-reskin-mesa:1 sh -euc '
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1
gcc -Wall -Wextra -std=gnu99 -O2 -Isrc -o /tmp/same tests/same.c src/kzb.c src/scene.c src/anim.c tests/window_mesa.c -lEGL -lGLESv2 -lm
/tmp/same /k/content.kzb
gcc -Wall -Wextra -std=gnu99 -O2 -Isrc -o /tmp/edges tests/edges.c src/kzb.c src/scene.c src/anim.c tests/window_mesa.c -lEGL -lGLESv2 -lm -lpthread
/tmp/edges /k/content.kzb 1; /tmp/edges /k/content.kzb 0'
