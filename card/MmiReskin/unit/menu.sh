#!/bin/sh
# Runs the 3D menu for as long as the unit is on. Started by MmiReskin.jar after the unit's start, never by hand.
. /mnt/app/mmi-reskin/common.sh
trap '' 1 13
if running; then exit 0; fi
[ -f $DIR/ON ] || exit 0
exec < /dev/null > $T.menu.log 2>&1
echo "MMI-Reskin menu `cat $DIR/version.txt`"
if [ ! -f $DIR/GOOD ]; then
    # The interface started us 20 s after its own start. Still there after 40 more: the trial went well (boot.sh).
    (
        sleep 40
        if kill -0 $PPID && [ -f $DIR/ON ]; then mount -uw /mnt/app; echo 1 > $DIR/GOOD; sync; mount -ur /mnt/app; echo "the trial went well"; fi
    ) &
fi
SIZE=
N=0
while [ $N -lt 5 ]; do
    context > /dev/null
    SIZE=`awk '/^display /{ n++ } n == 1 && /size:/ { sub(/.*size: */, ""); print $1 + 0, $3 + 0; exit }' $OUT`
    case "$SIZE" in [1-9]*\ [1-9]*) break ;; esac
    SIZE=; N=`expr $N + 1`; sleep 2
done
if [ -z "$SIZE" ]; then echo "ERROR: no screen size, the stock menu stays"; rm -f $OUT; exit 1; fi
KZB=/eso/content.kzb
if [ ! -f $KZB ]; then KZB=/mnt/app/eso/content.kzb; fi
rm -f $T.go $T.ready $T.alive
echo 24 > $T.before
(
    # lib-target holds the shader compiler.
    LD_LIBRARY_PATH=/eso/lib:/lib:/usr/lib:/armle/lib:/armle/usr/lib:/root/lib-target:/mnt/app/root/lib-target; IPL_CONFIG_DIR=/etc/eso/production
    export LD_LIBRARY_PATH IPL_CONFIG_DIR
    exec $DIR/mmi3d live $SIZE 1 $KZB
) &
PROG=$!
echo $PROG > $T.pid
N=0
while [ ! -f $T.ready ] && kill -0 $PROG 2>/dev/null && [ $N -lt 40 ]; do sleep 1; N=`expr $N + 1`; done
if [ -f $T.ready ]; then
    # Top to bottom: the menu's own window with its pop-ups, ours, the stock 3D. The HMI switches to it by itself.
    dmdt dc $CTX 16 $WIN 41
    : > $T.go
    echo "the menu is ready"
fi
wait $PROG
echo "program returned $?"
rm -f $T.pid $T.go $T.ready $T.alive $T.before $OUT
