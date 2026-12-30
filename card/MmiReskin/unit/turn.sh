#!/bin/sh
# Which way the rings turn with the knob: 0 with the hand, 1 the other way round. At once.
. /mnt/app/mmi-reskin/common.sh
if [ "`value TURN`" = 1 ]; then exec sh $DIR/set.sh MMIRESKIN_TURN 0; fi
exec sh $DIR/set.sh MMIRESKIN_TURN 1
