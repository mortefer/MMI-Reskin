#!/bin/sh
# Pictures to look at while working on a scene. They show Audi's car: never in the repo, so give a folder outside it (or in out/).
#   tools/look.sh modes <content.kzb> <folder> [type line]     Audi drive select, a sheet of all modes, lowered and raised
#   tools/look.sh film  <content.kzb> <folder> [type line]     the same as a film of 34 s (needs ffmpeg)
#   tools/look.sh fly   <content.kzb> <folder> [type line]     the flight to the MMI screen and back, picture by picture
# type and line as in scene_which(): 572 4 is the allroad (when left out), 573 6 the RS7. PYTHON as in build.sh.
set -eu
[ $# -ge 3 ] || { sed -n 2,7p "$0"; exit 2; }
WHAT=$1; K=$(cd "$(dirname "$2")" && pwd)/$(basename "$2"); mkdir -p "$3"; O=$(cd "$3" && pwd); TYPE=${4:-572}; LINE=${5:-4}; PY=${PYTHON:-python3}
cd "$(dirname "$0")/.."
docker image inspect mmi-reskin-mesa:1 > /dev/null 2>&1 || docker build -q -t mmi-reskin-mesa:1 tests > /dev/null
in_box() { docker run --rm -v "$PWD":/w:ro -v "$K":/content.kzb:ro -v "$O":/out -w /w mmi-reskin-mesa:1 sh -euc '
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1; L="-lEGL -lGLESv2 -lm -lpthread"'"
$1" - "$TYPE" "$LINE"; }
sheet() { $PY -c '
import sys
from PIL import Image
to, across, w, h = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]); f = sys.argv[5:]
s = Image.new("RGB", (across * w, (len(f) + across - 1) // across * h))
for i, n in enumerate(f): s.paste(Image.open(n).resize((w, h)), (i % across * w, i // across * h))
s.save(to); print(to)' "$@"; }
MODES='gcc -std=gnu99 -O2 -Wall -Wextra -Werror -Isrc -o /tmp/m tools/modes.c src/kzb.c src/scene.c src/anim.c tests/window_mesa.c $L; /tmp/m /content.kzb $1 $2 /out'
case $WHAT in
modes) in_box "$MODES"; sheet "$O/modes.png" 3 800 480 "$O"/m[0-8].ppm; rm -f "$O"/m[0-8].ppm ;;
film) in_box "$MODES film"; ffmpeg -loglevel error -y -f rawvideo -pix_fmt rgb24 -s 800x480 -r 25 -i "$O/film.rgb" -c:v libx264 -crf 20 -pix_fmt yuv420p "$O/drive-select.mp4"; rm -f "$O/film.rgb"; echo "$O/drive-select.mp4" ;;
fly) in_box 'gcc -std=gnu99 -O2 -Isrc -o /tmp/f tools/fly.c src/kzb.c src/anim.c tests/window_mesa.c $L
/tmp/f /content.kzb 7 3 $1 $2 /out/fly-a 75 21 & /tmp/f /content.kzb 0 3 $1 $2 /out/fly-b 75 21 & /tmp/f /content.kzb 3 7 $1 $2 /out/fly-c 40 14 & /tmp/f /content.kzb 3 4 $1 $2 /out/fly-d 40 14 & wait'
    sheet "$O/fly.png" 7 267 160 "$O"/fly-[abcd][0-9][0-9].ppm; rm -f "$O"/fly-[abcd][0-9][0-9].ppm ;;
*) echo "modes, film or fly"; exit 2 ;;
esac
