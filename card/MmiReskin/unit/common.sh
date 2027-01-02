# Shared by the other scripts. Unit shell: pdksh 5.2.14, few commands, no folders in /tmp.
PATH=/proc/boot:/bin:/usr/bin:/usr/sbin:/sbin:/mnt/app/armle/bin:/mnt/app/armle/sbin:/mnt/app/armle/usr/bin:/mnt/app/armle/usr/sbin:$PATH
export PATH
DIR=/mnt/app/mmi-reskin
ESD=/mnt/app/eso/hmi/engdefs/mmi-reskin.esd
T=/tmp/mmi-reskin
OUT=$T.dmdt.$$      # each script its own, they can run at the same time
CTX=99      # a screen setup no part of the unit uses
WIN=5       # our window; mmi3d has the same number

# dmdt <arguments>: the unit's own screen tool, at most 8 s. What it says goes to $OUT.
dmdt() {
    (
        cd /eso || exit 1
        LD_LIBRARY_PATH=/eso/lib:/lib:/usr/lib; IPL_CONFIG_DIR=/etc/eso/production
        LD_PRELOAD=$DIR/libflush.so
        export LD_LIBRARY_PATH IPL_CONFIG_DIR LD_PRELOAD
        exec ./bin/apps/dmdt "$@"
    ) < /dev/null > $OUT 2>&1 &
    DP=$!; DN=0
    while kill -0 $DP 2>/dev/null; do
        if [ $DN -ge 40 ]; then kill -9 $DP 2>/dev/null; echo "dmdt $1 did not answer"; break; fi
        sleep 0.2 2>/dev/null || sleep 1
        DN=`expr $DN + 1`
    done
    wait $DP 2>/dev/null
}

# The setup now on the centre screen, or nothing.
context() {
    dmdt gs
    awk '/^display /{ n++ } n == 1 && /context id:/ { sub(/.*context id: */, ""); sub(/[^-0-9].*/, ""); print; exit }' $OUT
}

# Puts the picture back that was there before. Only if ours is still on the
# screen: the reversing camera or a call may have taken it meanwhile.
screen_back() {
    NOW=`context`
    if [ -n "$NOW" ] && [ "$NOW" != $CTX ]; then return 0; fi
    dmdt sb 0
    NOW=`context`
    if [ "$NOW" = $CTX ] && [ -s $T.before ]; then dmdt sc 0 "`cat $T.before`"; NOW=`context`; fi
    if [ "$NOW" = $CTX ]; then echo "the test is still on the screen: restart the MMI"; return 1; fi
    return 0
}

# running: is our program running? Its number is in $T.pid.
running() {
    [ -s $T.pid ] || return 1
    PID=`cat $T.pid`
    kill -0 "$PID" 2>/dev/null || return 1
    # Another program may have got the number since.
    case "`pidin -p "$PID" ar 2>/dev/null | grep -v grep | grep "$PID"`" in ""|*mmi3d*) return 0 ;; esac
    return 1
}

end_program() {
    rm -f $T.keep       # first: menu.sh starts no new try from here on
    if running; then
        kill -15 "$PID" 2>/dev/null
        EN=0
        while running && [ $EN -lt 4 ]; do sleep 1; EN=`expr $EN + 1`; done
        if running; then kill -9 "$PID" 2>/dev/null; fi
    fi
    rm -f $T.pid $T.go $T.ready
}

# ---- the user's choices: one file KEY=VALUE beside our folder, so that installing again keeps them ----
CONF=/mnt/app/mmi-reskin.conf
CARS="auto a6 s6 a6avant s6avant rs6avant a6allroad a7 s7 rs7"
COLOURS="silver white black grey blue red brown green"
WHEELS="auto a6 s6 rs6 rs7"

