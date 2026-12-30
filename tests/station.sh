#!/bin/sh
# The radio's scene behind the station: the cheap picture against the whole one:
#   tests/station.sh <content.kzb> <folder for pictures>
set -eu
cd "$(dirname "$0")/.."
K=$(cd "$(dirname "$1")" && pwd); O=$(mkdir -p "$2" && cd "$2" && pwd)
docker run --rm -v "$PWD":/w:ro -v "$K":/k:ro -v "$O":/out -w /w mmi-reskin-mesa:1 sh -euc '
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1
gcc -Wall -Wextra -std=gnu99 -O2 -Isrc -o /tmp/station tests/station.c src/kzb.c src/anim.c tests/window_mesa.c -lEGL -lGLESv2 -lm -lpthread
/tmp/station /k/content.kzb /out'
