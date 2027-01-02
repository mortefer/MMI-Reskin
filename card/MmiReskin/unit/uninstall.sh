#!/bin/sh
# Takes MMI-Reskin off the unit. Over SSH: sh /mnt/app/mmi-reskin/uninstall.sh
# All in one block: the shell has read it whole before the file itself goes.
# It needs none of the other files, so it also clears away a broken copy.
# It goes on from a copy in /tmp: while its own file is open on /mnt/app, that
# cannot be made read-only again.
if [ "$1" != away ] && cp "$0" /tmp/mmi-reskin.uninstall 2>/dev/null; then exec sh /tmp/mmi-reskin.uninstall away; fi
{
    PATH=/proc/boot:/bin:/usr/bin:/usr/sbin:/sbin:/mnt/app/armle/bin:/mnt/app/armle/sbin:/mnt/app/armle/usr/bin:/mnt/app/armle/usr/sbin:$PATH
    export PATH
    # In a shell of its own: whatever is wrong with it, the rest here goes on.
    if [ -f /mnt/app/mmi-reskin/stop.sh ]; then sh /mnt/app/mmi-reskin/stop.sh; fi
    slay -f mmi3d > /dev/null 2>&1
    LSD=/mnt/app/eso/hmi/lsd/lsd.sh
    mount -uw /mnt/app || echo "Could not make /mnt/app writable."
    # First the line, then the files it names.
    # lsd-off: the interface starts without our line. The same in menu_off.sh
    if grep mmi-reskin/MmiReskin.jar $LSD > /dev/null 2>&1; then
        WAS=`wc -l < $LSD`
        cp -p $LSD $LSD.mmireskin; grep -v mmi-reskin/MmiReskin.jar $LSD > $LSD.mmireskin; sync
        if [ `wc -l < $LSD.mmireskin` -eq `expr $WAS - 1` ]; then mv $LSD.mmireskin $LSD; fi
    fi
    rm -f $LSD.mmireskin
    rm -rf /mnt/app/mmi-reskin /mnt/app/mmi-reskin.new
    rm -f /mnt/app/eso/hmi/engdefs/mmi-reskin.esd /mnt/app/mmi-reskin.conf /mnt/app/mmi-reskin.conf.new
    rm -f /mnt/app/eso/hmi/lsd/mibsettings/apps/mmi-reskin.msd /mnt/app/eso/hmi/lsd/mibsettings/apps/mmi-reskin.idx
    sync
    mount -ur /mnt/app || echo "WARNING: /mnt/app is still writable; it is not after a restart."
    rm -f /tmp/mmi-reskin.* /tmp/mmireskin.conf /tmp/mmireskin.conf.new /tmp/mmireskin.saving
    for F in /mnt/app/mmi-reskin /mnt/app/mmi-reskin.new /mnt/app/eso/hmi/engdefs/mmi-reskin.esd /mnt/app/mmi-reskin.conf /mnt/app/eso/hmi/lsd/mibsettings/apps/mmi-reskin.msd; do
        if [ -e $F ]; then echo "Still there: $F"; echo MMIRESKIN_REMOVE_FAILED; exit 1; fi
    done
    if grep mmi-reskin/MmiReskin.jar $LSD > /dev/null 2>&1; then echo "Still in $LSD: our line"; echo MMIRESKIN_REMOVE_FAILED; exit 1; fi
    echo MMIRESKIN_REMOVED
    exit 0
}
