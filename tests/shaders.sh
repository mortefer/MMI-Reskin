#!/bin/sh
# Compiles every shader with the unit's own compiler, on this computer:
#   tests/shaders.sh <folder with the unit's libcgdrv.so>
# The library is /root/lib-target/libcgdrv.so of the unit's software. It is not ours: never in here.
set -eu
L=$(cd "$1" && pwd)
cd "$(dirname "$0")"
T=$(mktemp -d "${TMPDIR:-/tmp}/shaders.XXXXXX")
trap 'rm -rf "${T:?}"' EXIT
python3 shaders.py ../src/scene.c "$T"
printf 'precision mediump float;varying vec2 T;void main(){gl_FragColor=vec4(Q.x);}' > "$T/wrong.txt"
docker build -q --platform linux/arm/v5 -t mmi-reskin-cgrun:1 - > /dev/null <<'D'
FROM arm32v5/debian:bookworm-slim
RUN apt-get update -qq && apt-get install -y -qq gcc libc6-dev >/dev/null
D
docker run --rm --platform linux/arm/v5 --network none -v "$PWD":/w:ro -v "$L":/l:ro -v "$T":/s:ro mmi-reskin-cgrun:1 sh -euc '
gcc -O1 -marm -march=armv7-a -mfloat-abi=softfp -mfpu=vfpv3-d16 -rdynamic -o /tmp/cgrun /w/cgrun.c -ldl -lm
if /tmp/cgrun /l/libcgdrv.so /s/wrong.txt > /dev/null; then echo "FAIL: a wrong shader was taken"; exit 1; fi
/tmp/cgrun /l/libcgdrv.so /s/*.vert /s/*.frag'
