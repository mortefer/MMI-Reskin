#!/bin/sh
# Runs the 3D menu for as long as the unit is on. Started by MmiReskin.jar with the interface, never by hand.
# menu.sh [<type> <line>]: the car, as the unit is coded (scene_which in src/scene.c)
. /mnt/app/mmi-reskin/common.sh
trap '' 1 13
if running; then exit 0; fi
[ -f $DIR/ON ] || exit 0
# The 3D program reads its settings from this copy: flash may be slow, and it reads them once a second. If there is no copy, it reads the flash.
rm -f /tmp/mmireskin.conf
cp /mnt/app/mmi-reskin.conf /tmp/mmireskin.conf 2>/dev/null
exec < /dev/null > $T.menu.log 2>&1
echo "MMI-Reskin menu `cat $DIR/version.txt`"
# The logs of the three runs before, last.txt is the newest: for the phone and the card. Then once a minute this one's.
if [ -f $DIR/now.txt ]; then
    mount -uw /mnt/app
    if [ -f $DIR/last2.txt ]; then mv $DIR/last2.txt $DIR/last3.txt; fi
    if [ -f $DIR/last.txt ]; then mv $DIR/last.txt $DIR/last2.txt; fi
    mv $DIR/now.txt $DIR/last.txt
    read_only
fi
for F in last last2 last3; do if [ -f $DIR/$F.txt ]; then cp $DIR/$F.txt $T.$F.txt; fi; done
KEEP=$T.run$$
: > $KEEP
(
    K=0
    while [ -f $KEEP ] && kill -0 $$ 2>/dev/null; do
        sleep 10; K=`expr $K + 1`
        if [ `expr $K % 6` = 0 ] && [ -f $KEEP ] && kill -0 $$ 2>/dev/null; then keep_logs; fi
    done
) > /dev/null 2>&1 &
# The last lines count most: what it said when it ended.
finish() {
    rm -f $KEEP
    FN=0; while [ -f $T.save ] && [ $FN -lt 5 ]; do sleep 1; FN=`expr $FN + 1`; done       # it is writing just now
    keep_logs
}
if [ ! -f $DIR/GOOD ]; then
    # The interface started us with itself. Still there after a minute: the trial went well (boot.sh).
    (
        sleep 60
        if kill -0 $PPID && [ -f $DIR/ON ]; then mount -uw /mnt/app; echo 1 > $DIR/GOOD; read_only; echo "the trial went well"; fi
    ) &
fi
SIZE=
N=0
# This early the screen may not be known yet. Look often: every moment here is a moment without our menu.
while [ $N -lt 60 ]; do
    context > /dev/null
    if [ $DN -ge 40 ]; then N=`expr $N + 11`; fi    # 8 s without an answer: five times at the most
    SIZE=`awk '/^display /{ n++ } n == 1 && /size:/ { sub(/.*size: */, ""); print $1 + 0, $3 + 0; exit }' $OUT`
    case "$SIZE" in [1-9]*\ [1-9]*) break ;; esac
    SIZE=; N=`expr $N + 1`; sleep 0.2 2>/dev/null || sleep 1
done
if [ $N -gt 0 ]; then echo "screen size after $N more looks"; fi
if [ -z "$SIZE" ]; then echo "ERROR: no screen size, the stock menu stays"; rm -f $OUT; finish; exit 1; fi
KZB=/eso/content.kzb
if [ ! -f $KZB ]; then KZB=/mnt/app/eso/content.kzb; fi
echo 24 > $T.before
# So early in the unit's start something may not be there yet: three tries.
TRIES=0
: > $T.keep
while :; do
    TRIES=`expr $TRIES + 1`
    rm -f $T.go $T.ready $T.alive
    (
        # lib-target holds the shader compiler.
        LD_LIBRARY_PATH=/eso/lib:/lib:/usr/lib:/armle/lib:/armle/usr/lib:/root/lib-target:/mnt/app/root/lib-target; IPL_CONFIG_DIR=/etc/eso/production
        export LD_LIBRARY_PATH IPL_CONFIG_DIR
        if [ $# = 2 ]; then exec $DIR/mmi3d live $SIZE 1 $KZB $1 $2; fi
        exec $DIR/mmi3d live $SIZE 1 $KZB
    ) &
    PROG=$!
    echo $PROG > $T.pid
    # Turned off or removed meanwhile: its end_program saw either our number or not; both ways nothing stays.
    if [ ! -f $T.keep ]; then kill -9 $PROG 2>/dev/null; wait $PROG; echo "turned off"; break; fi
    N=0
    while [ ! -f $T.ready ] && kill -0 $PROG 2>/dev/null && [ $N -lt 200 ]; do sleep 0.2 2>/dev/null || sleep 1; N=`expr $N + 1`; done
    if [ -f $T.ready ]; then
        # Top to bottom: the menu's own window with its pop-ups, ours, the stock 3D. The HMI switches to it by itself.
        dmdt dc $CTX 16 $WIN 41
        : > $T.go
        echo "the menu is ready"
        wait $PROG
        CODE=$?
        echo "program returned $CODE"
        # It ends by itself only when something went wrong: again then, three times in all.
        if [ $CODE = 0 ] || [ $TRIES -ge 3 ]; then break; fi
        rm -f $T.alive
        sleep 3
        if [ ! -f $DIR/ON ] || [ ! -f $T.keep ]; then echo "turned off"; break; fi
        continue
    fi
    if kill -0 $PROG 2>/dev/null; then echo "ERROR: no picture in time, ended"; kill -9 $PROG 2>/dev/null; fi
    wait $PROG
    echo "program returned $?, try $TRIES"
    if [ $TRIES -ge 3 ]; then break; fi
    sleep 3
    if [ ! -f $DIR/ON ] || [ ! -f $T.keep ]; then echo "turned off"; break; fi
done
rm -f $T.pid $T.go $T.ready $T.alive $T.before $T.keep $OUT
finish
