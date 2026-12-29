#!/bin/sh
# Asked by the interface's start file each time: load our jar? 0 = yes. Missing or broken, this says no as well.
# The first start is a trial: TRY goes before the jar is loaded, and menu.sh writes GOOD once the interface has
# run for a minute with it. Without GOOD the next start is the stock one again, by itself.
PATH=/proc/boot:/bin:/usr/bin:/usr/sbin:/sbin:/mnt/app/armle/bin:/mnt/app/armle/sbin:/mnt/app/armle/usr/bin:/mnt/app/armle/usr/sbin:$PATH
export PATH
DIR=/mnt/app/mmi-reskin
[ -f $DIR/ON ] && [ -s $DIR/MmiReskin.jar ] && [ -s $DIR/menu.sh ] || exit 1
if [ -f $DIR/GOOD ]; then exit 0; fi
[ -f $DIR/TRY ] || exit 1
mount -uw /mnt/app
rm -f $DIR/TRY
sync
mount -ur /mnt/app
if [ -f $DIR/TRY ]; then exit 1; fi
exit 0
