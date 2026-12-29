#!/bin/sh
# Makes the still pictures that tools/skin_inner.py turns into backgrounds: <folder>/{car,tel,media,radio,sound}.ppm.
# They show Audi's car: never in the repo.
#   tests/stills.sh <content.kzb> <folder> [car and its picture, as in tests/stills.c]
set -eu
K=$(cd "$(dirname "$1")" && pwd)/$(basename "$1"); mkdir -p "$2"; O=$(cd "$2" && pwd)
cd "$(dirname "$0")/.."
docker image inspect mmi-reskin-mesa:1 > /dev/null 2>&1 || docker build -q -t mmi-reskin-mesa:1 tests > /dev/null
docker run --rm -v "$PWD":/w:ro -v "$K":/content.kzb:ro -v "$O":/out -w /w mmi-reskin-mesa:1 sh -euc '
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1
sed "s/^static const struct { float c\[3\], eye/static struct { float c[3], eye/" src/scene.c > /tmp/scene_open.c
gcc -std=gnu99 -O2 -Wall -Werror -Isrc -I/tmp -o /tmp/stills tests/stills.c src/kzb.c src/anim.c tests/window_mesa.c -lEGL -lGLESv2 -lm -lpthread
/tmp/stills /content.kzb /out "$@"' - ${3:+"$3" "$4"}
