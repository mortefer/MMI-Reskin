#!/bin/sh
# Our Java inside Audi's own menu classes:  tests/menu.sh <the HMI's Java as a jar>
set -eu
cd "$(dirname "$0")/.."
T=$(mktemp -d "${TMPDIR:-/tmp}/menu.XXXXXX"); trap 'rm -rf "${T:?}"' EXIT
java/build.sh > "$T/build" || { cat "$T/build"; exit 1; }
mkdir "$T/c" "$T/run"; javac -nowarn -XDignore.symbol.file -encoding UTF-8 -cp "$1" -d "$T/c" tests/java/MenuCheck.java 2>&1 | grep -v -i "warning\|unsafe\|^ *^\|^Note" || true
J=$(cd "$(dirname "$1")" && pwd)/$(basename "$1"); REPO=$PWD; O=$PWD/out
# On a computer the menu starts its engine as a program: one that does nothing, ours answers on the socket.
mkdir "$T/win32"; printf '#!/bin/sh\nexit 0\n' > "$T/win32/MIBHigh_executable.exe"; chmod +x "$T/win32/MIBHigh_executable.exe"; cd "$T"
# The whole life of a menu, three starts of the car, and Audi's own main menu, also from the first moment; each in its own Java, all at once.
for H in "" comes never fails real first-ready first-late modes car; do
    ( mkdir -p "$T/run$H"; java -Drepo="$REPO" -Xverify:all -cp "$O/MmiReskin.jar:$J:$T/c" MenuCheck "$T/run$H" $H > "$T/log$H" 2>&1 && echo 0 > "$T/r$H" || echo 1 > "$T/r$H" ) &
done
wait; R=0
for H in "" comes never fails real first-ready first-late modes car; do grep -v "^KanziApplication.log\|^path:" "$T/log$H" || true; [ "$(cat "$T/r$H")" = 0 ] || R=1; done
exit $R
