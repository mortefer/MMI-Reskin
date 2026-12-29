#!/bin/ksh
# Final script of the MMI-Reskin software update. The unit runs it once, on
# the RCC processor, which has very few programs: only ksh builtins, touch and
# "on" are used here. The work is done on the MMX processor by final/setup.sh.
echo FinalScript for HW ${1} on medium ${2}...

VOLUME="${2}"
if [ -z "$VOLUME" ] || [ ! -d "$VOLUME/MmiReskin" ]; then
    if [ -d /net/mmx/fs/sda0/MmiReskin ]; then
        VOLUME=/net/mmx/fs/sda0
    elif [ -d /net/mmx/fs/sdb0/MmiReskin ]; then
        VOLUME=/net/mmx/fs/sdb0
    else
        echo MmiReskin folder not found on an SD card.
        touch /tmp/SWDLScript.Result
        exit 0
    fi
fi
# The same card as the MMX sees it: /net/<node>/fs/sda0 becomes /fs/sda0.
case "$VOLUME" in
    /net/*/*) LOCAL=/${VOLUME#/net/*/} ;;
    *) LOCAL=$VOLUME ;;
esac

on -f mmx /bin/mount -uw $VOLUME
on -f mmx /bin/sh $LOCAL/MmiReskin/final/setup.sh $LOCAL
on -f mmx /bin/mount -ur $VOLUME

echo Done.
touch /tmp/SWDLScript.Result
