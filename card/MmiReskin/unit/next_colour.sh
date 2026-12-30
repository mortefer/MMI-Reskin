#!/bin/sh
# For the green menu, which cannot ask: the next one in the list, and round.
. /mnt/app/mmi-reskin/common.sh
NOW=`value COLOUR`; NEXT=; FIRST=; FOUND=
for A in $COLOURS; do
    if [ -z "$FIRST" ]; then FIRST=$A; fi
    if [ -n "$FOUND" ] && [ -z "$NEXT" ]; then NEXT=$A; fi
    if [ "$A" = "$NOW" ]; then FOUND=yes; fi
done
exec sh $DIR/set.sh MMIRESKIN_COLOUR ${NEXT:-$FIRST}
