#!/bin/sh
# The live menu against the unit's own 3D file, told what to show by files as our Java writes them:
#   tests/live.sh <content.kzb> <folder for pictures>
set -eu
cd "$(dirname "$0")/.."
K=$(cd "$(dirname "$1")" && pwd); O=$(mkdir -p "$2" && cd "$2" && pwd)
docker run --rm -v "$PWD":/w:ro -v "$K":/k:ro -v "$O":/out -w /w mmi-reskin-mesa:1 bash -uc '
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 T=/tmp/mmi-reskin F=0
S="src/main.c src/live.c src/drive.c src/turn.c src/menu.c src/kzb.c src/scene.c src/anim.c tests/window_mesa.c"
gcc -std=gnu99 -g -Wall -Wextra -O1 -fsanitize=address,undefined -fno-omit-frame-pointer -Isrc -o /tmp/parse tests/menu_check.c src/menu.c src/anim.c -lm && /tmp/parse || F=1
gcc -std=gnu99 -g -Wall -Wextra -O1 -fsanitize=address,undefined -fno-omit-frame-pointer -DCONF=\"/tmp/set.conf\" -DAPART=1 -o /tmp/live $S -lEGL -lGLESv2 -lm -lpthread || exit 1
ok() { if [ "$2" = "$3" ]; then echo "ok    $1"; else echo "FAIL  $1: want [$2] got [$3]"; F=1; fi; }
N=0
# say <shown> <front>: a menu of nine, Garsas last
say() { N=$((N + 1)); { printf "MR2 %d %d %d 0 0 ${3:--1} 0 0 9\n" $N $1 $2; printf "%s\n" "1003 1 Automobilis" "1004 1 Telefonas" "1005 1 Audi connect" "1014 1 Android Auto" "1007 1 Navigacija" "1008 1 Medija" "1009 1 Radijas" "1010 1 Garsas ąčę" "1006 1 Informacija"; printf "END %d\n" $N; } > $T.menu; }
beat() { cat $T.alive 2>/dev/null; }
pics() { ls /out | grep -c "ppm$"; }
seen() { grep -c "$1" /tmp/log; }
# Never wait a fixed time for something to happen: a busy computer takes longer (0.27 was held up by that). These wait for it, 30 s at
# the most, and no longer than the program lives. Fixed times are left only where nothing may happen.
till() { i=0; while ! eval "$1"; do i=$((i + 1)); if [ $i -gt 600 ] || ! kill -0 $P 2>/dev/null; then eval "$1"; return; fi; sleep .05; done; }
grew() { C=$(pics); till "[ \$(pics) -ge $((C + $1)) ]" && echo yes; }        # so many more pictures
still() { j=0; while [ $j -lt 40 ]; do C=$(pics); sleep .6; [ $(pics) = $C ] && { echo yes; return; }; j=$((j + 1)); done; }    # it has stopped drawing
beats() { A=$(beat); till "[ -n \"\$(beat)\" ] && [ \"\$(beat)\" != \"$A\" ]" && echo yes; }
says() { till "[ \$(seen \"$2\") -ge $1 ]"; }       # so many such lines
there() { says $1 "^the car is there"; }
rm -f /out/*.ppm
FRAMES=1 ASAN_OPTIONS=detect_leaks=1 LSAN_OPTIONS=suppressions=/w/tests/mesa.supp /tmp/live live 800 480 0 /k/content.kzb > /tmp/log 2>&1 & P=$!
till "[ -f $T.ready ]"
ok "ready" yes "$([ -f $T.ready ] && echo yes)"; sleep .4; ok "says nothing before it has its place" "" "$(beat)"
: > $T.go; beats > /dev/null; ok "then it counts" yes "$(beats)"
ok "nothing is drawn while no menu is on" 1 "$(pics)"
says 13 "^prepared "; ok "every background is prepared, unseen, all but the players the short way" "13 11 1" "$(seen "^prepared ") $(seen "^prepared .* way 1") $(pics)"
say 1 1007; ok "drawn while it is on" yes "$(grew 5)"; there 1
for id in 1008 1009 1010 1006 1003 1004 1005 1014 1007 1008; do say 1 $id; sleep .05; done; grew 20 > /dev/null
printf "MR2 99 0 1003 0 0 -1 0 0 1\n1003 1 Half" > $T.menu; ok "a half-written file is not followed" yes "$(grew 10)"
sleep 1.2; kill -STOP $P; sleep 2; kill -CONT $P; ok "it stood still for 2 s: said, and on what" yes "$(says 1 "^stalled: .* up to [2-9][0-9][0-9][0-9] ms, .* on: the menu, unit" && echo yes)"
say 0 1008; ok "stops drawing when the menu closes" yes "$(still)"; ok "and says where the time of a picture went" yes "$(says 1 "^a picture of the menu, on average: drawing [0-9.]* ms" && echo yes)"; ok "but goes on counting" yes "$(beats)"
say 1 1010; ok "opens again" yes "$(grew 5)"
D=; for x in 0 60138002 60138004 60138006 60138008 60138010 60138012 60138014 -1; do say 1 1003 $x; D=$D$(grew 4); done; ok "the car in every drive mode" yesyesyesyesyesyesyesyesyes "$D"
# drive <front> <set> <arrows> <level>: Audi drive select
drive() { N=$((N + 1)); { printf "MR2 %d 1 %d 0 0 %d %d %d 7\n" $N $1 $2 $3 $4; printf "%s\n" "60138002 1 Offroad" "60138004 1 Allroad" "60138006 0 Efficiency" "60138008 1 Comfort" "60138010 1 Auto" "60138012 1 Dynamic" "60138014 1 Individual"; printf "END %d\n" $N; } > $T.menu; }
station() { N=$((N + 1)); printf "MR2 %d 2 ${1:-10017} 0 0 -1 0 0 0\nEND %d\n" $N $N > $T.menu; }
ok "it says that the car is there" yes "$(beat | grep -q c && echo yes)"
say 0 1009; still > /dev/null; station; ok "a playing station is drawn" yes "$(grew 6)"; grew 30 > /dev/null
for c in 9997 10007 10009; do station $c; grew 2 > /dev/null; ok "behind a list: scene $c moves" yes "$(grew 3)"; done; station 4711; ok "a scene it does not know: nothing" yes "$(still)"
for x in "say 1 1009" station "say 1 1008" station; do $x; grew 4 > /dev/null; done; say 0 1009; ok "and no more when it is left" yes "$(still)"
say 1 1008; for c in blue black nonsense white; do printf "MMIRESKIN_CAR=auto\nMMIRESKIN_COLOUR=$c\nMMIRESKIN_SHINE=$((${#c} % 2))\n" > /tmp/set.conf; says 1 "^now auto, $c"; done; ok "other colours while it runs" "1 1 1" "$(grep -c "^now auto, blue, without" /tmp/log) $(grep -c "^now auto, black, with lamps" /tmp/log) $(grep -c "^now auto, white, with lamps" /tmp/log)"
D=; for x in "60138010 60138010 0 3" "60138012 60138010 0 3" "60138002 60138010 0 3" "60138002 60138002 3 4" "60138002 60138002 0 5" "60138006 60138002 2 2"; do drive $x; D=$D$(grew 6); done; ok "drive select is drawn" yesyesyesyesyesyes "$D"
say 1 1003; grew 4 > /dev/null; say 0 1003; still > /dev/null
kill -TERM $P; wait $P; ok "ends when asked" 0 $?; ok "and stops counting" "" "$(beat)"
ok "how it ended" STOPPED "$(tail -1 /tmp/log)"; ok "no errors, no leaks" 0 "$(grep -cE "ERROR|Sanitizer|runtime error|HUNG" /tmp/log)"; grep -E "ERROR|Sanitizer|runtime|shown for" /tmp/log | head
# opened while the car is still being read: the empty stage at once, then the car
rm -f /out/*.ppm $T.go $T.ready; say 1 1009; : > $T.go; FRAMES=1 /tmp/live live 800 480 0 /k/content.kzb 573 0 > /tmp/log 2>&1 & P=$!
ok "opened early: it draws" yes "$(grew 10)"; there 1; say 1 1008; grew 5 > /dev/null; say 0 1008; still > /dev/null; say 1 1007; grew 5 > /dev/null
kill -TERM $P; wait $P; ok "and ends well" "0 STOPPED 0" "$? $(tail -1 /tmp/log) $(grep -cE "ERROR|Sanitizer|runtime error|HUNG" /tmp/log)"
ok "an A7 when the unit says so" 1 "$(grep -c "^the car: 573 0" /tmp/log)"
# our own page: what is looked at is shown on the car, and another car comes while the program runs
page() { N=$((N + 1)); { printf "MR2 %d 3 %d 0 0 %d 0 0 %d\n" $N $1 $2 $(($# - 2)); shift 2; printf "%s\n" "$@"; printf "END %d\n" $N; } > $T.menu; }
top() { page $1 -1 "9001 1 Car model	A6 allroad" "9002 1 Colour	Silver" "9003 1 Wheels	As the car has them" "9004 1 Reflections and flares	On" "9005 1 Smooth edges	Off" "9006 1 New look of the lists	On" "9007 1 3D menu	On" "9008 1 Knob direction	Normal"; }
rims() { page $1 $2 "9300 1 As the car has them	-	auto	" "9301 1 A6 / allroad	-	a6	" "9302 1 S6 / A7 / S7	-	s6	" "9303 1 RS 6	-	rs6	" "9304 1 RS 7	-	rs7	"; }
paints() { page $1 9200 "9200 1 Silver	In use	silver	" "9201 1 White	Press to keep it	white	" "9205 1 Red	Press to keep it	red	"; }
cars() { page $1 $2 "9106 1 A6 allroad	In use	a6allroad	A6 AR" "9107 1 A7	Press to keep it	a7	A7" "9109 1 RS 7	Press to keep it	rs7	RS 7"; }
rm -f $T.go $T.ready /out/*.ppm; : > $T.go; ASAN_OPTIONS=detect_leaks=1 LSAN_OPTIONS=suppressions=/w/tests/mesa.supp FRAMES=1 /tmp/live live 800 480 0 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!; top 9001; there 1
ok "our page is drawn" "yes 1" "$(grew 5) $(seen "^our page")"
for id in 9002 9003 9004 9005 9006 9007 9008 9001; do top $id; sleep .1; done; paints 9200; grew 2 > /dev/null; paints 9205; grew 4 > /dev/null; sleep 1; paints 9200; grew 2 > /dev/null; sleep 3; C=$(pics); sleep 2; C=$(($(pics) - C)); ok "nobody turns: our page rests as well ($C pictures in 2 s)" yes "$([ $C -gt 2 ] && [ $C -le 34 ] && echo yes)"; ok "a colour looked at is not kept" 0 "$(seen "^now ")"
# the wheels: read once, all but the ones the car has; kept or not, a car that comes later wears them too
top 9003; says 3 "^the wheels .* read in"; ok "at their entry the other three are read" "3 0" "$(seen "^the wheels .* read in") $(seen "^the wheels a6 ")"; rims 9300 9300; grew 40 > /dev/null; for id in 9301 9302 9303 9304 9303; do rims $id 9300; grew 6 > /dev/null; done; cp /out/$(ls /out | grep ppm | tail -2 | head -1) /out/wheels.picture
printf "MMIRESKIN_WHEELS=rs6\n" > /tmp/set.conf; top 9003; says 1 "^now auto, silver, with lamps, wheels rs6"; grew 40 > /dev/null; cp /out/$(ls /out | grep ppm | tail -2 | head -1) /out/kept.picture; ok "kept: nothing is read again" 3 "$(seen "^the wheels")"
cars 9106 9106; grew 2 > /dev/null; cars 9107 9106; sleep .1; cars 9109 9106; sleep .1; cars 9106 9106; sleep 1.2; ok "turned past the others: none is read" 0 "$(seen "^another car")"
cars 9109 9106; there 2; grew 3 > /dev/null; ok "looked at for a moment: it comes" "1 2" "$(seen "^another car: rs7") $(seen "^the car is there")"
top 9001; there 3; grew 3 > /dev/null; ok "not kept: the old one again" "1 3" "$(seen "^another car: a6allroad") $(seen "^the car is there")"
cars 9107 9106; there 4; printf "MMIRESKIN_CAR=a7\nMMIRESKIN_COLOUR=red\nMMIRESKIN_WHEELS=a6\n" > /tmp/set.conf; says 1 "^the wheels a6: read"; top 9001; says 1 "^now a7, red"; sleep 1; ok "kept: it stays, nothing is read again" "1 2 4 1" "$(seen "^another car: a7") $(grep "^another car" /tmp/log | grep -vc a7) $(seen "^the car is there") $(seen "^now a7, red")"
say 4 1009; grew 3 > /dev/null; say 5 1009; ok "the hint over the key is drawn" yes "$(grew 8)"; cp /out/$(ls /out | grep ppm | tail -2 | head -1) /out/hint.picture; say 0 1009; printf "MMIRESKIN_CAR=s6avant\n" > /tmp/set.conf; there 5; station 10007; grew 3 > /dev/null; ok "chosen in the green menu, no screen of ours on: the same way" 1 "$(seen "^another car: s6avant")"
printf "MMIRESKIN_CAR=s7\n" > /tmp/set.conf; says 1 "^another car: s7"; kill -TERM $P; wait $P; ok "ended while a car is read: well" "0 STOPPED 0" "$? $(tail -1 /tmp/log) $(grep -cE "ERROR|Sanitizer|runtime error|HUNG" /tmp/log)"; grep -E "ERROR|Sanitizer|runtime|HUNG" /tmp/log | head -5
rm -f $T.go $T.ready; printf "MMIRESKIN_CAR=rs7\nMMIRESKIN_COLOUR=red\nMMIRESKIN_WHEELS=s6\n" > /tmp/set.conf; : > $T.go; /tmp/live live 800 480 0 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!; there 1; kill -TERM $P; wait $P; ok "started with a car and wheels chosen before: they come with it" "0 1 the wheels s6" "$? $(grep -c "^the car: 573 6, red, with lamps, wheels s6" /tmp/log) $(grep -B9 "^the car is there" /tmp/log | grep -o "^the wheels s6")"; rm -f /tmp/set.conf
rm -f $T.go $T.ready; : > $T.go; head -c 9000000 /k/content.kzb > /tmp/cut; /tmp/live live 800 480 0 /tmp/cut > /tmp/log 2>&1; ok "a broken 3D file: it goes, so the stock menu stays" "5 FAILED no" "$? $(tail -1 /tmp/log) $([ -f $T.alive ] && echo yes || echo no)"
# smooth edges: as chosen when it starts; changed later it goes on as it is, for on the unit it cannot change (window.h)
edges() { printf "MMIRESKIN_SMOOTH=$1\nMMIRESKIN_COLOUR=$2\n" > /tmp/set.conf; }
for x in "0 off 1" "1 on 0"; do set -- $x; rm -f $T.go $T.ready /out/*.ppm; edges $1 blue; : > $T.go
FRAMES=1 /tmp/live live 800 480 1 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!; say 1 1009; there 1; edges $3 red; says 1 "^now auto, red"; A=$(grew 2); kill -TERM $P; wait $P
ok "smooth edges $2 at the start: so it stays" "0 1 1 yes 0" "$? $(seen "^smooth edges") $(seen "^smooth edges $2") $A $(grep -cE "ERROR|Sanitizer|runtime error|HUNG" /tmp/log)"; done
rm -f $T.go $T.ready /tmp/set.conf; : > $T.go; /tmp/live live 800 480 1 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!; there 1; kill -TERM $P; wait $P; ok "smooth edges never chosen: off" "0 1" "$? $(seen "^smooth edges off")"
exit $F'
