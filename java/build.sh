#!/bin/bash
# Builds out/MmiReskin.jar, the part that listens to the stock menu. Needs a JDK and ASM (ASM_JAR, or Gradle's copy).
set -euo pipefail
cd "$(dirname "$0")"
ASM=${ASM_JAR:-$(ls "$HOME"/.gradle/caches/modules-2/files-2.1/org.ow2.asm/asm/*/*/asm-[0-9]*.jar 2>/dev/null | grep -v sources | tail -1)}
[ -f "$ASM" ] || { echo "ERROR: no ASM jar, set ASM_JAR"; exit 1; }
T=$(mktemp -d "${TMPDIR:-/tmp}/java.XXXXXX"); trap 'rm -rf "${T:?}"' EXIT
javac --release 8 -nowarn -Xlint:-options -encoding UTF-8 -d "$T/all" $(find src stubs -name '*.java')
# Only our own classes go into the jar, never the stubs.
mkdir -p "$T/jar"
(cd src && find . -name '*.java' | sed 's/\.java$//') | while read -r c; do
    mkdir -p "$T/jar/$(dirname "$c")"; cp "$T/all/$c".class "$T/jar/$(dirname "$c")/"
    for i in "$T/all/$c"\$*.class; do if [ -f "$i" ]; then cp "$i" "$T/jar/$(dirname "$c")/"; fi; done
done
java -cp "$ASM" tools/OldClass.java $(find "$T/jar" -name '*.class')
find "$T/jar" -name '*.class' | while read -r c; do
    javap -c -p -v "$c" > "$T/dump"
    grep -q 'major version: 46' "$T/dump" || { echo "ERROR: $c is not version 46"; exit 1; }
    if grep -E 'StackMapTable|StringBuilder|nvokeDynamic|MethodHandle|ldc[_w]* +#[0-9]+ +// class|java/lang/(Integer|Boolean|Long)\.valueOf|"\[.*"\.clone|addSuppressed' "$T/dump"; then echo "ERROR: the unit's Java cannot take this, in $c"; exit 1; fi
done
mkdir -p ../out; rm -f ../out/MmiReskin.jar
(cd "$T/jar" && jar cf "$OLDPWD/../out/MmiReskin.jar" $(find . -name '*.class' | sed 's#^\./##' | sort))
unzip -l ../out/MmiReskin.jar | awk '/class$/ { print $4 }'
