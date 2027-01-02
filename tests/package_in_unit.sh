# Run by tests/package.sh inside the stand-in unit, never by itself.
if [ ! -d /simtools ] || [ ! -d /t/card ]; then echo "only inside the stand-in unit"; exit 1; fi
PART=$1
F=0
ok() { if [ "$2" = "$3" ]; then echo "ok    $1"; else echo "FAIL  $1: want [$2] got [$3]"; F=`expr $F + 1`; fi; }
C=/fs/sda0
K=$C/MmiReskin
D=/mnt/app/mmi-reskin
T=/tmp/mmi-reskin

# ---- the unit ----
mkdir -p /net/mmx.mibhigh.net /net/mmx /net/rcc/dev/shmem /mnt/app/eso/hmi/engdefs /mnt/app/eso/bin/apps /mnt/app/eso/lib/gal_dualscreen /mnt/app/root /fs
ln -s /fs /net/mmx.mibhigh.net/fs
ln -s /fs /net/mmx/fs
[ -e /eso ] || ln -s /mnt/app/eso /eso
echo x > /eso/content.kzb
mkdir -p /mnt/app/root/lib-target; echo x > /mnt/app/root/lib-target/libcgdrv.so      # the shader compiler
echo player > /eso/lib/gal_dualscreen/stream-player
echo page > /eso/hmi/engdefs/cluster-map.esd
echo key > /mnt/app/root/keys
# The interface's start file in short, with ClusterMap's line in it.
L=/mnt/app/eso/hmi/lsd/lsd.sh; mkdir -p /mnt/app/eso/hmi/lsd
cat > $L <<'LSD'
#!/bin/sh
LSD_DIR=/eso/hmi/lsd
VMOPTIONS="$VMOPTIONS -Dhwg.font.path=/eso/hmi/fonts"
VMOPTIONS="$VMOPTIONS -Dsop1p=true"
BOOTCLASSPATH="$BOOTCLASSPATH:/eso/hmi/lsd/jars/ClusterMapStart.jar"
BOOTCLASSPATH="$BOOTCLASSPATH:$LSD_DIR/lsd.jxe"
on -p 12 /ifs/jre/bin/j9 $VMOPTIONS -Xbootclasspath:$BOOTCLASSPATH -jxe:$LSD_DIR/lsd.jxe &
LSD
chmod 754 $L
mkdir -p /ifs/jre/bin; { echo '#!/bin/sh'; echo 'echo "$*" > /tmp/j9'; } > /ifs/jre/bin/j9; chmod 755 /ifs/jre/bin/j9
# One start of the interface: did it load our jar?
start() { rm -f /tmp/j9; sh $L > /dev/null 2>&1; N=0; while [ ! -s /tmp/j9 ] && [ $N -lt 100 ]; do sleep 1; N=`expr $N + 1`; done; case "`cat /tmp/j9`" in *ClusterMapStart.jar:/mnt/app/mmi-reskin/MmiReskin.jar:/eso/hmi/lsd/lsd.jxe*) echo ours ;; *ClusterMapStart.jar:/eso/hmi/lsd/lsd.jxe*) echo stock ;; *) echo BROKEN ;; esac; }
good() { N=0; while [ ! -f $D/GOOD ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done; if [ -f $D/GOOD ]; then echo good; fi; }
cp /bin/sleep /simtools/sleep.real
rm -f /bin/sleep /bin/on /bin/mount /bin/pidin /bin/df
cat > /bin/sleep <<'FAKE'
#!/bin/sh
exec /simtools/sleep.real 0.05
FAKE
cat > /bin/on <<'FAKE'
#!/bin/sh
shift 2; exec "$@"
FAKE
cat > /bin/mount <<'FAKE'
#!/bin/sh
echo "$*" >> /tmp/mounts
# /tmp/readonly names a file that can be written only while /mnt/app is writable, as in the car: else a link to nowhere
if [ -f /tmp/readonly ]; then case "$*" in "-uw /mnt/app") rm -f "`cat /tmp/readonly`" ;; "-ur /mnt/app") ln -s /not/there "`cat /tmp/readonly`" 2>/dev/null ;; esac; fi
[ ! -f /tmp/mount_fails ] || [ "$2" != /mnt/app ]
FAKE
cat > /bin/pidin <<'FAKE'
#!/bin/sh
echo "pid"
echo "  $2 `/simtools/tr '\000' ' ' < /proc/$2/cmdline 2>/dev/null`"
FAKE
cat > /bin/df <<'FAKE'
#!/bin/sh
echo "/dev/mnand0t177 1404880 912191 `cat /tmp/free 2>/dev/null || echo 492689` 65% /mnt/app/"
echo "/mnt/app/eso/lib/ic 25584 25584 0 100% /mnt/app/eso/lib"
FAKE
cat > /eso/bin/apps/dmdt <<'FAKE'
#!/bin/sh
W=`cat /tmp/dmdt_how 2>/dev/null`
if [ "$W" = hang ]; then while :; do sleep 1; done; fi
echo "$*" >> /tmp/dmdt_calls
case "$1 $W" in
"gs mute") ;;
gs*) echo "displaymanager reports:"; echo "display 0:"; echo "	size: 800 x 480"; echo "	context id: `cat /tmp/ctx`"; echo "display 1:"; echo "	size: 0 x 0"; echo "	context id: 73" ;;
sc*) cp /tmp/ctx /tmp/prev; echo $3 > /tmp/ctx ;;
"sb stuck") ;;
sb*) cp /tmp/prev /tmp/ctx ;;
esac
FAKE
chmod 755 /bin/sleep /bin/on /bin/mount /bin/pidin /bin/df /eso/bin/apps/dmdt

