#!/bin/sh
# The live menu while the real car stands, drives and has its lights on, told by a file as Real.java writes it:
#   tests/live_car.sh <content.kzb>
set -eu
cd "$(dirname "$0")/.."
K=$(cd "$(dirname "$1")" && pwd)
docker run --rm -v "$PWD":/w:ro -v "$K":/k:ro -w /w mmi-reskin-mesa:1 bash -uc '
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 T=/tmp/mmi-reskin F=0; mkdir /out
S="src/main.c src/live.c src/drive.c src/menu.c src/kzb.c src/scene.c src/anim.c tests/window_mesa.c"
gcc -std=gnu99 -g -Wall -Wextra -O1 -fsanitize=address,undefined -fno-omit-frame-pointer -DCONF=\"/tmp/set.conf\" -o /tmp/live $S -lEGL -lGLESv2 -lm -lpthread || exit 1
ok() { if [ "$2" = "$3" ]; then echo "ok    $1"; else echo "FAIL  $1: want [$2] got [$3]"; F=1; fi; }
till() { i=0; while ! eval "$1"; do i=$((i + 1)); if [ $i -gt 600 ] || ! kill -0 $P 2>/dev/null; then eval "$1"; return; fi; sleep .05; done; }
seen() { grep -c "$1" /tmp/log; }
pics() { ls /out | grep -c "ppm$"; }
grew() { C=$(pics); till "[ \$(pics) -ge $((C + $1)) ]" && echo yes; }
N=0; say() { N=$((N + 1)); printf "MR2 $N $1 $2 0 0 60138008 0 0 2\n1003 1 Car\n1007 1 Navigation\nEND $N\n" > $T.menu; }
L=0; car() { L=$((L + 1)); printf "LR1 $L $1 END $L\n" > $T.lights; }
: > $T.go; say 1 1007; FRAMES=1 ASAN_OPTIONS=detect_leaks=1 LSAN_OPTIONS=suppressions=/w/tests/mesa.supp /tmp/live live 800 480 0 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!
till "[ \$(seen \"^the car is there\") -ge 1 ]"; printf "LR1 1 35 2 END" > $T.lights; ok "a torn word about the car: not followed" "yes 0" "$(grew 6) $(seen "^the car tells")"
D=; for x in "35 0" "8 1" "27 3" "24 6" "1023 2" "640 1" "4224 1" "4098 0" "4226 1" "0 0" "-1 -1" "3 4"; do car "$x"; D=$D$(grew 6); done; ok "every light, standing, driving and backwards" yesyesyesyesyesyesyesyesyesyesyesyes "$D"
say 1 1003; ok "under the car as well" yes "$(grew 12)"; say 2 10007; ok "the road behind a list" yes "$(grew 4)"; car "128 3"; ok "and backwards" yes "$(grew 4)"; ok "said once each" 3 "$(seen "^the car tells")"
echo MMIRESKIN_SHINE=0 > /tmp/set.conf; say 1 1007; till "[ \$(seen without) -ge 1 ]"; ok "with the lamps turned off in the settings" yes "$(grew 5)"
kill -TERM $P; wait $P; ok "ends well, no errors, no leaks" "0 STOPPED 0" "$? $(tail -1 /tmp/log) $(grep -cE "ERROR|Sanitizer|runtime error|HUNG" /tmp/log)"; grep -E "ERROR|Sanitizer|runtime|HUNG" /tmp/log | head -5
exit $F'
