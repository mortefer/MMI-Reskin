#!/bin/sh
# Turns the 3D menu on from the next start of the unit: one line in the interface's start file.
. /mnt/app/mmi-reskin/common.sh
LSD=/mnt/app/eso/hmi/lsd/lsd.sh
NEW=$LSD.mmireskin
JXE='BOOTCLASSPATH="$BOOTCLASSPATH:$LSD_DIR/lsd.jxe"'
LINE='if /bin/sh /mnt/app/mmi-reskin/boot.sh > /dev/null 2>&1; then BOOTCLASSPATH="$BOOTCLASSPATH:/mnt/app/mmi-reskin/MmiReskin.jar"; fi'
count() { awk -v l="$2" '$0 == l { n++ } END { print n + 0 }' "$1"; }
turn_on() {
    [ -s $DIR/MmiReskin.jar ] && [ -s $DIR/menu.sh ] && [ -s $DIR/boot.sh ] || { echo "MMI-Reskin is not whole. Install it again."; return 1; }
    [ -s $LSD ] && [ "`count $LSD "$JXE"`" = 1 ] || { echo "The unit's start file is not as expected. Nothing was changed."; return 1; }
    mount -uw /mnt/app || { echo "Could not make /mnt/app writable."; return 1; }
    if [ "`count $LSD "$LINE"`" = 0 ]; then
        # A copy first, so that the new file has the old one's rights; then the text.
        rm -f $NEW
        cp -p $LSD $NEW
        awk -v j="$JXE" -v l="$LINE" '$0 == j { print l } { print }' $LSD > $NEW
        WANT=`wc -l < $LSD`; WANT=`expr $WANT + 1`
        if [ "`count $NEW "$LINE"`" = 1 ] && [ `wc -l < $NEW` -eq $WANT ] && [ "`awk -v l="$LINE" '$0 != l' $NEW`" = "`cat $LSD`" ]; then
            sync; mv $NEW $LSD
        else
            rm -f $NEW; echo "The new start file is not right. Nothing was changed."; return 1
        fi
    fi
    if [ ! -f $DIR/GOOD ]; then echo 1 > $DIR/TRY; fi
    echo 1 > $DIR/ON && sync
}
if turn_on; then R=0; else R=1; fi
mount -ur /mnt/app 2>/dev/null
if [ $R = 0 ]; then echo "Restart the unit: the menu is there from the start."; echo "Leave it on for two minutes the first time: then it stays on. Restarted sooner, it is off again."; echo MMIRESKIN_MENU_ON; else echo MMIRESKIN_FAILED; fi
exit $R
