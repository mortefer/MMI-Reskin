#!/bin/sh
# Builds the program for the unit (docker, the QNX 6.5 toolchain image) and the card package.
set -eu
cd "$(dirname "$0")"
mkdir -p out/unit
docker run --rm --platform=linux/amd64 -v "$PWD":/w -w /w qnx65-armv7-toolchain:8.5 bash -euc '
export PATH=/opt/qnx650/host/linux/x86/usr/bin:$PATH QNX_HOST=/opt/qnx650/host/linux/x86 QNX_TARGET=/opt/qnx650/target/qnx6
P=arm-unknown-nto-qnx6.5.0eabi
$P-gcc -std=gnu99 -O2 -Wall -Wextra -Werror -mfloat-abi=softfp -mfpu=vfpv3-d16 -mno-unaligned-access -o out/unit/mmi3d src/main.c src/kzb.c src/scene.c src/anim.c src/menu.c src/live.c src/window_qnx.c -lEGL -lGLESv2 -lm
$P-gcc -shared -fPIC -std=gnu99 -O2 -Wall -Wextra -mfloat-abi=softfp -o out/unit/libflush.so src/flush.c
$P-strip out/unit/mmi3d out/unit/libflush.so
$P-objdump -p out/unit/mmi3d | grep NEEDED'
java/build.sh > /dev/null
PY=${PYTHON:-python3}           # with numpy, Pillow and fontTools
P=../Tooling/mmi-reskin
$PY -W ignore tools/skin.py out/skin "${CAR:-$P/pictures/inner/station-car.png}" "$P/fonts" > /dev/null
# Sound, phone and media, over pictures of our own 3D scenes; those are drawn once, delete the folder to have them drawn again.
F=$P/firmware; SC=$P/pictures/inner/scenes
[ -f "$SC/smart.ppm" ] || tests/stills.sh "$F/content.kzb" "$SC" > /dev/null
$PY -W ignore tools/skin_inner.py out/skin "$SC" "$P/fonts" "$F/hmi/lsd/images" > /dev/null
# The station logos, from the user's own copy of another unit's update: for the user's car only.
$PY tools/logos.py "${STATIONS:-../Trains/P4526/RadioStationDB/data/0/default/stl.1vw}" out/skin/logos.bin > /dev/null
$PY -W ignore tools/rows.py out/skin "$P/fonts" "$F/hmi/lsd/jars/lang_data.zip" > /dev/null
$PY tools/skin_font.py "$P/fonts/roboto" out/skin
$PY tools/package.py
