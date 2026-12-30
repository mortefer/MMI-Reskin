#!/bin/sh
# The new look of the lists, off or on again. The 3D menu stays as it is. From the next start of the unit.
. /mnt/app/mmi-reskin/common.sh
if [ -f $DIR/NOLOOK ]; then WANT=1; SAY=MMIRESKIN_LOOK_NEW; else WANT=0; SAY=MMIRESKIN_LOOK_STOCK; fi
if sh $DIR/set.sh MMIRESKIN_LOOK $WANT; then echo "Restart the unit."; echo $SAY; exit 0; fi
echo MMIRESKIN_FAILED
exit 1