# The fake 3D program is a shell script, the real one is not: this shell, asked to stop before it has set its trap,
# sends the signal on to its whole group, which ended the test itself now and then (exit 143). So it gets a group of its own.
cat > /tmp/start3d <<'FAKE'
#!/usr/bin/perl
setpgrp(0, 0); exec {"/bin/sh"} "mmi3d", "/t/fake3d", @ARGV;
FAKE

# ---- helpers ----
train() { echo "Current train = 'MHI2_${2:-ER}_AU57x_${1}_1'" > /net/rcc/dev/shmem/version.txt; }
tree() { for f in `find /mnt/app`; do if [ -f $f ]; then echo "$f `/simtools/md5sum < $f`"; else echo $f; fi; done | /simtools/sort; }
CARD=/t/card
card() { rm -rf /fs/sda0; cp -R $CARD /fs/sda0; }
# As the unit does it: the green menu page first, then the final script.
upd() { cp $K/GEM/mmi-reskin.esd /eso/hmi/engdefs/; : > /tmp/mounts; /bin/ksh $K/final/finalScript.sh FM2 /net/mmx.mibhigh.net/fs/sda0 > /tmp/fin 2>&1; tail -1 $K/result.txt; }
# Installed, and the menu turned off again: most parts begin there. Installing turns it on.
inst() { train K3663; card; upd > /dev/null; sh $D/menu_off.sh > /dev/null; cp /tmp/start3d $D/mmi3d; chmod 755 $D/mmi3d; echo 76 > /tmp/ctx; echo ok > /tmp/how; rm -f /tmp/dmdt_how; }
over() { N=0; while [ -f $T.busy ] && [ $N -lt 400 ]; do sleep 1; N=`expr $N + 1`; done; if [ -f $T.busy ]; then echo "FAIL  the run did not end"; F=`expr $F + 1`; fi; }
shown() { rm -f /tmp/shown; sh $D/run.sh > /dev/null; N=0; while [ ! -s /tmp/shown ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done; }
go() { sh $D/run.sh > /dev/null; over; }
left() { ls /tmp | grep "^mmi-reskin" | grep -v "log$" | wc -l | sed 's/ //g'; }
programs() { N=0; for p in /proc/[0-9]*; do case "`/simtools/tr '\000' ' ' < $p/cmdline 2>/dev/null`" in *mmi3d*) N=`expr $N + 1` ;; esac; done; echo $N; }
train K3663
tree > /tmp/stock
same() { tree > /tmp/now; ok "$1: unit byte for byte as before" "`cat /tmp/stock`" "`cat /tmp/now`"; }

