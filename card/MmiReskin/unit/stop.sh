#!/bin/sh
# Ends the 3D test at once and puts the old picture back. Over SSH: sh /mnt/app/mmi-reskin/stop.sh
. /mnt/app/mmi-reskin/common.sh
if [ -f $T.menu.log ]; then end_program; sleep 1; else end_program; fi      # the menu: the HMI puts its own back
if screen_back; then echo "MMIRESKIN_STOPPED"; fi
rm -f $OUT
