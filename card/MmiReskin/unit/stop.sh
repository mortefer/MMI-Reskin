#!/bin/sh
# Ends the 3D test at once and puts the old picture back. Over SSH: sh /mnt/app/mmi-reskin/stop.sh
. /mnt/app/mmi-reskin/common.sh
end_program
if screen_back; then echo "MMIRESKIN_STOPPED"; fi
rm -f $OUT
