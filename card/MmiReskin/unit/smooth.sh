#!/bin/sh
# Smooth edges of the 3D pictures, off or on again: at once.
. /mnt/app/mmi-reskin/common.sh
if [ "`value SMOOTH`" = 1 ]; then exec sh $DIR/set.sh MMIRESKIN_SMOOTH 0; fi
exec sh $DIR/set.sh MMIRESKIN_SMOOTH 1
