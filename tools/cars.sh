#!/bin/sh
# The backgrounds with a car in them, for the eight cars that are not an Allroad: out/cars/<type>-<line>_<number>.png
#   tools/cars.sh <content.kzb> <fonts folder> <the unit's lsd/images>       PYTHON as in build.sh
# They show Audi's cars: never in the repo.
set -eu
cd "$(dirname "$0")/.."
K=$1; F=$2; I=$3; PY=${PYTHON:-python3}; O=out/cars; T=$(mktemp -d "${TMPDIR:-/tmp}/cars.XXXXXX"); trap 'rm -rf "${T:?}"' EXIT
mkdir -p $O; rm -f $O/*.png
one() {     # <type>-<line> <the car's folder in the 3D file> <its picture>
    mkdir -p "$T/$1/skin"; tests/stills.sh "$K" "$T/$1" "$2" "$3" > "$T/$1/log" 2>&1 || { cat "$T/$1/log"; return 1; }
    $PY -c 'import sys; from PIL import Image; Image.open(sys.argv[1]).save(sys.argv[2])' "$T/$1/radio.ppm" "$T/$1/car.png"
    $PY -W ignore tools/skin.py "$T/$1/skin" "$T/$1/car.png" "$F" > /dev/null; $PY -W ignore tools/skin_inner.py "$T/$1/skin" "$T/$1" "$F" "$I" > /dev/null
    for n in 9992 9997 9998 9999 10000 10001 10002 10003 10007 10008 10009 10010 10016; do cp "$T/$1/skin/$n.png" "$O/$1_$n.png"; done; }
P=; for c in "571-0 AU571_A6_PA Atlas_A6_PA_x1024" "571-5 AU571_S_PA Atlas_S6_PA_x1024" "572-0 AU572_Avant_PA Atlas_A6_PA_Avant_x1024" "572-5 AU572_S_PA Atlas_S6_PA_Avant_x1024" \
    "572-6 AU572_RS6_Avant_PA Atlas_RS6_PA_Avant_16bit_1K" "573-0 AU573_A7_PA Atlas_A7_x1024" "573-5 AU573_S7_PA Atlas_S7_x1024" "573-6 AU573_RS7_PA Atlas_RS7_x1024"; do
    one $c & P="$P $!"; done
R=0; for p in $P; do wait $p || R=1; done; [ $R = 0 ] && ls $O | wc -l
