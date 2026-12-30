#!/bin/sh
# The live menu against the unit's own 3D file, told what to show by files as our Java writes them:
#   tests/live.sh <content.kzb> <folder for pictures>
set -eu
cd "$(dirname "$0")/.."
K=$(cd "$(dirname "$1")" && pwd); O=$(mkdir -p "$2" && cd "$2" && pwd)
docker run --rm -v "$PWD":/w:ro -v "$K":/k:ro -v "$O":/out -w /w mmi-reskin-mesa:1 bash -uc '
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 T=/tmp/mmi-reskin F=0
S="src/main.c src/live.c src/menu.c src/kzb.c src/scene.c src/anim.c tests/window_mesa.c"
gcc -std=gnu99 -g -Wall -Wextra -O1 -fsanitize=address,undefined -fno-omit-frame-pointer -Isrc -o /tmp/parse tests/menu_check.c src/menu.c src/anim.c -lm && /tmp/parse || F=1
gcc -std=gnu99 -g -Wall -Wextra -O1 -fsanitize=address,undefined -fno-omit-frame-pointer -DCONF=\"/tmp/set.conf\" -o /tmp/live $S -lEGL -lGLESv2 -lm -lpthread || exit 1
ok() { if [ "$2" = "$3" ]; then echo "ok    $1"; else echo "FAIL  $1: want [$2] got [$3]"; F=1; fi; }
N=0
# say <shown> <front>: a menu of nine, Garsas last
say() { N=$((N + 1)); { printf "MR2 %d %d %d 0 0 -1 0 0 9\n" $N $1 $2; printf "%s\n" "1003 1 Automobilis" "1004 1 Telefonas" "1005 1 Audi connect" "1014 1 Android Auto" "1007 1 Navigacija" "1008 1 Medija" "1009 1 Radijas" "1010 1 Garsas ąčę" "1006 1 Informacija"; printf "END %d\n" $N; } > $T.menu; }
beat() { cat $T.alive 2>/dev/null; }
pics() { ls /out | grep -c "ppm$"; }
rm -f /out/*.ppm
FRAMES=1 ASAN_OPTIONS=detect_leaks=1 LSAN_OPTIONS=suppressions=/w/tests/mesa.supp /tmp/live live 800 480 0 /k/content.kzb > /tmp/log 2>&1 & P=$!
i=0; while [ ! -f $T.ready ] && [ $i -lt 100 ]; do sleep .1; i=$((i + 1)); done
ok "ready" yes "$([ -f $T.ready ] && echo yes)"; sleep .4; ok "says nothing before it has its place" "" "$(beat)"
: > $T.go; sleep .5; A=$(beat); sleep .5; B=$(beat); ok "then it counts" yes "$([ -n "$A" ] && [ "$A" != "$B" ] && echo yes)"
ok "nothing is drawn while no menu is on" 1 "$(pics)"
say 1 1007; sleep 1.2; C=$(pics); ok "drawn while it is on" yes "$([ $C -gt 5 ] && echo yes)"
for id in 1008 1009 1010 1006 1003 1004 1005 1014 1007 1008; do say 1 $id; sleep .05; done; sleep 1.2
printf "MR2 99 0 1003 0 0 -1 0 0 1\n1003 1 Half" > $T.menu; sleep .3; C=$(pics); sleep .4; ok "a half-written file is not followed" yes "$([ $(pics) -gt $C ] && echo yes)"
say 0 1008; sleep .4; C=$(pics); sleep .5; ok "stops drawing when the menu closes" "$C" "$(pics)"; A=$(beat); sleep .4; ok "but goes on counting" yes "$([ "$A" != "$(beat)" ] && echo yes)"
say 1 1010; sleep 1; ok "opens again" yes "$([ $(pics) -gt $C ] && echo yes)"
# drive <front> <set> <arrows> <level>: Audi drive select
drive() { N=$((N + 1)); { printf "MR2 %d 1 %d 0 0 %d %d %d 7\n" $N $1 $2 $3 $4; printf "%s\n" "60138002 1 Offroad" "60138004 1 Allroad" "60138006 0 Efficiency" "60138008 1 Comfort" "60138010 1 Auto" "60138012 1 Dynamic" "60138014 1 Individual"; printf "END %d\n" $N; } > $T.menu; }
station() { N=$((N + 1)); printf "MR2 %d 2 ${1:-10017} 0 0 -1 0 0 0\nEND %d\n" $N $N > $T.menu; }
ok "it says that the car is there" yes "$(beat | grep -q c && echo yes)"
say 0 1009; sleep .4; C=$(pics); station; sleep 4; ok "a playing station is drawn" yes "$([ $(pics) -gt $((C + 5)) ] && echo yes)"
for c in 9997 10007 10009; do station $c; sleep .8; C=$(pics); sleep 1; ok "behind a list: scene $c moves" yes "$([ $(pics) -gt $((C + 2)) ] && echo yes)"; done; station 4711; sleep .4; C=$(pics); sleep .5; ok "a scene it does not know: nothing" "$C" "$(pics)"
say 1 1009; sleep .4; station; sleep 1; say 1 1008; sleep .4; station; sleep .4; say 0 1009; sleep .5; C=$(pics); sleep .5; ok "and no more when it is left" "$C" "$(pics)"
say 1 1008; for c in blue black nonsense white; do printf "MMIRESKIN_CAR=auto\nMMIRESKIN_COLOUR=$c\nMMIRESKIN_SHINE=$((${#c} % 2))\n" > /tmp/set.conf; sleep 1.3; done; ok "other colours while it runs" "1 1 1" "$(grep -c "^now auto, blue, without" /tmp/log) $(grep -c "^now auto, black, with lamps" /tmp/log) $(grep -c "^now auto, white, with lamps" /tmp/log)"
drive 60138010 60138010 0 3; sleep 1; C=$(pics); drive 60138012 60138010 0 3; sleep .3; drive 60138002 60138010 0 3; sleep .3; drive 60138002 60138002 3 4; sleep .6; drive 60138002 60138002 0 5; sleep .4; drive 60138006 60138002 2 2; sleep .5; ok "drive select is drawn" yes "$([ $(pics) -gt $((C + 10)) ] && echo yes)"
say 1 1003; sleep .5; say 0 1003; sleep .4
kill -TERM $P; wait $P; ok "ends when asked" 0 $?; ok "and stops counting" "" "$(beat)"
ok "how it ended" STOPPED "$(tail -1 /tmp/log)"; ok "no errors, no leaks" 0 "$(grep -cE "ERROR|Sanitizer|runtime error|HUNG" /tmp/log)"; grep -E "ERROR|Sanitizer|runtime|shown for" /tmp/log | head
# opened while the car is still being read: the empty stage at once, then the car
rm -f /out/*.ppm $T.go $T.ready; say 1 1009; : > $T.go; FRAMES=1 /tmp/live live 800 480 0 /k/content.kzb 573 0 > /tmp/log 2>&1 & P=$!
sleep 2.5; ok "opened early: it draws" yes "$([ $(pics) -gt 10 ] && echo yes)"; say 1 1008; sleep .5; say 0 1008; sleep .3; say 1 1007; sleep .5
kill -TERM $P; wait $P; ok "and ends well" "0 STOPPED 0" "$? $(tail -1 /tmp/log) $(grep -cE "ERROR|Sanitizer|runtime error|HUNG" /tmp/log)"
ok "an A7 when the unit says so" 1 "$(grep -c "^the car: 573 0" /tmp/log)"
# our own page: what is looked at is shown on the car, and another car comes while the program runs
page() { N=$((N + 1)); { printf "MR2 %d 3 %d 0 0 %d 0 0 %d\n" $N $1 $2 $(($# - 2)); shift 2; printf "%s\n" "$@"; printf "END %d\n" $N; } > $T.menu; }
top() { page $1 -1 "9001 1 Car model	A6 allroad" "9002 1 Colour	Silver" "9003 1 Reflections and flares	On" "9004 1 Smooth edges	On" "9005 1 New look of the lists	On" "9006 1 3D menu	On"; }
paints() { page $1 9200 "9200 1 Silver	In use	silver	" "9201 1 White	Press to keep it	white	" "9205 1 Red	Press to keep it	red	"; }
cars() { page $1 $2 "9106 1 A6 allroad	In use	a6allroad	A6 AR" "9107 1 A7	Press to keep it	a7	A7" "9109 1 RS 7	Press to keep it	rs7	RS 7"; }
seen() { grep -c "$1" /tmp/log; }
there() { i=0; while [ $(seen "^the car is there") -lt $1 ] && [ $i -lt 150 ]; do sleep .1; i=$((i + 1)); done; }
rm -f $T.go $T.ready /out/*.ppm; : > $T.go; ASAN_OPTIONS=detect_leaks=1 LSAN_OPTIONS=suppressions=/w/tests/mesa.supp FRAMES=1 /tmp/live live 800 480 0 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!; top 9001; there 1; sleep 1
C=$(pics); sleep .5; ok "our page is drawn" yes "$([ $(pics) -gt $C ] && [ $(seen "^our page") = 1 ] && echo yes)"
for id in 9002 9003 9004 9005 9006 9001; do top $id; sleep .1; done; paints 9200; sleep .3; paints 9205; sleep 1; paints 9200; sleep .3; ok "a colour looked at is not kept" 0 "$(seen "^now ")"
cars 9106 9106; sleep .3; cars 9107 9106; sleep .2; cars 9109 9106; sleep .2; cars 9106 9106; sleep 1.2; ok "turned past the others: none is read" 0 "$(seen "^another car")"
cars 9109 9106; there 2; sleep 1.5; ok "looked at for a moment: it comes" "1 2" "$(seen "^another car: rs7") $(seen "^the car is there")"
top 9001; there 3; sleep .5; ok "not kept: the old one again" "1 3" "$(seen "^another car: a6allroad") $(seen "^the car is there")"
cars 9107 9106; there 4; printf "MMIRESKIN_CAR=a7\nMMIRESKIN_COLOUR=red\n" > /tmp/set.conf; top 9001; sleep 1.5; ok "kept: it stays, nothing is read again" "1 2 4 1" "$(seen "^another car: a7") $(grep "^another car" /tmp/log | grep -vc a7) $(seen "^the car is there") $(seen "^now a7, red")"
say 4 1009; sleep .5; say 0 1009; printf "MMIRESKIN_CAR=s6avant\n" > /tmp/set.conf; there 5; station 10007; sleep 1; ok "chosen in the green menu, no screen of ours on: the same way" 1 "$(seen "^another car: s6avant")"
printf "MMIRESKIN_CAR=s7\n" > /tmp/set.conf; sleep 1.3; kill -TERM $P; wait $P; ok "ended while a car is read: well" "0 STOPPED 0" "$? $(tail -1 /tmp/log) $(grep -cE "ERROR|Sanitizer|runtime error|HUNG" /tmp/log)"; grep -E "ERROR|Sanitizer|runtime|HUNG" /tmp/log | head -5
rm -f $T.go $T.ready; printf "MMIRESKIN_CAR=rs7\nMMIRESKIN_COLOUR=red\n" > /tmp/set.conf; : > $T.go; /tmp/live live 800 480 0 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!; sleep 2.5; kill -TERM $P; wait $P; ok "started with a car chosen before" "0 1" "$? $(grep -c "^the car: 573 6, red, with lamps" /tmp/log)"; rm -f /tmp/set.conf
rm -f $T.go $T.ready; : > $T.go; head -c 9000000 /k/content.kzb > /tmp/cut; /tmp/live live 800 480 0 /tmp/cut > /tmp/log 2>&1; ok "a broken 3D file: it goes, so the stock menu stays" "5 FAILED no" "$? $(tail -1 /tmp/log) $([ -f $T.alive ] && echo yes || echo no)"
# smooth edges on and off while it runs; and a chip that refuses, or loses the window. Smooth pictures take the computer long: wait for the answer.
edges() { printf "MMIRESKIN_SMOOTH=$1\n" > /tmp/set.conf; }
says() { i=0; while [ $(seen "$2") -lt $1 ] && [ $i -lt 200 ]; do sleep .1; i=$((i + 1)); done; }
more() { C=$(pics); i=0; while [ $(pics) -lt $((C + 2)) ] && [ $i -lt 200 ]; do sleep .1; i=$((i + 1)); done; [ $(pics) -ge $((C + 2)) ] && echo yes; }
ON="^smooth edges on: done"; OFF="^smooth edges off: done"
rm -f $T.go $T.ready /out/*.ppm; edges 0; : > $T.go; ASAN_OPTIONS=detect_leaks=1 LSAN_OPTIONS=suppressions=/w/tests/mesa.supp FRAMES=1 /tmp/live live 800 480 1 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!; say 1 1009; there 1
edges 1; says 1 "$ON"; A=$(more); edges 0; says 1 "$OFF"; A=$A$(more); top 9004; edges 1; says 2 "$ON"; A=$A$(more); station 10007; edges 0; says 2 "$OFF"; A=$A$(more)
ok "smooth edges as chosen, and changed while it runs: menu, our page, behind a list" "1 2 2 yesyesyesyes" "$(seen "^smooth edges off$") $(seen "$ON") $(seen "$OFF") $A"
echo 0 > /tmp/smooth_fails; edges 1; says 1 "^smooth edges on: refused"; ok "refused: it goes on as before" "1 yes" "$(seen "^smooth edges on: refused") $(more)"
echo -1 > /tmp/smooth_fails; edges 0; wait $P; ok "the window lost: it asks to be started again" "20 no 0" "$? $([ -f $T.alive ] && echo yes || echo no) $(grep -cE "ERROR|Sanitizer|runtime error|HUNG" /tmp/log)"; grep -E "ERROR|Sanitizer|runtime|HUNG|smooth" /tmp/log | head -9; rm -f /tmp/smooth_fails /tmp/set.conf
exit $F'
