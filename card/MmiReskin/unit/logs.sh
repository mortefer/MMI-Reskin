#!/bin/sh
# Our own logs since the last start, in one file on the card: for somebody without SSH to send. Nothing of the car's
# identity, the phone or places: only the software's name, our settings, what our two programs wrote and the free memory.
. /mnt/app/mmi-reskin/common.sh
ALL=$T.all
{
    echo "MMI-Reskin `cat $DIR/version.txt`"
    grep "Current train" /net/rcc/dev/shmem/version.txt 2>/dev/null
    for F in ON GOOD TRY NOLOOK; do if [ -f $DIR/$F ]; then echo "$F"; fi; done
    if [ -f $CONF ]; then cat $CONF; fi
    if running; then echo "the 3D program runs"; else echo "the 3D program does not run"; fi
    echo "screen setup `context`"
    df -k /mnt/app | awk '$NF ~ /^\/mnt\/app\/?$/'
    for F in menu.log java.log log; do echo "---- $F"; if [ -f $T.$F ]; then cat $T.$F; else echo none; fi; done
    for F in last last2 last3; do if [ -f $DIR/$F.txt ]; then echo "======== an earlier run, $F (last is the newest)"; cat $DIR/$F.txt; fi; done
} > $ALL 2>&1
rm -f $OUT
if W=`to_card $ALL logs`; then echo "Saved on the card: $W"; R=0; else echo "Not saved. The card with the MmiReskin folder must be in the slot."; R=1; fi
rm -f $ALL
exit $R