# value <key>, with what counts when it was never chosen
value() {
    V=
    if [ -f $CONF ]; then V=`sed -n "s/^MMIRESKIN_$1=//p" $CONF | tail -1`; fi
    if [ -z "$V" ]; then case $1 in CAR|WHEELS) V=auto ;; COLOUR) V=silver ;; MENU|SMOOTH|TURN|HINT) V=0 ;; *) V=1 ;; esac; fi
    echo $V
}
# HINT: at so many starts the main menu has said where the colour is chosen; 5: never again
# remember [<key> <value>]: writes all of them; /mnt/app must be writable
remember() {
    for K in MENU LOOK CAR COLOUR SHINE SMOOTH TURN HINT WHEELS; do
        if [ "$K" = "$1" ]; then echo "MMIRESKIN_$K=$2"; else echo "MMIRESKIN_$K=`value $K`"; fi
    done > $CONF.new
    if [ `wc -l < $CONF.new` = 9 ]; then
        mv $CONF.new $CONF
        # The 3D program reads a copy in /tmp: flash may be slow, and it reads its settings once a second. Keep it in step; if the copy cannot be made, it reads the flash again.
        if cp $CONF /tmp/mmireskin.conf.new 2>/dev/null; then
            mv /tmp/mmireskin.conf.new /tmp/mmireskin.conf 2>/dev/null || rm -f /tmp/mmireskin.conf
        else
            rm -f /tmp/mmireskin.conf
        fi
    else
        rm -f $CONF.new; return 1
    fi
}
# 0.25 put two files of ours among the pages of another package, "Add-on settings": away with them; /mnt/app must be writable.
tidy() { rm -f /mnt/app/eso/hmi/lsd/mibsettings/apps/mmi-reskin.msd /mnt/app/eso/hmi/lsd/mibsettings/apps/mmi-reskin.idx; }
# /mnt/app read-only again
read_only() { sync; mount -ur /mnt/app 2>/dev/null; }

# What our programs wrote, where it outlasts a restart: /tmp does not. now.txt is this run, last.txt the one before,
# last2.txt and last3.txt those before that (menu.sh).
# Written only when there is something new.
keep_logs() {
    [ -f $DIR/ON ] || return 0
    { echo "MMI-Reskin `cat $DIR/version.txt`"; for F in menu.log java.log; do echo "---- $F"; tail -150 $T.$F; done; } > $T.save 2>&1
    if [ -f $DIR/now.txt ] && [ "`cat $T.save`" = "`cat $DIR/now.txt`" ]; then rm -f $T.save; return 0; fi
    # The 3D program's log says if a stall happened while logs were saved. A stale timestamp is ignored there.
    echo saving > /tmp/mmireskin.saving 2>/dev/null
    # Writable already: somebody is installing. Then it is not ours to make read-only.
    KW=0
    # Not with ":": where that cannot write, the unit's shell leaves the function without a word (0.35 in the car).
    if ! { echo > $DIR/now.new; } 2>/dev/null; then KW=1; mount -uw /mnt/app; fi
    if cp $T.save $DIR/now.new 2>/dev/null; then mv $DIR/now.new $DIR/now.txt; fi
    if [ $KW = 1 ]; then read_only; else sync; fi
    rm -f $T.save
}

# to_card <file> <name>: a copy as MmiReskin/results/<name><number>.txt on the card or a USB stick; says where, or fails without one
to_card() {
    for C in /fs/sda0 /fs/sdb0 /fs/usb0_0 /fs/usb1_0; do
        if [ -d $C/MmiReskin ]; then
            # Only a card that is read-only is changed, and put back: others may be writing to it.
            RO=0
            if ! mkdir -p $C/MmiReskin/results 2>/dev/null || ! echo > $C/MmiReskin/results/last 2>/dev/null; then RO=1; mount -uw $C 2>/dev/null; mkdir -p $C/MmiReskin/results; fi
            rm -f $C/MmiReskin/results/last
            N=1
            while [ -f $C/MmiReskin/results/$2$N.txt ]; do N=`expr $N + 1`; done
            cp "$1" $C/MmiReskin/results/$2$N.txt && sync
            SAVED=$?
            if [ $RO = 1 ]; then mount -ur $C 2>/dev/null; fi
            if [ $SAVED = 0 ]; then echo "MmiReskin/results/$2$N.txt"; fi
            return $SAVED
        fi
    done
    return 1
}
