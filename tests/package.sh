#!/bin/sh
# Installs, runs and removes the built package in a stand-in for the unit (image
# mib-unit-sim:3: the unit's shell version, without the commands units lack).
# The unit's programs (dmdt, mount, on, pidin) and mmi3d are fakes here, and
# time runs 20 times faster: this checks the scripts, not the drawing.
# The parts run at the same time, each in a container of its own.
set -eu
R=$(cd "$(dirname "$0")/.." && pwd)
T=$(mktemp -d "${TMPDIR:-/tmp}/reskin.XXXXXX")
cp -R "$R/out/sdcard" "$T/card"
cp -R "$R/out/sdcard-others" "$T/others"
cp "$R/tests/fake3d.sh" "$T/fake3d"
cp "$R/tests/package_in_unit.sh" "$T/run.sh"
PIDS=
BROKEN="ssh-a ssh-b card-a card-b hand-a hand-b"          # a, b: which half of the damages
for part in install run trouble ssh menu moments settings others $BROKEN; do
    # A part that ends without its result says how it ended: a stand-in can die without a word.
    (   B=$(date +%s); C=0; N=$(basename "$T")-$part
        docker run --name "$N" --platform linux/amd64 -v "$T":/t:ro mib-unit-sim:3 sh /t/run.sh $part > "$T/$part.txt" 2>&1 || C=$?
        if ! grep -q "^$part: failures" "$T/$part.txt"; then
            echo "FAIL  $part: no result, exit $C after $(($(date +%s) - B)) s; $(docker inspect -f 'out of memory {{.State.OOMKilled}}, {{.State.Error}}' "$N" 2>&1)" >> "$T/$part.txt"; C=1; fi
        docker rm -f "$N" > /dev/null 2>&1 || true
        exit $C ) &
    PIDS="$PIDS $!"
done
RC=0
for p in $PIDS; do wait "$p" || RC=1; done
cat "$T/install.txt" "$T/run.txt" "$T/trouble.txt" "$T/ssh.txt" "$T/menu.txt" "$T/moments.txt" "$T/settings.txt" "$T/others.txt"
for part in $BROKEN; do cat "$T/$part.txt"; done
rm -rf "${T:?}"
exit $RC
