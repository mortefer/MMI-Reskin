#!/bin/sh
# Turns the 3D menu on from the next start of the unit: one line in the interface's start file.
. /mnt/app/mmi-reskin/common.sh
LSD=/mnt/app/eso/hmi/lsd/lsd.sh
NEW=$LSD.mmireskin
JXE='BOOTCLASSPATH="$BOOTCLASSPATH:$LSD_DIR/lsd.jxe"'
# One line, so that turning it off is taking one line out. The second half: where our two fonts are.
OURS=mmi-reskin/MmiReskin.jar
LINE='if /bin/sh /mnt/app/mmi-reskin/boot.sh > /dev/null 2>&1; then BOOTCLASSPATH="$BOOTCLASSPATH:/mnt/app/mmi-reskin/MmiReskin.jar"; case "$VMOPTIONS" in *hwg.font.path=/eso/hmi/fonts*) VMOPTIONS="$VMOPTIONS -Dhwg.font.path=/eso/hmi/fonts:/mnt/app/mmi-reskin/fonts" ;; esac; fi'
count() { awk -v l="$2" '$0 == l { n++ } END { print n + 0 }' "$1"; }
turn_on() {
    [ -s $DIR/MmiReskin.jar ] && [ -s $DIR/menu.sh ] && [ -s $DIR/boot.sh ] || { echo "MMI-Reskin is not whole. Install it again."; return 1; }
    [ -s $LSD ] && [ "`count $LSD "$JXE"`" = 1 ] || { echo "The unit's start file is not as expected. Nothing was changed."; return 1; }
    mount -uw /mnt/app || { echo "Could not make /mnt/app writable."; return 1; }
    # The interface looks at every file of its font folders: a folder with nothing else in it.
    mkdir -p $DIR/fonts && cp $DIR/MMIReskin.ttf $DIR/MMIReskinBold.ttf $DIR/fonts/ || echo "The new font is not there: the lists keep the old one."
    if [ "`count $LSD "$LINE"`" != 1 ] || [ "`grep -c $OURS $LSD`" != 1 ]; then
        # A copy first, so that the new file has the old one's rights; then the text, without a line of an older version.
        rm -f $NEW
        cp -p $LSD $NEW
        awk -v j="$JXE" -v l="$LINE" -v o=$OURS 'index($0, o) { next } $0 == j { print l } { print }' $LSD > $NEW
        if [ "`count $NEW "$LINE"`" = 1 ] && [ "`grep -v $OURS $NEW`" = "`grep -v $OURS $LSD`" ] && [ "`tail -1 $NEW`" = "`tail -1 $LSD`" ]; then
            sync; mv $NEW $LSD
        else
            rm -f $NEW; echo "The new start file is not right. Nothing was changed."; return 1
        fi
    fi
    if [ ! -f $DIR/GOOD ]; then echo 1 > $DIR/TRY; fi
    remember MENU 1
    register
    if [ `value LOOK` = 0 ]; then echo 1 > $DIR/NOLOOK; fi
    echo 1 > $DIR/ON && sync
}
if turn_on; then R=0; else R=1; fi
read_only
if [ $R = 0 ]; then echo "Restart the unit: the menu is there from the start."; echo "Leave it on for two minutes the first time: then it stays on. Restarted sooner, it is off again."; echo MMIRESKIN_MENU_ON; else echo MMIRESKIN_FAILED; fi
exit $R
