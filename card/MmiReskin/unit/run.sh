#!/bin/sh
# Shows the 3D test on the centre screen for about a minute, then puts the old picture back.
#   run.sh [smooth]
# The result is in /tmp/mmi-reskin.log and, with the card in, in MmiReskin/results on it.
. /mnt/app/mmi-reskin/common.sh
SMOOTH=0
if [ "$1" = smooth ] || [ "$2" = smooth ]; then SMOOTH=1; fi

if [ "$1" != work ]; then
    if [ ! -f $T.busy ] && running; then echo "The 3D menu itself is on. Turn it off first."; exit 1; fi
    if [ -f $T.busy ] && kill -0 "`cat $T.busy`" 2>/dev/null; then echo "The test is running already."; exit 1; fi
    if [ $SMOOTH = 1 ]; then MODE=smooth; else MODE=plain; fi
    # By itself, so that neither the green menu nor a lost connection ends it halfway.
    sh $DIR/run.sh work $MODE < /dev/null > $T.log 2>&1 &
    echo $! > $T.busy
    echo "The test starts in a few seconds and ends by itself after about a minute."
    echo "Please leave the knob alone while it runs."
    exit 0
fi

trap '' 1 2 13 15
echo "MMI-Reskin 3D test `cat $DIR/version.txt`, $2"
run_test() {
    BEFORE=`context`
    case "$BEFORE" in
        ''|$CTX) echo "ERROR: could not read what the screen shows (got \"$BEFORE\"), not starting"; cat $OUT; echo FAILED; return ;;
    esac
    echo "$BEFORE" > $T.before
    SIZE=`awk '/^display /{ n++ } n == 1 && /size:/ { sub(/.*size: */, ""); print $1 + 0, $3 + 0; exit }' $OUT`
    echo "screen setup $BEFORE, size $SIZE"
    case "$SIZE" in
        [1-9]*\ [1-9]*) ;;
        *) echo "ERROR: no screen size, not starting"; echo FAILED; return ;;
    esac
    KZB=/eso/content.kzb
    if [ ! -f $KZB ]; then KZB=/mnt/app/eso/content.kzb; fi

    rm -f $T.go $T.ready $T.out
    (
        trap - 2 15     # it can be ended, unlike this script
        # lib-target holds libcgdrv.so, the shader compiler: without it nothing can be drawn.
        LD_LIBRARY_PATH=/eso/lib:/lib:/usr/lib:/armle/lib:/armle/usr/lib:/root/lib-target:/mnt/app/root/lib-target; IPL_CONFIG_DIR=/etc/eso/production
        export LD_LIBRARY_PATH IPL_CONFIG_DIR
        exec $DIR/mmi3d $SIZE $SMOOTH $KZB
    ) < /dev/null > $T.out 2>&1 &
    PROG=$!
    echo $PROG > $T.pid
    N=0
    while [ ! -f $T.ready ] && kill -0 $PROG 2>/dev/null && [ $N -lt 60 ]; do sleep 0.2 2>/dev/null || sleep 1; N=`expr $N + 1`; done
    SHOWN=0
    if [ -f $T.ready ]; then
        SHOWN=1
        dmdt dc $CTX $WIN
        dmdt sc 0 $CTX
        : > $T.go
        N=0
        while kill -0 $PROG 2>/dev/null && [ $N -lt 95 ]; do sleep 1; N=`expr $N + 1`; done
    fi
    if kill -0 $PROG 2>/dev/null; then
        echo "ERROR: the program did not end, ending it"
        kill -9 $PROG
    fi
    wait $PROG 2>/dev/null
    echo "program returned $?"
    if [ $SHOWN = 1 ]; then screen_back; else echo "never shown"; fi
    cat $T.out
}

run_test
rm -f $T.pid $T.go $T.ready $T.before $T.out $OUT
for C in /fs/sda0 /fs/sdb0; do
    if [ -d $C/MmiReskin ]; then
        # Only a card that is read-only is changed, and put back: ClusterMap may be writing to it.
        RO=0
        if ! mkdir -p $C/MmiReskin/results 2>/dev/null || ! : > $C/MmiReskin/results/last 2>/dev/null; then RO=1; mount -uw $C 2>/dev/null; mkdir -p $C/MmiReskin/results; fi
        rm -f $C/MmiReskin/results/last
        N=1
        while [ -f $C/MmiReskin/results/test$N.txt ]; do N=`expr $N + 1`; done
        cp $T.log $C/MmiReskin/results/test$N.txt && sync
        if [ $RO = 1 ]; then mount -ur $C 2>/dev/null; fi
        break
    fi
done
rm -f $T.busy
