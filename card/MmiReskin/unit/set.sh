#!/bin/sh
# One of the user's choices: set.sh MMIRESKIN_<key> <value>. Our page "My car" calls it, the green menu's
# scripts and the phone too. The last line says how it went.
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
    LOOK|SHINE|SMOOTH|TURN) one_of 0 1 || no "$KEY is 0 or 1" ;;
    HINT) one_of 0 1 2 3 4 5 || no "HINT is 0 to 5" ;;
    CAR) one_of $CARS || no "No such car" ;;
    COLOUR) one_of $COLOURS || no "No such colour" ;;
    WHEELS) one_of $WHEELS || no "No such wheels" ;;
    VOLUME|VENT) one_of $STYLES || no "No such style" ;;
    VOLUME_SIZE|VENT_SIZE) one_of $SIZES || no "No such size" ;;
    *) no "No such setting" ;;
esac
mount -uw /mnt/app || no "Could not write in the unit"
remember $KEY $VALUE
# Who has chosen a colour needs no word about it.
if [ $KEY = COLOUR ]; then remember HINT 5; fi
if [ $KEY = LOOK ]; then if [ $VALUE = 0 ]; then echo 1 > $DIR/NOLOOK; else rm -f $DIR/NOLOOK; fi; fi
read_only
[ "`value $KEY`" = "$VALUE" ] || no "Could not write in the unit"
# mmi3d looks at the file by itself, once a second; at SMOOTH only when it starts.
echo "$KEY is $VALUE"
exit 0
