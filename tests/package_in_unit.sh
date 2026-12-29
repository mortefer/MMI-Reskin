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
case "$1 $W" in
"gs mute") ;;
gs*) echo "displaymanager reports:"; echo "display 0:"; echo "	size: 800 x 480"; echo "	context id: `cat /tmp/ctx`"; echo "display 1:"; echo "	size: 0 x 0"; echo "	context id: 73" ;;
sc*) cp /tmp/ctx /tmp/prev; echo $3 > /tmp/ctx ;;
"sb stuck") ;;
sb*) cp /tmp/prev /tmp/ctx ;;
esac
FAKE
chmod 755 /bin/sleep /bin/on /bin/mount /bin/pidin /bin/df /eso/bin/apps/dmdt

# ---- helpers ----
train() { echo "Current train = 'MHI2_ER_AU57x_${1}_1'" > /net/rcc/dev/shmem/version.txt; }
tree() { for f in `find /mnt/app`; do if [ -f $f ]; then echo "$f `/simtools/md5sum < $f`"; else echo $f; fi; done | /simtools/sort; }
card() { rm -rf /fs/sda0; cp -R /t/card /fs/sda0; }
# As the unit does it: the green menu page first, then the final script.
upd() { cp $K/GEM/mmi-reskin.esd /eso/hmi/engdefs/; : > /tmp/mounts; /bin/ksh $K/final/finalScript.sh FM2 /net/mmx.mibhigh.net/fs/sda0 > /tmp/fin 2>&1; tail -1 $K/result.txt; }
inst() { train K3663; card; upd > /dev/null; cp /t/fake3d $D/mmi3d; chmod 755 $D/mmi3d; echo 76 > /tmp/ctx; echo ok > /tmp/how; rm -f /tmp/dmdt_how; }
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
    ok "files on the unit" "`wc -l < $K/unit/files.lst`" "`ls $D | wc -l`"
    ok "everything else untouched" "`cat /tmp/stock`" "`tree | grep -v mmi-reskin`"
    tree > /tmp/one; ok "install again" MMIRESKIN_INSTALLED "`upd`"; tree > /tmp/two; ok "the same after it" "`cat /tmp/one`" "`cat /tmp/two`"
    : > $K/UNINSTALL.txt; ok "uninstall with the card" MMIRESKIN_REMOVED "`upd`"; same "after it"
    ok "uninstall when nothing is there" MMIRESKIN_REMOVED "`upd`"; same "after it"
    card; train P3634; ok "other train refused" MMIRESKIN_FAILED "`upd`"; same "after it"
    train K3663; card; head -c 1000 /t/card/MmiReskin/unit/mmi3d > $K/unit/mmi3d; ok "damaged card refused" MMIRESKIN_FAILED "`upd`"; same "after it"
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
broken)
    # Whatever is wrong with the copy on the unit, each way takes all of it off.
    # c: what is broken; w: ssh = its own script, card = the card's, hand = the line in the README.
    for w in ssh card hand; do for c in whole nocommon nostop garbage half empty hanging; do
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
        hand) rm -rf /mnt/app/mmi-reskin /mnt/app/mmi-reskin.new /mnt/app/eso/hmi/engdefs/mmi-reskin.esd; R=MMIRESKIN_REMOVED
            # Without its files a hanging test is ended by its own guard; the fake has none.
            for p in /proc/[0-9]*; do case "`/simtools/tr '\000' ' ' < $p/cmdline 2>/dev/null`" in *mmi3d*) kill -9 ${p#/proc/} ;; esac; done ;;
        esac
        tree > /tmp/now
        ok "$w, $c: removed, unit as before" "MMIRESKIN_REMOVED `cat /tmp/stock`" "$R `cat /tmp/now`"
        if [ $w != hand ]; then ok "$w, $c: picture back" 76 "`cat /tmp/ctx`"; fi
        if [ -f $T.busy ]; then sleep 1; rm -f $T.busy; fi
    done; done
    ;;
esac
echo "$PART: failures $F"
[ $F = 0 ]
