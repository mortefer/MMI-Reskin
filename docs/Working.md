# Working on it

## What is where

| | |
|---|---|
| `src/` | the program in the unit (`mmi3d`): `kzb.c` reads the car, `scene.c` draws, `anim.c` moves, `menu.c` reads what the menu says, `live.c` is the live menu, `main.c` the speed test |
| `java/src/` | our part inside the interface: `Menu` (main menu, drive select, starting and stopping), `Skin` and the rest (inner screens) |
| `java/stubs/` | only names and signatures we call, to compile against |
| `card/` | installer, green menu page, scripts in the unit |
| `tools/` | makes pictures, fonts, icons, packages; `look.sh` to look at scenes |
| `tests/` | see below |
| `out/` | everything made; never committed |
| `../Tooling/mmi-reskin/` | Audi's files, fonts, photos, results, films. Never shared, never in here |

In `../Tooling/mmi-reskin/firmware/`: `content.kzb`, `lib/`, `unit/`, `hmi/` (from K3663), `runtime/` (its Java as loose classes),
`decompiled/menu/` and `decompiled/car/` (drive select, suspension, ring, screens) to read. To read another class: `cfr` on
`../Tooling/<train>/out/<train>-lsd.jar`. The private index `../mib-firmware-index` says if a class is the same on another train.

## Needed on the computer

