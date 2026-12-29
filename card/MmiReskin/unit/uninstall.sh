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
    mount -uw /mnt/app || echo "Could not make /mnt/app writable."
    rm -rf /mnt/app/mmi-reskin /mnt/app/mmi-reskin.new
    rm -f /mnt/app/eso/hmi/engdefs/mmi-reskin.esd
    sync
    mount -ur /mnt/app || echo "WARNING: /mnt/app is still writable; it is not after a restart."
    rm -f /tmp/mmi-reskin.*
    for F in /mnt/app/mmi-reskin /mnt/app/mmi-reskin.new /mnt/app/eso/hmi/engdefs/mmi-reskin.esd; do
        if [ -e $F ]; then echo "Still there: $F"; echo MMIRESKIN_REMOVE_FAILED; exit 1; fi
    done
    echo MMIRESKIN_REMOVED
    exit 0
}
