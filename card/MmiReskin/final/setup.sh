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
NEED_KB=5000

bytes() { wc -c < "$1" | sed 's/ //g'; }

# Everything off again, by the files of this card, whatever is on the unit.
remove() {
    [ -n "$CARD" ] || return 1
    if [ -f $DIR/stop.sh ]; then sh $DIR/stop.sh > /dev/null 2>&1; fi
    mount -uw /mnt/app || { echo "Could not make /mnt/app writable."; return 1; }
    rm -rf /mnt/app/mmi-reskin
    rm -f $ESD
    sync
    mount -ur /mnt/app || echo "WARNING: /mnt/app is still writable; it is not after the restart."
    [ ! -d $DIR ] && [ ! -f $ESD ]
}

install() {
    TRAIN=`grep "Current train" /net/rcc/dev/shmem/version.txt 2>/dev/null`
    echo "$TRAIN"
    case "$TRAIN" in
        *MHI2_ER_AU57x_K3663*) ;;
        *) echo "This test build is for MHI2_ER_AU57x_K3663 only."; return 1 ;;
    esac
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
    rm -rf /mnt/app/mmi-reskin
    mkdir -p $DIR || { echo "Could not make $DIR."; return 1; }
    while read -r NAME SIZE; do
        if ! cp "$PKG/unit/$NAME" "$DIR/$NAME" || [ "`bytes "$DIR/$NAME"`" != "$SIZE" ]; then echo "$NAME did not arrive whole."; return 1; fi
        chmod 755 "$DIR/$NAME"
    done < "$PKG/unit/files.lst"
    # The update copied the green menu page already; not on every way in.
    if ! cp "$PKG/GEM/mmi-reskin.esd" $ESD; then echo "Could not write the green menu page."; return 1; fi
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
        if remove; then echo MMIRESKIN_REMOVED; else echo MMIRESKIN_FAILED; fi
    elif install; then
        echo MMIRESKIN_INSTALLED
    else
        echo "Nothing stays on the unit."
        remove
        echo MMIRESKIN_FAILED
    fi
} > "$PKG/result.txt" 2>&1
sync