case $PART in
install)
    card; ok "install" MMIRESKIN_INSTALLED "`upd`"; ok "/mnt/app read-only again" "-ur /mnt/app" "`grep /mnt/app /tmp/mounts | tail -1`"
    ok "files on the unit" "`wc -l < $K/unit/files.lst`" "`ls $D | grep -v '^ON$\|^TRY$\|^fonts$' | wc -l`"
    ok "everything else untouched" "`grep -v lsd.sh /tmp/stock`" "`tree | grep -v 'mmi-reskin\|lsd.sh'`"
    ok "the menu is on, by one line in the start file" "1 1 `grep lsd.sh /tmp/stock | sed 's/^[^ ]* //'`" "`sed -n 's/^MMIRESKIN_MENU=//p' /mnt/app/mmi-reskin.conf` `grep -c MmiReskin.jar $L` `grep -v MmiReskin.jar $L | /simtools/md5sum`"
    ok "it says so" 1 "`grep -c 'The 3D menu is on' $K/result.txt`"; ok "nothing of it left on the card" 0 "`ls $K | grep -c tmp`"
    tree > /tmp/one; ok "install again" MMIRESKIN_INSTALLED "`upd`"; tree > /tmp/two; ok "the same after it" "`cat /tmp/one`" "`cat /tmp/two`"; ok "the first start is a trial" "ours stock" "`start` `start`"
    sh $D/menu_off.sh > /dev/null; ok "turned off, then installed: on again" "MMIRESKIN_INSTALLED ours" "`upd` `start`"
    : > $K/UNINSTALL.txt; ok "uninstall with the card" MMIRESKIN_REMOVED "`upd`"; same "after it"
    ok "uninstall when nothing is there" MMIRESKIN_REMOVED "`upd`"; same "after it"
    card; train K1006 CN; ok "other train refused" MMIRESKIN_FAILED "`upd`"; same "after it"
    ok "both packages take the same trains" "12 `cat /t/others/MmiReskin/unit/trains.txt`" "`grep -c . /t/card/MmiReskin/unit/trains.txt` `cat /t/card/MmiReskin/unit/trains.txt`"
    for t in "P3634 ER" "K3341 US" "K2589 ER" "K2570 ER" "K3324 US"; do train $t; card; ok "$t: installs with the logos too" MMIRESKIN_INSTALLED "`upd`"; sh $D/uninstall.sh > /dev/null; same "$t"; done
    train K3663; card; head -c 1000 /t/card/MmiReskin/unit/mmi3d > $K/unit/mmi3d; ok "damaged card refused" MMIRESKIN_FAILED "`upd`"; same "after it"
    card; rm $K/unit/menu_on.sh; ok "a file missing on the card: refused, and named" "MMIRESKIN_FAILED 1" "`upd` `grep -c '^menu_on.sh is missing' $K/result.txt`"; same "after it"
    card; : > $K/unit/files.lst; ok "no list of files: refused" MMIRESKIN_FAILED "`upd`"; same "after it"
    # Few programs however many files: one car was too slow for some of them for each file, and the update cut it off in the middle.
    cp /bin/cp /simtools/cp.real
    rm -f /bin/cp; { echo '#!/bin/sh'; echo 'echo x >> /tmp/copies'; echo 'if [ -f /tmp/cut ] && [ $# -gt 100 ]; then /simtools/cp.real $1 $2 $3 /mnt/app/mmi-reskin/; for p in /proc/[0-9]*; do case "`/simtools/tr "\000" " " < $p/cmdline 2>/dev/null`" in *final/setup.sh*) kill -9 ${p#/proc/} ;; esac; done; exit 1; fi'; echo 'exec /simtools/cp.real "$@"'; } > /bin/cp; chmod 755 /bin/cp
    card; echo old > $K/unit/old.png; rm -f /tmp/copies; ok "installs in a few steps" "MMIRESKIN_INSTALLED few" "`upd` `[ \`wc -l < /tmp/copies\` -lt 20 ] && echo few`"; ok "a file that is not in the list stays on the card" no "`[ -f $D/old.png ] && echo yes || echo no`"
    sh $D/uninstall.sh > /dev/null; same "after it"
    card; echo MMIRESKIN_INSTALLED > $K/result.txt; : > /tmp/cut; upd > /dev/null; ok "cut off in the middle: the card says so, and no result of before" "1 0" "`grep -c 'it was cut off' $K/result.txt` `grep -c '^MMIRESKIN_' $K/result.txt`"; ok "Audi's menu then" "3 stock" "`echo \`ls $D | wc -l\`` `start`"
    rm /tmp/cut; ok "once more: installed" "MMIRESKIN_INSTALLED ours" "`upd` `start`"; : > $K/UNINSTALL; ok "and off again" MMIRESKIN_REMOVED "`upd`"; same "after it"
    rm -f /bin/cp; /simtools/cp.real /simtools/cp.real /bin/cp; chmod 755 /bin/cp; rm -f /tmp/copies
    card; echo 900 > /tmp/free; ok "no room: refused" MMIRESKIN_FAILED "`upd`"; rm /tmp/free; same "after it"
    ;;
run)
    inst; tree > /tmp/one; sh $D/run.sh > /tmp/say; ok "returns at once" 0 $?; ok "second start refused" "The test is running already." "`sh $D/run.sh`"; over
    ok "our setup was on the screen" 99 "`cat /tmp/shown`"; ok "size and 3D file" "800 480 0 /eso/content.kzb" "`cat /tmp/args`"; ok "picture back" 76 "`cat /tmp/ctx`"
    ok "the shader compiler can be found" yes "`cat /tmp/compiler`"
    ok "result" DONE "`sh $D/result.sh | tail -1`"; ok "result on the card" DONE "`tail -1 $K/results/test1.txt`"; ok "nothing left in /tmp" 0 "`left`"
    tree > /tmp/two; ok "a run writes nothing on the unit" "`cat /tmp/one`" "`cat /tmp/two`"
    sh $D/run_smooth.sh > /dev/null; over; ok "smooth edges" "800 480 1 /eso/content.kzb" "`cat /tmp/args`"; ok "second result on the card" DONE "`tail -1 $K/results/test2.txt`"
    rm -rf /fs/sda0; go; ok "without the card" "DONE 76" "`sh $D/result.sh | tail -1` `cat /tmp/ctx`"
    ;;
trouble)
    inst
    for h in crash late hang; do echo $h > /tmp/how; go; ok "$h: picture back, nothing left" "76 0 0" "`cat /tmp/ctx` `left` `programs`"; done
    echo camera > /tmp/how; go; ok "reversing camera is left alone" 17 "`cat /tmp/ctx`"; echo 76 > /tmp/ctx
    echo ok > /tmp/how; echo stuck > /tmp/dmdt_how; go; ok "going back fails: by its number" 76 "`cat /tmp/ctx`"
    echo mute > /tmp/dmdt_how; rm -f /tmp/args; go; ok "screen tool silent: not started" "no FAILED" "`[ -f /tmp/args ] && echo yes || echo no` `sh $D/result.sh | tail -1`"
    echo hang > /tmp/dmdt_how; go; ok "screen tool hangs: not started" "no 0" "`[ -f /tmp/args ] && echo yes || echo no` `left`"
    ;;