- Docker images: `qnx65-armv7-toolchain:8.5` (the unit's compiler), `mmi-reskin-mesa:1` (`tests/Dockerfile`), `mib-unit-sim:3`
  (clusterMapPrj, `tests/unit_sim`), `mmi-reskin-cgrun:1` (runs the unit's own shader compiler; `tests/shaders.sh`).
- Python 3 with numpy, Pillow, fontTools: `../Tooling/mmi-reskin/venv/bin/python3`, given as `PYTHON=` (not a venv in a temporary folder: macOS
  empties those at midnight); pyelftools and capstone help to read the unit's programs.
- A JDK, ffmpeg, and asm 9.x (`tests/train.sh` only; it lies in Gradle's cache).

## After a change: only what it touches

No full run and no build to send (the user, 2026-12-31). `J=../Tooling/K3663_MU1425/out/MU1425-lsd.jar`, `F=../Tooling/mmi-reskin/firmware`:

| Changed | Run |
|---|---|
| Java of the menu, "My car", drive select | `tests/menu.sh $J` (makes the jar itself, about a minute) |
| Java of the inner screens | `java/build.sh`, then `tests/skin.sh $J $F/hmi <out> ../Tooling/mmi-reskin/pictures/stock-screens` |
| `live.c`, `menu.c` | `tests/live.sh $F/content.kzb <out>` |
| scenes, shaders | `tests/station.sh $F/content.kzb <out>`, `tests/draw.sh`, `tests/same.sh`, `tests/shaders.sh $F/lib` |
| loading the car | `tests/threads.sh $F/content.kzb` |
| `card/` | the lint below; the part of `tests/package_in_unit.sh` it touches |

The package test takes `out/sdcard`, so it sees a change in `card/` only after a build. Without one: copy `out/sdcard`, `out/sdcard-others`, `tests/fake3d.sh`
(as `fake3d`) and `tests/package_in_unit.sh` (as `run.sh`) into a folder as `card`, `others`, ..., put the changed script in **and its new size
into `MmiReskin/unit/files.lst`** (the installer refuses a wrong size, rightly), then
`docker run --rm --platform linux/amd64 -v <folder>:/t:ro mib-unit-sim:3 sh /t/run.sh settings` (parts: install run trouble ssh menu moments settings others ...).
They run well side by side. A default is in three places: `settings_read()` in `src/menu.c`, `STANDARD` in `Page.java`, `value()` in `common.sh`.

## When the iteration is done: the build

    ./java/build.sh                                 # refuses what the unit's old Java cannot do
    PYTHON=<venv>/bin/python3 ./build.sh            # program, pictures, out/MMI-Reskin-<version>-C7-test.zip
    tests/all.sh                                    # 13 parts, 12 to 13 minutes, in the background; logs of failed ones in out/failed/
    python3 ../clusterMapPrj/tools/unit_shell_lint.py card      # no output: fine

1. Version in `card/MmiReskin/unit/version.txt`; a row in Design.md's table of versions, InTheCar.md and Status.md.
2. Build, then all checks **on that build**; change no file while they run. `out/failed/` may hold old logs. Nothing in `src`, `java/src` or `card` may be newer than the zip.
3. Commit, read what goes up (the repo is public), push. Copy the zip to `../Tooling/test-builds/mmi-reskin/`.
4. Send film or pictures and the zip; say what is untried. Card mounted: copy it there too, after a look at whose `metainfo2.txt`
   is active (another package's is kept under another name). Never eject, never delete on it.

A new scene behind a screen: `BEHIND` in `src/scene.c`, its shade in the same table and in `tools/skin_inner.py`, `SCENES` in `tests/java/EveryCheck.java`. New icons: add to `tools/bake_font.py` at the end, so the old ones keep
their places in `src/font.h`.

## Looking at a scene

    tools/look.sh modes ../Tooling/mmi-reskin/firmware/content.kzb <folder> [type line]    # drive select, all modes, down, up
    tools/look.sh film  ...                                                               # 34 s, modes and height
    tools/look.sh fly   ...                                                               # flight to the MMI screen
    tests/station.sh, tests/draw.sh                                                          # the main menu's scenes

Look at the allroad **and** a low car (573 6, RS7): what fits one can float or sink on the other.

## The checks, and what each is good for

| | |
|---|---|
| `draw`, `same`, `memory` | drawing, memory errors, leaks; each scene the same as with the plain way of drawing |
| `cars` | all nine cars: aerial, ground, flight not through metal |
| `live`, `menu_check` | the program told by files what to show |
| `threads` | loading in a second thread, stopped at 24 moments |
| `menu` | our Java in Audi's own classes; Audi's own main menu and drive select, built by Audi's factories |
| `skin` | every one of the 1,781 screens opened with our look; nothing of ours over something alive |
| `shaders`, `libs` | the unit's own compiler and libraries |
| `package` | install, run, stop, trouble, remove, in a stand-in unit |
| `train` | another train's Java (by hand, not in `all.sh`) |

What none of them shows: speed on the real chip, how Audi's window and ours meet, what the real car tells.

## Traps we fell into

- `: > file` where nothing can be written: the unit's shell does not fail there, it leaves the function (or the subshell) without
  a word, `if !` and `2>/dev/null` or not. Try with `echo > file`. 0.35 kept no log in the car for that; /mnt/app is read-only there,
  in the stand-in unit it never is (`/tmp/readonly` in tests/package_in_unit.sh imitates it for one file).
- **The second thread owns the car's data until `loaded_`.** `scene_draw()` runs before that, for the loading screen. 0.24 read the
  wheels there while they were being written; `wheels()` asks first. Everything `prepare()` fills needs the same care. Only
  `tests/threads.sh` finds this.
- **A test that goes by the clock fails when the computer is busy.** Live menu and package now run in a round of their own.
- **A test may only wait for what it has seen.** "Dark again, then stock" ended the stand-in's `menu.sh` before it had seen the
  dark; whichever came first won. Do one thing, see its effect, then the next.
- **A failed check is not run away**: read the log, force the suspected order, see the same failure, then fix. All green on the
  second try proves nothing.
- An exit code after `cat` or a pipe is that of the last command. Read `failures 0`.
- Docker now and then reads a file cut short that was saved a moment ago: wait a second, run again.
- The unit's Java is level 1.2: no `"a" + b`, no StringBuilder, no `clone()` of arrays, no class literals. A new method of Audi's
  needs a line in `java/stubs/`, or reflection.
- What we hide of Audi's we list: 0.21 to 0.23 blanked all pictures of the drive select ring and with them the mark of the mode
  that is set. Before blanking a list of pictures, look up what each is for.
- "We cannot touch Audi's ring" was the wrong question. The user asked why we do not draw the whole picture ourselves, and that
  was simple. When a part resists, look at replacing the whole that holds it.

## A trap in the stand-in unit (found with 0.27)

The unit's old shell, asked to stop (15) before a script has set its trap, passes the signal on to its whole process group. The fake 3D
program is a script, so now and then it ended the test itself: part "moments" with exit 143 and no line at all. The real program is no
script and is not touched by it. The fake has a group of its own now, and `package.sh` says how a silent part ended.
