#!/bin/sh
# Turns the 3D menu off: the stock one is back at once, and the interface's start file as before.
{
    . /mnt/app/mmi-reskin/common.sh
    LSD=/mnt/app/eso/hmi/lsd/lsd.sh
    mount -uw /mnt/app || echo "Could not make /mnt/app writable."
    rm -f $DIR/ON $DIR/TRY $DIR/GOOD
    rm -rf /mnt/app/mmi-reskin/fonts
    if [ -f $T.menu.log ]; then end_program; sleep 1; screen_back; fi
    # lsd-off: the same in uninstall.sh
    if grep mmi-reskin/MmiReskin.jar $LSD > /dev/null 2>&1; then
        WAS=`wc -l < $LSD`
        cp -p $LSD $LSD.mmireskin; grep -v mmi-reskin/MmiReskin.jar $LSD > $LSD.mmireskin; sync
        if [ `wc -l < $LSD.mmireskin` -eq `expr $WAS - 1` ]; then mv $LSD.mmireskin $LSD; fi
    fi
    rm -f $LSD.mmireskin
    # end
    remember MENU 0
    rm -f $OUT
    sync
    mount -ur /mnt/app 2>/dev/null
    if [ -f $DIR/ON ] || grep mmi-reskin/MmiReskin.jar $LSD > /dev/null 2>&1; then echo "Could not turn it off."; echo MMIRESKIN_FAILED; exit 1; fi
    echo MMIRESKIN_MENU_OFF
    exit 0
}
