#!/bin/sh
# Stands in for mmi3d in the stand-in unit. /tmp/how: ok, crash (at the start),
# once (crash at the first start only), stuck (no picture at the first start),
# dies (the live menu crashes once it has been shown, the first time only), late (crash while shown), hang (only kill -9 ends it), camera (reverse gear meanwhile).
HOW=`cat /tmp/how`
if [ $HOW = once ] || [ $HOW = stuck ] || [ $HOW = dies ]; then echo ok > /tmp/how; fi     # only the first try
if [ $HOW = once ]; then echo "ERROR: no graphics yet"; exit 6; fi
if [ $HOW = stuck ]; then trap '' 15; while :; do sleep 1; done; fi
echo "mmi3d $*"
echo "$*" > /tmp/args
echo no > /tmp/compiler
for D in `echo $LD_LIBRARY_PATH | sed 's,:, ,g'`; do if [ -f $D/libcgdrv.so ]; then echo yes > /tmp/compiler; fi; done
if [ "$1" = live ] && [ $HOW != crash ]; then
    trap 'rm -f /tmp/mmi-reskin.alive; echo STOPPED; exit 0' 15
    : > /tmp/mmi-reskin.ready
    while [ ! -f /tmp/mmi-reskin.go ]; do sleep 0.2; done
    N=0; while :; do N=`expr $N + 1`; echo $N > /tmp/mmi-reskin.alive; sleep 1; if [ -f /tmp/another ]; then rm /tmp/another; rm -f /tmp/mmi-reskin.alive; exit 10; fi; if [ $HOW = dies ] && [ $N = 2 ]; then exit 11; fi; done
fi
if [ $HOW = crash ]; then echo "ERROR: no graphics"; exit 6; fi
if [ $HOW = hang ]; then trap '' 15; else trap 'echo STOPPED; exit 0' 15; fi
: > /tmp/mmi-reskin.ready
while [ ! -f /tmp/mmi-reskin.go ]; do sleep 0.2; done
cat /tmp/ctx > /tmp/shown
if [ $HOW = late ]; then exit 11; fi
N=0
while [ $N -lt 60 ] || [ $HOW = hang ]; do
    sleep 1; N=`expr $N + 1`
    if [ $HOW = camera ] && [ $N = 5 ]; then echo 17 > /tmp/ctx; fi
done
echo DONE
