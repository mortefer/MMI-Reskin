#!/bin/sh
# The new look of the lists, off or on again. The 3D menu stays as it is. From the next start of the unit.
. /mnt/app/mmi-reskin/common.sh
mount -uw /mnt/app || { echo "Could not make /mnt/app writable."; echo MMIRESKIN_FAILED; exit 1; }
if [ -f $DIR/NOLOOK ]; then rm -f $DIR/NOLOOK; SAY=MMIRESKIN_LOOK_NEW; else echo 1 > $DIR/NOLOOK; SAY=MMIRESKIN_LOOK_STOCK; fi
sync
mount -ur /mnt/app 2>/dev/null
echo "Restart the unit."
echo $SAY
