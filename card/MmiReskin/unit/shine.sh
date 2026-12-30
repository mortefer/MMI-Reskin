#!/bin/sh
# Reflections and flares, off or on again: at once.
. /mnt/app/mmi-reskin/common.sh
if [ "`value SHINE`" = 1 ]; then exec sh $DIR/set.sh MMIRESKIN_SHINE 0; fi
exec sh $DIR/set.sh MMIRESKIN_SHINE 1
