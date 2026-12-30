#!/bin/sh
# All nine cars of the unit's own 3D file:  tests/cars.sh <content.kzb>
set -eu
cd "$(dirname "$0")/.."
K=$(cd "$(dirname "$1")" && pwd)
docker run --rm -v "$PWD":/w:ro -v "$K":/k:ro -w /w mmi-reskin-mesa:1 sh -euc '
gcc -std=gnu99 -g -Wall -Wextra -O1 -fsanitize=address,undefined -fno-omit-frame-pointer -Isrc -o /tmp/cars tests/cars.c src/kzb.c src/anim.c tests/window_mesa.c -lEGL -lGLESv2 -lm -lpthread
ASAN_OPTIONS=detect_leaks=0 /tmp/cars /k/content.kzb'
