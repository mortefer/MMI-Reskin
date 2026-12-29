#!/bin/sh
# Our Java inside Audi's own menu classes:  tests/menu.sh <the HMI's Java as a jar>
set -eu
cd "$(dirname "$0")/.."
T=$(mktemp -d "${TMPDIR:-/tmp}/menu.XXXXXX"); trap 'rm -rf "${T:?}"' EXIT
java/build.sh > "$T/build" || { cat "$T/build"; exit 1; }
mkdir "$T/c" "$T/run"; javac -nowarn -XDignore.symbol.file -encoding UTF-8 -cp "$1" -d "$T/c" tests/java/MenuCheck.java 2>&1 | grep -v -i "warning\|unsafe\|^ *^\|^Note" || true
J=$(cd "$(dirname "$1")" && pwd)/$(basename "$1"); O=$PWD/out
# On a computer the menu starts its engine as a program: one that does nothing, ours answers on the socket.
mkdir "$T/win32"; printf '#!/bin/sh\nexit 0\n' > "$T/win32/MIBHigh_executable.exe"; chmod +x "$T/win32/MIBHigh_executable.exe"; cd "$T"
java -Xverify:all -cp "$O/MmiReskin.jar:$J:$T/c" MenuCheck "$T/run" > "$T/log" 2>&1 && R=0 || R=$?
grep -v "^KanziApplication.log\|^path:" "$T/log" || true; exit $R