ssh)
    inst; shown; ok "stop while it runs" MMIRESKIN_STOPPED "`sh $D/stop.sh`"; ok "picture back" 76 "`cat /tmp/ctx`"; over; ok "still back, nothing left" "76 0 0" "`cat /tmp/ctx` `left` `programs`"; ok "it was asked, not killed" STOPPED "`sh $D/result.sh | tail -1`"
    echo hang > /tmp/how; shown; ok "stop a hanging one" MMIRESKIN_STOPPED "`sh $D/stop.sh`"; over; ok "picture back" "76 0" "`cat /tmp/ctx` `programs`"
    shown; ok "uninstall over SSH while it hangs" MMIRESKIN_REMOVED "`sh $D/uninstall.sh | tail -1`"; ok "picture back" 76 "`cat /tmp/ctx`"
    N=0; while [ $N -lt 60 ]; do sleep 1; N=`expr $N + 1`; done; same "after it"; ok "nothing left in /tmp" 0 "`ls /tmp | grep -c '^mmi-reskin'`"
    inst; : > /tmp/mount_fails; cp $D/uninstall.sh /tmp/u.sh; ok "unit cannot be written: it says so" 1 "`sh $D/uninstall.sh | grep -c "Could not make"`"; rm /tmp/mount_fails; inst
    ok "uninstall over SSH" MMIRESKIN_REMOVED "`sh $D/uninstall.sh | tail -1`"; same "after it"
    ;;
