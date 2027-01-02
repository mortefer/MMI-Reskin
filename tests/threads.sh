#!/bin/sh
# Loading in a second thread: do the two ever touch the same thing at once, and does the program end
# cleanly at whatever moment it is stopped or fails?   tests/threads.sh <content.kzb>
# Five parts at the same time, each in a container of its own (they share file names in /tmp).
set -eu
cd "$(dirname "$0")/.."
K=$(cd "$(dirname "$1")" && pwd); T=$(mktemp -d "${TMPDIR:-/tmp}/threads.XXXXXX"); PIDS=
# The thread checker needs a call that Docker's own rules refuse.
for part in whole "stop thread" "stop address,undefined" fail wheels; do
docker run --rm --security-opt seccomp=unconfined -v "$PWD":/w:ro -v "$K":/k:ro -w /w mmi-reskin-mesa:1 bash -uc '
F=0; T=/tmp/mmi-reskin; : > $T.go; S="src/main.c src/kzb.c src/scene.c src/anim.c src/menu.c src/live.c src/drive.c src/turn.c tests/window_none.c"
build() { gcc -std=gnu99 -g -Wall -Wextra -O1 -Isrc -fsanitize=$1 -fno-omit-frame-pointer -o /tmp/p $S -lm -lpthread || exit 1; }
ok() { if [ "$2" = "$3" ]; then echo "ok    $1"; else echo "FAIL  $1: want [$2] got [$3]"; F=1; fi; }
bad() { grep -cE "WARNING: Thread|ERROR: (Add|Leak)|runtime error|Segm" $1; }
case $1 in
whole) build thread; SLOW=2 /tmp/p 800 480 0 /k/content.kzb .5 .5 > /tmp/log 2>&1; ok "a whole run: the threads keep apart" "0 0 DONE" "$? $(bad /tmp/log) $(tail -1 /tmp/log)"; grep -A9 WARNING /tmp/log | head -30 ;;
stop) build $2; B=0; E=0; H=0; N=0
    for ms in 000 005 010 020 030 040 050 060 070 080 090 100 120 140 160 180 200 250 300 350 400 500 700 900; do
        /tmp/p 800 480 0 /k/content.kzb .5 .5 > /tmp/log 2>&1 & P=$!; sleep 0.$ms; kill -15 $P; i=0; while kill -0 $P 2>/dev/null && [ $i -lt 80 ]; do sleep .1; i=$((i + 1)); done
        if kill -9 $P 2>/dev/null; then H=$((H + 1)); fi; wait $P; R=$?; N=$((N + 1))
        if [ $R != 0 ] && [ $R != 143 ]; then E=$((E + 1)); tail -3 /tmp/log; fi; B=$((B + $(bad /tmp/log))); done
    ok "$2: stopped at $N moments: hangs, bad ends, findings" "0 0 0" "$H $E $B" ;;
fail) for c in thread address,undefined; do build $c
    /tmp/p 800 480 0 /bin/ls > /tmp/log 2>&1; ok "$c: not the 3D file" "5 0" "$? $(bad /tmp/log)"
    head -c 9000000 /k/content.kzb > /tmp/cut; /tmp/p 800 480 0 /tmp/cut > /tmp/log 2>&1; ok "$c: file cut short" "5 0" "$? $(bad /tmp/log)"
    NOWINDOW=1 /tmp/p 800 480 0 /k/content.kzb > /tmp/log 2>&1; ok "$c: no window" "6 0" "$? $(bad /tmp/log)"; done ;;
wheels) # read while the menu runs, by themselves and with the car; stopped at any moment of it
    says() { i=0; while ! grep -q "$1" /tmp/log && kill -0 $P 2>/dev/null && [ $i -lt 600 ]; do sleep .05; i=$((i + 1)); done; grep -q "$1" /tmp/log && echo yes; }
    N=0; list() { N=$((N + 1)); printf "MR2 $N 3 $1 0 0 9300 0 0 2\n9300 1 As the car has them\t-\tauto\t\n9303 1 RS 6\t-\trs6\t\nEND $N\n" > $T.menu; }
    for c in thread address,undefined; do gcc -std=gnu99 -g -Wall -Wextra -O1 -Isrc -DCONF=\"/tmp/set.conf\" -fsanitize=$c -fno-omit-frame-pointer -o /tmp/p $S -lm -lpthread || exit 1
    rm -f $T.menu; echo MMIRESKIN_WHEELS=s6 > /tmp/set.conf; /tmp/p live 800 480 0 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!; A=$(says "^the wheels s6: read"); A=$A$(says "^the car is there"); list 9300; A=$A$(says "^our page")$(says "^the wheels rs7: read"); list 9303; sleep .3
    echo MMIRESKIN_CAR=rs7 > /tmp/set.conf; A=$A$(says "^another car: rs7"); sleep 1; echo MMIRESKIN_WHEELS=a6 >> /tmp/set.conf; A=$A$(says "^the wheels a6: read"); kill -15 $P; wait $P
    ok "$c: wheels beside the running menu" "yesyesyesyesyesyes 0 STOPPED 0" "$A $? $(tail -1 /tmp/log) $(bad /tmp/log)"; grep -A9 WARNING /tmp/log | head -30
    B=0; E=0; for ms in 00 02 04 06 08 10 13 16 20 25 30 40; do rm -f $T.menu /tmp/set.conf; /tmp/p live 800 480 0 /k/content.kzb 572 4 > /tmp/log 2>&1 & P=$!; says "^the car is there" > /dev/null; list 9303; says "^our page" > /dev/null; sleep 0.$ms; kill -15 $P; wait $P || E=$((E + 1)); B=$((B + $(bad /tmp/log))); done
    ok "$c: stopped at 12 moments while they are read: bad ends, findings" "0 0" "$E $B"; done ;;
esac
exit $F' - $part > "$T/$(echo $part | tr ' ,' '__')" 2>&1 &
PIDS="$PIDS $!"
done
RC=0; for p in $PIDS; do wait $p || RC=1; done
cat "$T"/*; rm -rf "${T:?}"; exit $RC
