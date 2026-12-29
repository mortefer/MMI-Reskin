#!/bin/sh
# Takes MMI-Reskin off the unit. Over SSH: sh /mnt/app/mmi-reskin/uninstall.sh
# All in one block: the shell has read it whole before the file itself goes.
{
    . /mnt/app/mmi-reskin/common.sh
    end_program
    if [ "`context`" = $CTX ]; then screen_back; fi
    if mount -uw /mnt/app; then
        rm -rf /mnt/app/mmi-reskin
        rm -f $ESD
        sync
        mount -ur /mnt/app || echo "WARNING: /mnt/app is still writable; it is not after a restart."
    else
        echo "Could not make /mnt/app writable."
    fi
    rm -f $T.pid $T.go $T.ready $T.before $T.dmdt.* $T.out $T.log $T.busy
    if [ -d /mnt/app/mmi-reskin ] || [ -f $ESD ]; then echo "MMIRESKIN_REMOVE_FAILED"; exit 1; fi
    echo "MMIRESKIN_REMOVED"
    exit 0
}
