#!/bin/sh
# What moves, without graphics: the menu's springs, the real car's lights and wheels.
set -eu
cd "$(dirname "$0")/.."
T=$(mktemp -d "${TMPDIR:-/tmp}/move.XXXXXX"); trap 'rm -rf "${T:?}"' EXIT; R=0
for t in anim drive turn; do cc -g -Wall -Wextra -fsanitize=address,undefined -Isrc -o "$T/$t" tests/${t}_check.c src/anim.c src/drive.c src/turn.c -lm && "$T/$t" || R=1; done
exit $R
