#!/bin/sh
# Installs MMI-Reskin on the unit, or removes it when a file whose name starts
# with UNINSTALL is in the MmiReskin folder on the card.
#   setup.sh <card path>
# The result goes to MmiReskin/result.txt on the card and ends in
# MMIRESKIN_INSTALLED, MMIRESKIN_REMOVED or MMIRESKIN_FAILED.
PATH=/proc/boot:/bin:/usr/bin:/usr/sbin:/sbin:/mnt/app/armle/bin:/mnt/app/armle/sbin:/mnt/app/armle/usr/bin:/mnt/app/armle/usr/sbin:$PATH
export PATH
CARD=$1
PKG=$CARD/MmiReskin
DIR=/mnt/app/mmi-reskin
ESD=/mnt/app/eso/hmi/engdefs/mmi-reskin.esd
NEED_KB=40000

# The testers' card starts the update by itself (Swdlautorun.txt). Off with that before anything else, or whatever goes
# wrong further on would start it again each time the unit sees the card. Not possible: do nothing.
if [ -f "$CARD/Swdlautorun.txt" ]; then
    mv -f "$CARD/Swdlautorun.txt" "$CARD/_Swdlautorun.txt" 2>/dev/null
    sync
    if [ -f "$CARD/Swdlautorun.txt" ]; then
        # The update has copied our green menu page already: away with it, unless an older version of ours is there.
        if [ ! -d $DIR ] && [ -f $ESD ]; then mount -uw /mnt/app; rm -f $ESD; sync; mount -ur /mnt/app; fi
        { echo "The automatic start could not be switched off (is the card write-protected?). Nothing was changed."; echo MMIRESKIN_FAILED; } > "$PKG/result.txt"
        exit 1
    fi
fi

bytes() { wc -c < "$1" | sed 's/ //g'; }

# Everything off again, by the files of this card, whatever is on the unit.
remove() {
    # The card's own copy: the one on the unit may be broken.
    sh "$PKG/unit/uninstall.sh" > "$PKG/remove.tmp" 2>&1
    cat "$PKG/remove.tmp"
    grep MMIRESKIN_REMOVED "$PKG/remove.tmp" > /dev/null
    GONE=$?
    rm -f "$PKG/remove.tmp"
    return $GONE
}

install() {
    TRAIN=`grep "Current train" /net/rcc/dev/shmem/version.txt 2>/dev/null`
    echo "$TRAIN"
    FITS=
    while read -r T; do
        case "$TRAIN" in *"$T"*) FITS=yes ;; esac
    done < "$PKG/unit/trains.txt"
    if [ -z "$FITS" ]; then echo "This test build is only for: `cat "$PKG/unit/trains.txt"`"; return 1; fi
    if [ ! -f /eso/content.kzb ] && [ ! -f /mnt/app/eso/content.kzb ]; then echo "The unit's 3D file is missing."; return 1; fi
    if [ ! -f /eso/bin/apps/dmdt ]; then echo "The unit's screen tool is missing."; return 1; fi
    # The whole package must be readable before anything is written.
    while read -r NAME SIZE; do
        if [ ! -f "$PKG/unit/$NAME" ] || [ "`bytes "$PKG/unit/$NAME"`" != "$SIZE" ]; then echo "$NAME on the card is missing or damaged."; return 1; fi
    done < "$PKG/unit/files.lst"
    FREE=`df -k /mnt/app | awk '$NF ~ /^\/mnt\/app\/?$/ { print $4; exit }'`
    echo "Free on /mnt/app: $FREE KB"
    if [ -z "$FREE" ] || [ "$FREE" -lt $NEED_KB ]; then echo "Not enough room."; return 1; fi

    if [ -f $DIR/stop.sh ]; then sh $DIR/stop.sh > /dev/null 2>&1; fi
    mount -uw /mnt/app || { echo "Could not make /mnt/app writable."; return 1; }
    rm -rf /mnt/app/mmi-reskin /mnt/app/mmi-reskin.new
    mkdir -p $DIR || { echo "Could not make $DIR."; return 1; }
    while read -r NAME SIZE; do
        if ! cp "$PKG/unit/$NAME" "$DIR/$NAME" || [ "`bytes "$DIR/$NAME"`" != "$SIZE" ]; then echo "$NAME did not arrive whole."; return 1; fi
        chmod 755 "$DIR/$NAME"
    done < "$PKG/unit/files.lst"
    # The update copied the green menu page already; not on every way in.
    if ! cp "$PKG/GEM/mmi-reskin.esd" $ESD; then echo "Could not write the green menu page."; return 1; fi
    # Every installation turns the menu on, the first one too: nobody needs the green menu for it.
    sh $DIR/menu_on.sh > "$PKG/on.tmp" 2>&1
    IS_ON=$?
    mount -uw /mnt/app
    if [ $IS_ON = 0 ]; then
        echo "The 3D menu is on from the next start of the unit. Leave it on for two minutes then."
    else
        grep -v MMIRESKIN_ "$PKG/on.tmp"
        echo "The 3D menu is off. Turn it on in the green menu."
        # In a shell of its own: these are the unit's functions, not ours. Choices of before stay.
        ( . $DIR/common.sh; remember MENU 0; tidy; if [ `value LOOK` = 0 ]; then echo 1 > $DIR/NOLOOK; fi )
    fi
    rm -f "$PKG/on.tmp"
    sync
    mount -ur /mnt/app || echo "WARNING: /mnt/app is still writable; it is not after the restart."
    return 0
}

{
    echo "MMI-Reskin `cat "$PKG/unit/version.txt"`"
    DO=install
    for F in "$PKG"/UNINSTALL* "$PKG"/uninstall*; do
        if [ -f "$F" ]; then DO=remove; fi
    done
    if [ $DO = remove ]; then
        if remove; then :; else echo MMIRESKIN_FAILED; fi
    elif install; then
        echo MMIRESKIN_INSTALLED
    else
        echo "Nothing stays on the unit."
        remove
        echo MMIRESKIN_FAILED
    fi
} > "$PKG/result.txt" 2>&1
sync