menu)
    inst; ok "installed and turned off: the start file as before" "`cat /tmp/stock | grep lsd.sh`" "`tree | grep lsd.sh`"; tree > /tmp/in
    ok "turned on" MMIRESKIN_MENU_ON "`sh $D/menu_on.sh | tail -1`"
    ok "one line, right before the interface" 1 "`grep -B 1 '^BOOTCLASSPATH.*lsd.jxe' $L | head -1 | grep -c '^if /bin/sh .*MmiReskin.jar"; case .* esac; fi$'`"
    ok "nothing else in it changed" "" "`grep -v MmiReskin $L > /tmp/a; sed 1,1d $L > /dev/null; /simtools/md5sum < /tmp/a > /tmp/b; grep "lsd.sh \`cat /tmp/b\`" /tmp/stock > /dev/null || echo differs`"
    ok "its rights stayed" "-rwxr-xr--" "`ls -l $L | awk '{ print $1 }'`"; ok "/mnt/app read-only again" "-ur /mnt/app" "`tail -1 /tmp/mounts`"
    tree > /tmp/one; sh $D/menu_on.sh > /dev/null; tree > /tmp/two; ok "turned on twice: the same" "`cat /tmp/one`" "`cat /tmp/two`"
    ok "first start: the trial" ours "`start`"; ok "our fonts are named after Audi's" 1 "`grep -c 'font.path=/eso/hmi/fonts .*-Dhwg.font.path=/eso/hmi/fonts:/mnt/app/mmi-reskin/fonts -X' /tmp/j9`"; ok "only the two fonts there" "MMIReskin.ttf MMIReskinBold.ttf" "`echo \`ls $D/fonts\``"; ok "it did not last: the next start is the stock one" "stock stock" "`start` `start`"; ok "then without our fonts" 0 "`grep -c mmi-reskin /tmp/j9`"
    ok "the look alone, off and on" "MMIRESKIN_LOOK_STOCK yes MMIRESKIN_LOOK_NEW no" "`sh $D/look.sh | tail -1` `[ -f $D/NOLOOK ] && echo yes` `sh $D/look.sh | tail -1` `[ -f $D/NOLOOK ] || echo no`"; ok "/mnt/app read-only after it" "-ur /mnt/app" "`tail -1 /tmp/mounts`"
    ok "turned on again" "MMIRESKIN_MENU_ON ours" "`sh $D/menu_on.sh | tail -1` `start`"
    : > /tmp/dmdt_calls; sh $D/menu.sh & N=0; while [ ! -f $T.alive ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done
    ok "the program runs" "live 800 480 1 /eso/content.kzb" "`cat /tmp/args`"; ok "its place in the setup" 1 "`grep -c '^dc 99 16 5 41$' /tmp/dmdt_calls`"; ok "the screen itself is not touched" 0 "`grep -c '^s[cb]' /tmp/dmdt_calls`"
    ok "it lasted: good from now on" "good ours ours ours ours" "`good` `start` `start` `start` `start`"; ok "/mnt/app read-only after it" "-ur /mnt/app" "`tail -1 /tmp/mounts`"
    for b in 'if ((( "' ''; do cp $D/boot.sh /tmp/keep; echo "$b" > $D/boot.sh; [ -n "$b" ] || rm $D/boot.sh; ok "boot.sh broken or missing: stock" stock "`start`"; cp /tmp/keep $D/boot.sh; done
    mv $D /mnt/app/gone; ok "our folder gone: stock" stock "`start`"; mv /mnt/app/gone $D
    sh $D/menu.sh; ok "never two" 1 "`programs`"; ok "the speed test waits" "The 3D menu itself is on. Turn it off first." "`sh $D/run.sh`"
    ok "installed again: stays on" "MMIRESKIN_INSTALLED on" "`upd` `[ -f $D/ON ] && grep -q MmiReskin $L && echo on`"; ok "a new version has its own trial" "ours stock ours" "`start` `start` `sh $D/menu_on.sh > /dev/null; start`"; cp /tmp/start3d $D/mmi3d
    sh $D/menu.sh & N=0; while [ ! -f $T.alive ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done
    echo 99 > /tmp/ctx; echo 24 > /tmp/prev; ok "turned off" MMIRESKIN_MENU_OFF "`sh $D/menu_off.sh | tail -1`"; ok "stock menu, no program" "24 0" "`cat /tmp/ctx` `programs`"
    # The unit restarts: /tmp is gone, the log of the run before is not; it goes with the phone's and the card's logs.
    sh $D/menu_on.sh > /dev/null; rm -f $T.* $D/now.txt $D/last.txt; echo $D/now.new > /tmp/readonly; ln -s /not/there $D/now.new; sh $D/menu.sh & N=0; while ! grep 'the menu is ready' $D/now.txt > /dev/null 2>&1 && [ $N -lt 400 ]; do sleep 1; N=`expr $N + 1`; done
    ok "the log is kept while it runs, though the folder was read-only" 1 "`grep -c 'the menu is ready' $D/now.txt`"; echo "what came later" >> $T.java.log; N=0; while ! grep 'what came later' $D/now.txt > /dev/null && [ $N -lt 400 ]; do sleep 1; N=`expr $N + 1`; done
    ls -i $D/now.txt > /tmp/i1; sleep 1; N=0; while [ $N -lt 40 ]; do sleep 1; N=`expr $N + 1`; done; ls -i $D/now.txt > /tmp/i2; ok "nothing new: not written again" "`cat /tmp/i1`" "`cat /tmp/i2`"
    sh $D/stop.sh > /dev/null; wait; rm -f $T.*; sh $D/menu.sh & N=0; while [ ! -f $T.alive ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done
    ok "after the restart the log before it is there" "1 1" "`grep -c 'what came later' $D/last.txt` `grep -c 'what came later' $T.last.txt`"; ok "and in the logs for the card" 1 "`card > /dev/null; sh $D/logs.sh > /dev/null; grep -c 'what came later' $K/results/logs1.txt`"
    sh $D/menu_off.sh > /dev/null; wait; rm -f /tmp/readonly $D/now.new; ok "still there when turned off" 1 "`grep -c 'what came later' $D/last.txt`"; rm -f $D/now.txt $D/last.txt $T.last.txt
    # Four restarts: the three runs before are there, newest first, the oldest is gone. No card, no phone in between.
    sh $D/menu_on.sh > /dev/null; for R in 1 2 3 4; do echo "run $R" > $D/now.txt; sh $D/menu.sh & N=0; while [ ! -f $T.alive ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done; sh $D/stop.sh > /dev/null; wait; rm -f $D/now.txt $T.*; done
    ok "the last three runs are kept" "run 4 run 3 run 2" "`echo \`cat $D/last.txt $D/last2.txt $D/last3.txt\``"
    echo "run 5" > $D/now.txt; sh $D/menu.sh & N=0; while [ ! -f $T.alive ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done; ok "for the phone" "run 5 run 4 run 3" "`echo \`cat $T.last.txt $T.last2.txt $T.last3.txt\``"
    ok "for the card" "run 5 run 4 run 3" "`rm -f $K/results/*; sh $D/logs.sh > /dev/null; echo \`grep '^run ' $K/results/logs1.txt\``"; sh $D/menu_off.sh > /dev/null; wait; rm -f $D/now.txt $D/last*.txt $T.last*.txt
    tree > /tmp/now; ok "as before it was turned on" "`cat /tmp/in`" "`cat /tmp/now`"; ok "off twice" MMIRESKIN_MENU_OFF "`sh $D/menu_off.sh | tail -1`"; ok "off stays off" "stock stock stock" "`start` `start` `start`"
    echo crash > /tmp/how; sh $D/menu_on.sh > /dev/null; rm -f $T.menu.log; sh $D/menu.sh; cp $T.menu.log /tmp/crash.log; ok "the program fails: nothing left running" "0 1" "`programs` `ls /tmp | grep -c '^mmi-reskin'`"; ok "its last words are kept" 3 "`grep -c 'program returned 6' $D/now.txt`"; ok "it was tried three times" 3 "`grep -c 'program returned 6' /tmp/crash.log`"
    for h in once stuck; do
        echo $h > /tmp/how; sh $D/menu.sh & N=0; while [ ! -f $T.alive ] && [ $N -lt 600 ]; do sleep 1; N=`expr $N + 1`; done; ok "$h: the second try runs" "1 1" "`programs` `grep -c 'the menu is ready' $T.menu.log`"; sh $D/stop.sh > /dev/null; sleep 1; ok "$h: stopped" 0 "`programs`"
    done
    echo dies > /tmp/how; rm -f $T.menu.log; sh $D/menu.sh & N=0; while [ "`grep -c 'the menu is ready' $T.menu.log 2>/dev/null`" != 2 ] && [ $N -lt 40 ]; do sleep 0.5; N=`expr $N + 1`; done
    sleep 2; ok "it dies while shown: started again" "1 1 1" "`grep -c 'program returned 11' $T.menu.log` `programs` `ls $T.alive | wc -l | awk '{ print $1 }'`"
    sh $D/menu_off.sh > /dev/null; wait; ok "and turned off after that: nothing left" "0 0" "`programs` `ls /tmp | grep -c '^mmi-reskin.*\(alive\|pid\|keep\)'`"; echo ok > /tmp/how; sh $D/menu_on.sh > /dev/null
    ;;
others)
    CARD=/t/others; autorun() { ls /fs/sda0 | grep -i autorun; }
    ok "USB installs get time for the final script" 1 "`grep -c 'FinalScriptMaxTime = \"180\"' $CARD/metainfo2.txt`"
    ok "the logos never without the notice" "1 1 1 1" "`find $CARD | grep -c logos.bin` `grep -c 'trademarks and property' $CARD/MmiReskin/notice.txt` `grep -c 'trademarks and property' $CARD/READ-ME-FIRST.txt` `grep -c 'trademarks of their owners' $CARD/MmiReskin/GEM/mmi-reskin.esd`"; ok "the instructions name the version and the trains" "1 1 1 1 1 1 1 1 1 1 1 1 1" "`grep -c \"^MMI-Reskin \`awk '{ print $1 }' $CARD/MmiReskin/unit/version.txt\` \" $CARD/READ-ME-FIRST.txt` `for t in ER_AU57x_K3663 ER_AU57x_P3634 US_AU57x_K3341 ER_AU57x_K2589 ER_AU57x_K2570 US_AU57x_K3324 ER_AU57x_K2587 ER_AU57x_K2568 ER_AU57x_P3236 US_AU57x_K3334 US_AU57x_P3327 ER_AU57x_K2519; do grep -c MHI2_$t $CARD/READ-ME-FIRST.txt; done | xargs echo`"
    for t in "K3663 ER" "P3634 ER" "K3341 US" "K2589 ER" "K2570 ER" "K3324 US" "K2587 ER" "K2568 ER" "P3236 ER" "K3334 US" "P3327 US" "K2519 ER"; do
        train $t; card; ok "$t: starts by itself" Swdlautorun.txt "`autorun`"; ok "$t: install" MMIRESKIN_INSTALLED "`upd`"; ok "$t: not a second time" _Swdlautorun.txt "`autorun`"; ok "$t: the menu is there" ours "`start`"
        : > $K/UNINSTALL; ok "$t: off again" MMIRESKIN_REMOVED "`upd`"; same "$t"; done
    for t in "K1006 CN" "K0538 US" "K0539 US" "K3341 ER"; do train $t; card; ok "$t: refused" MMIRESKIN_FAILED "`upd`"; ok "$t: not a second time" _Swdlautorun.txt "`autorun`"; same "$t"; done
    # It is renamed before anything else is done, and when that cannot be, nothing is done.
    train P3634 ER; card; mv $K/unit/files.lst /tmp/lst; : > $K/unit/files.lst; echo "ls /fs/sda0 | grep autorun > /tmp/seen; exit 0" > $K/unit/uninstall.sh; rm $K/unit/trains.txt; upd > /dev/null; ok "renamed before anything else" _Swdlautorun.txt "`cat /tmp/seen`"; rm -f /tmp/seen /tmp/lst
    card; mkdir -p /tmp/nomv; echo 'exit 1' > /tmp/nomv/mv; chmod 755 /tmp/nomv/mv; sed "s,^PATH=,PATH=/tmp/nomv:," $K/final/setup.sh > /tmp/setup; cat /tmp/setup > $K/final/setup.sh; ok "cannot be renamed: nothing is done" "MMIRESKIN_FAILED Swdlautorun.txt" "`upd` `autorun`"; same "cannot be renamed"; A=$K/final/setup.sh; cp $A /tmp/setup; card; upd > /dev/null; tree > /tmp/was; card; cat /tmp/setup > $A; ok "the same with ours installed" "MMIRESKIN_FAILED Swdlautorun.txt" "`upd` `autorun`"; tree > /tmp/now; ok "and it stays as it was" "`cat /tmp/was`" "`cat /tmp/now`"; rm -rf /tmp/nomv /tmp/setup
    train P3634 ER; card; upd > /dev/null; echo 76 > /tmp/ctx; echo "a line of the menu" > $T.menu.log; ok "logs" "Saved on the card: MmiReskin/results/logs1.txt" "`sh $D/logs.sh`"; ok "logs again" "Saved on the card: MmiReskin/results/logs2.txt" "`sh $D/logs.sh`"
    ok "what is in them" "1 1 1 1" "`for w in 'P3634' 'a line of the menu' 'does not run' 'screen setup 76'; do grep -c "$w" $K/results/logs2.txt; done | xargs echo`"; rm -f $T.menu.log; ok "nothing left in /tmp" 0 "`left`"
    rm -rf /fs/sda0; ok "logs without the card: it says so" "Not saved. The card with the MmiReskin folder must be in the slot. 1" "`sh $D/logs.sh` `sh $D/logs.sh > /dev/null; echo $?`"
    rm -rf /fs/usb0_0; mkdir -p /fs/usb0_0; cp -R $CARD/MmiReskin /fs/usb0_0/
    ok "logs on a USB stick" "Saved on the card: MmiReskin/results/logs1.txt" "`sh $D/logs.sh`"
    ok "the USB stick has the logs" 1 "`[ -f /fs/usb0_0/MmiReskin/results/logs1.txt ] && echo 1`"
    rm -rf /fs/usb0_0
    ;;
settings)
    P=/mnt/app/eso/hmi/lsd/mibsettings/apps; CF=/mnt/app/mmi-reskin.conf
    has() { echo `sed 's/.*=//' $CF`; }
    up() { N=0; while [ ! -f $T.alive ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done; }
    old() { for f in msd idx; do echo "app mmi-reskin" > $P/mmi-reskin.$f; done; }     # as 0.25 left them
    # the page of another package: nothing of ours goes there any more, and what 0.25 put there goes away, by every way in
    mkdir -p $P; echo other > $P/other.msd; tree > /tmp/stock
    inst; ok "nothing of ours on the other page" other.msd "`ls $P`"; ok "the choices as they come" "0 1 auto silver 1 0 0 0 auto" "`has`"
    old; upd > /dev/null; cp /tmp/start3d $D/mmi3d; ok "0.25's rows: gone by installing, the other one stays" other.msd "`ls $P`"
    old; sh $D/menu_on.sh > /dev/null; ok "gone by turning the menu on" other.msd "`ls $P`"
    old; rm $D/ON; start > /dev/null; ok "gone after the phone app's way" other.msd "`ls $P`"
    old; upd > /dev/null; cp /tmp/start3d $D/mmi3d; ok "gone by installing with the menu on" "other.msd yes" "`ls $P` `[ -f $D/ON ] && echo yes`"; sh $D/menu_off.sh > /dev/null
    for q in "" "MMIRESKIN_CAR bus" "MMIRESKIN_COLOUR pink" "MMIRESKIN_SHINE 2" "MMIRESKIN_SMOOTH on" "MMIRESKIN_TURN left" "MMIRESKIN_HINT 6" "MMIRESKIN_WHEELS rs3" "MMIRESKIN_MENU x" "MMIRESKIN_X 1" 'MMIRESKIN_CAR a6;rm'; do sh $D/set.sh $q > /dev/null; ok "refused: [$q]" 1 $?; done; ok "nothing of it was written" "0 1 auto silver 1 0 0 0 auto" "`has`"
    ok "the menu turned on" "MENU is 1 0" "`sh $D/set.sh MMIRESKIN_MENU 1` $?"; ok "it is" "1 1 auto silver 1 0 0 0 auto yes ours" "`has` `[ -f $D/ON ] && echo yes` `start`"
    sh $D/menu.sh 572 4 & up
    for q in "HINT 2" "COLOUR blue" "CAR rs7" "SHINE 0" "SMOOTH 1" "TURN 1" "WHEELS rs6"; do set -- $q; ok "$1 changed" "$1 is $2" "`sh $D/set.sh MMIRESKIN_$1 $2`"; done; ok "all of it is written, and who chose a colour gets no hint" "1 1 rs7 blue 0 1 1 5 rs6" "`has`"
    ok "/mnt/app read-only after it" "-ur /mnt/app" "`tail -1 /tmp/mounts`"; ok "the program goes on" "1 1" "`programs` `grep -c 'the menu is ready' $T.menu.log`"
    ok "green menu: next car, and round" "CAR is auto CAR is a6" "`sh $D/next_car.sh` `sh $D/next_car.sh`"; ok "next colour" "COLOUR is red COLOUR is brown COLOUR is green COLOUR is silver" "`sh $D/next_colour.sh` `sh $D/next_colour.sh` `sh $D/next_colour.sh` `sh $D/next_colour.sh`"; ok "shine on and off" "SHINE is 1 SHINE is 0" "`sh $D/shine.sh` `sh $D/shine.sh`"; ok "smooth edges off and on" "SMOOTH is 0 SMOOTH is 1" "`sh $D/smooth.sh | tail -1` `sh $D/smooth.sh | tail -1`"; ok "knob direction, there and back" "TURN is 0 TURN is 1" "`sh $D/turn.sh` `sh $D/turn.sh`"; grep -v "SMOOTH\|TURN\|WHEELS" $CF > /tmp/c; cp /tmp/c $CF; sh $D/set.sh MMIRESKIN_SHINE 0 > /dev/null; ok "a file from before 0.27: edges not smooth, the knob as Audi's, its own wheels, the rest stays" "1 1 a6 silver 0 0 0 5 auto" "`has`"; sh $D/set.sh MMIRESKIN_TURN 1 > /dev/null
    # The phone app: a new folder in the place of the old one.
    sh $D/set.sh MMIRESKIN_LOOK 0 > /dev/null; ok "good by now" good "`good`"; sh $D/stop.sh > /dev/null; cp -R $D /tmp/new; rm -rf $D /tmp/new/ON /tmp/new/GOOD /tmp/new/TRY /tmp/new/NOLOOK /tmp/new/fonts; mv /tmp/new $D
    ok "installed by the app: on again by itself, as a trial" "ours stock stock" "`start` `start` `start`"; ok "the choices are as before" "a6 silver 0 0 1 5 auto yes" "`has | sed 's/^[^ ]* [^ ]* //'` `[ -f $D/NOLOOK ] && echo yes`"
    ok "installed by the card: the choices stay" "0 a6 silver 0 0 1 5 auto yes" "`upd > /dev/null; has | sed 's/^[^ ]* //'` `[ -f $D/NOLOOK ] && echo yes`"; cp /tmp/start3d $D/mmi3d
    ok "the menu turned off" "MENU is 0" "`sh $D/set.sh MMIRESKIN_MENU 0`"; ok "it is" "0 stock" "`has | sed 's/ .*//'` `start`"
    old; ok "removed: nothing is left of us, the other row stays" "MMIRESKIN_REMOVED" "`sh $D/uninstall.sh 2>/dev/null | tail -1`"; same "after it"
    ;;
moments)
    inst; sh $D/menu_on.sh > /dev/null
    # Turned off at any moment of the tries: nothing may come up afterwards.
    M=0; B=0; while [ $M -lt 24 ]; do
        echo crash > /tmp/how; rm -f $T.menu.log; sh $D/menu.sh & N=0; while [ ! -f $T.keep ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done
        N=0; while [ $N -lt `expr $M / 2` ]; do sleep 1; N=`expr $N + 1`; done
        echo ok > /tmp/how; sh $D/stop.sh > /dev/null 2>&1; N=0; while [ $N -lt 8 ]; do sleep 1; N=`expr $N + 1`; done; B=`expr $B + \`programs\``; M=`expr $M + 1`
        sh $D/stop.sh > /dev/null 2>&1
    done; ok "turned off at 24 moments of the tries: stays off" 0 "$B"
    for w in ssh card; do
        inst; sh $D/menu_on.sh > /dev/null; sh $D/menu.sh & N=0; while [ ! -f $T.alive ] && [ $N -lt 200 ]; do sleep 1; N=`expr $N + 1`; done
        if [ $w = ssh ]; then R=`sh $D/uninstall.sh | tail -1`; else : > $K/UNINSTALL; R=`upd`; fi
        ok "removed by $w with the menu on" "MMIRESKIN_REMOVED 0" "$R `programs`"; same "after it"
    done
    # The line of 0.16, as it is in a car now: the new one takes its place.
    inst; OLD='if /bin/sh /mnt/app/mmi-reskin/boot.sh > /dev/null 2>&1; then BOOTCLASSPATH="$BOOTCLASSPATH:/mnt/app/mmi-reskin/MmiReskin.jar"; fi'
    for w in by_hand by_card; do
        grep -v MmiReskin.jar $L > /tmp/a; awk -v l="$OLD" '/^BOOTCLASSPATH.*lsd.jxe/ { print l } { print }' /tmp/a > /tmp/b; cat /tmp/b > $L; echo 1 > $D/ON
        if [ $w = by_hand ]; then sh $D/menu_on.sh > /dev/null; else upd > /dev/null; fi
        ok "$w: over 0.16's line" "1 1 ours 1" "`grep -c MmiReskin.jar $L` `grep -c mmi-reskin/fonts $L` `start` `grep -c mmi-reskin/fonts /tmp/j9`"
    done
    sh $D/menu_off.sh > /dev/null; ok "and off: the start file as before" "`grep lsd.sh /tmp/stock`" "`tree | grep lsd.sh`"
    inst; sh $D/menu_on.sh > /dev/null; awk '/^on -p/ { print "# added later" } { print }' $L > /tmp/a; cat /tmp/a > $L; rm $D/menu_off.sh $D/common.sh; sh $D/uninstall.sh > /dev/null; ok "what others changed since stays" "1 0 1" "`grep -c 'added later' $L` `grep -c MmiReskin $L` `grep -c ClusterMapStart $L`"
    grep -v "lsd.jxe\"" $L > /tmp/a; cat /tmp/a > $L; cp $L /tmp/a; ok "another start file: installed, the menu off" "MMIRESKIN_INSTALLED 1" "`card; upd` `grep -c 'The 3D menu is off' $K/result.txt`"; ok "and it is left alone" "`cat /tmp/a`" "`cat $L`"; inst; tree > /tmp/one; ok "another start file: refused" MMIRESKIN_FAILED "`sh $D/menu_on.sh | tail -1`"; tree > /tmp/two; ok "and left alone" "`cat /tmp/one`" "`cat /tmp/two`"
    ;;
ssh-?|card-?|hand-?)
    # Whatever is wrong with the copy on the unit, each way takes all of it off.
    # c: what is broken; w: ssh = its own script, card = the card's, hand = the line in the README.
    w=${PART%-?}; case $PART in *-a) C="whole nocommon nostop garbage" ;; *) C="half empty hanging" ;; esac
    for c in $C; do
        inst
        case $c in
        nocommon) rm $D/common.sh ;;
        nostop) rm $D/stop.sh $D/common.sh $D/mmi3d ;;
        garbage) for f in common.sh stop.sh run.sh; do echo 'if ((( "' > $D/$f; done ;;
        half) mkdir $D.new; cp $D/mmi3d $D.new/; rm $D/version.txt $D/files.lst ;;
        empty) mkdir $D.new; rm /eso/hmi/engdefs/mmi-reskin.esd ;;
        hanging) echo hang > /tmp/how; shown ;;
        esac
        case $w in
        ssh) R=`sh $D/uninstall.sh 2>/dev/null | tail -1` ;;
        card) : > $K/UNINSTALL; R=`upd` ;;
        hand) rm -rf /mnt/app/mmi-reskin /mnt/app/mmi-reskin.new /mnt/app/mmi-reskin.conf /mnt/app/eso/hmi/engdefs/mmi-reskin.esd /mnt/app/eso/hmi/lsd/mibsettings/apps/mmi-reskin.*; R=MMIRESKIN_REMOVED
            # Without its files a hanging test is ended by its own guard; the fake has none.
            for p in /proc/[0-9]*; do case "`/simtools/tr '\000' ' ' < $p/cmdline 2>/dev/null`" in *mmi3d*) kill -9 ${p#/proc/} ;; esac; done ;;
        esac
        tree > /tmp/now
        ok "$w, $c: removed, unit as before" "MMIRESKIN_REMOVED `cat /tmp/stock`" "$R `cat /tmp/now`"
        if [ $w != hand ]; then ok "$w, $c: picture back" 76 "`cat /tmp/ctx`"; fi
        if [ -f $T.busy ]; then sleep 1; rm -f $T.busy; fi
    done
    ;;
esac
echo "$PART: failures $F"
[ $F = 0 ]
