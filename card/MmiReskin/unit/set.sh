#!/bin/sh
# One of the user's choices: set.sh MMIRESKIN_<key> <value>. The "Add-on settings" page calls it, the green menu's
# scripts and the phone may too. The last line says how it went. The page waits 10 s at the most.
. /mnt/app/mmi-reskin/common.sh
no() { echo "$1"; exit 1; }
KEY=${1#MMIRESKIN_}
VALUE=$2
one_of() { for A in "$@"; do if [ "$A" = "$VALUE" ]; then return 0; fi; done; return 1; }
case "$KEY" in
    MENU)
        case "$VALUE" in
            1) SAYS=`sh $DIR/menu_on.sh` || no "`echo "$SAYS" | head -1`" ;;
            0) SAYS=`sh $DIR/menu_off.sh` || no "`echo "$SAYS" | head -1`" ;;
            *) no "MENU is 0 or 1" ;;
        esac
        echo "MENU is $VALUE"; exit 0 ;;
    LOOK|SHINE) one_of 0 1 || no "$KEY is 0 or 1" ;;
    CAR) one_of $CARS || no "No such car" ;;
    COLOUR) one_of $COLOURS || no "No such colour" ;;
    *) no "No such setting" ;;
esac
mount -uw /mnt/app || no "Could not write in the unit"
remember $KEY $VALUE
if [ $KEY = LOOK ]; then if [ $VALUE = 0 ]; then echo 1 > $DIR/NOLOOK; else rm -f $DIR/NOLOOK; fi; fi
read_only
[ "`value $KEY`" = "$VALUE" ] || no "Could not write in the unit"
# mmi3d looks at the file by itself, once a second.
echo "$KEY is $VALUE"
exit 0
