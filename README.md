# MMI-Reskin

[![Watch the film: MMI Reskin on YouTube](https://img.youtube.com/vi/BeSfsUnBuEQ/maxresdefault.jpg)](https://youtu.be/BeSfsUnBuEQ)

**[Watch the film on YouTube](https://youtu.be/BeSfsUnBuEQ)** (one minute)

[![Buy me a coffee](https://img.shields.io/badge/Buy%20me%20a%20coffee-optional-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/mortefer)

This project is free. If you like it, you can buy me a coffee. A donation does not
buy support or a guarantee.

A modern main menu for the Audi A6/A7 C7.5 head unit (MIB2 High), private.
The car stands in the middle of a ring of icons and turns with the knob, with
its own light and scene for each item. Since 0.17 the screens behind it have a
new look too: lists, corner buttons, windows, status bar, colours and font.

A project of its own: it shares nothing with MIB Cluster Map, in the car or on
the card.

- [docs/InTheCar.md](docs/InTheCar.md): what ran in the car, what to look at next, turning things on and off
- [docs/Working.md](docs/Working.md): building, checking, looking at scenes, traps
- [docs/Design.md](docs/Design.md): the look, the scenes, the user's rules and how the unit works

## Where it stands

1. 3D speed test: done, 20 to 39 pictures a second. Still in the green menu.
2. **The main menu: works in the car**, from the start and without the stock
   menu showing first (seen 2026-12-29).
3. **The inner screens**: radio, stations and lists seen in the car; sound,
   phone and media (0.20), all the others (0.21), and the row icons, message
   cards and live car behind the radio station (0.22), the other eight cars (0.23), Audi drive
   select with our car and ring (0.24) and the moving car behind every list
   (0.25; black there until 0.27) not tried there yet. Our own page "My car" (0.26)
   works. All other car pages
   keep Audi's live 3D car. Green menu 6 (or `look.sh`) switches this
   look alone off and on, from the next restart.

## The 3D test in the car

`build.sh` makes two packages. `MMI-Reskin-3D-test-<version>-K3663.zip` is for the
user's car only: it holds station logos that belong to others.
`MMI-Reskin-<version>-C7-test.zip` is the one to give away: no logos, for K3663,
P3634 and K3341, with `READ-ME-FIRST.txt`. Each refuses any other train.

**Install**: unzip `out/MMI-Reskin-3D-test-<version>-K3663.zip` onto the card.
Its `metainfo2.txt` takes the place of another package's (ClusterMap's):
rename that one first and put it back afterwards. Then the software update as
usual, and a restart. `MmiReskin/result.txt` on the card says how it went.

**Run** (parked, knob left alone): green menu, MmiReskin, 1 or 2. Or over SSH:

    ssh mib 'sh /mnt/app/mmi-reskin/run.sh'          # or run.sh smooth
    ssh mib 'sh /mnt/app/mmi-reskin/result.sh'

Since 0.4 it shows the whole menu by itself: each of the eight entries with its
scene for 4 seconds (`src/scene.c`), then the ring turned fast, as fast as the
unit goes and in step with the screen. `src/anim.c` is the movement.

It ends by itself after about a minute; a guard ends it when it hangs. The
result is also on the card, in `MmiReskin/results/`.

The unit compiles shaders while the program runs, with `libcgdrv.so` from
`/root/lib-target`; that folder must be in `LD_LIBRARY_PATH` or every shader is
refused without a word (0.3 in the car). `tests/shaders.sh <folder>` runs that
very compiler, taken from the unit's software, on a computer: do it after every
change to a shader.

**With the phone app**: a private build of MIB2 Companion (0.8.2-reskin1) takes
this same zip and installs, runs, stops and removes it over the car's Wi-Fi: no
card, no `metainfo2.txt` to swap and no restart.

**Bring the picture back at once**:

    ssh mib 'sh /mnt/app/mmi-reskin/stop.sh'

Unless the menu is on, nothing starts by itself and a restart ends it too.

**The menu itself** (since 0.8): green menu, MmiReskin, 4
turns it on, 5 off; or over SSH `menu_on.sh` and `menu_off.sh`. It adds one line
to the interface's start file, right before `lsd.jxe`, and needs a restart. The
first start is a trial: if the interface does not run for a minute with it, the
next start is the stock one by itself (`boot.sh`). After that minute the choice
stays over restarts, on and off. An empty file `MmiReskin/OFF`
on the card in the slot keeps the stock menu too.

**Car, colour, reflections, smooth edges** (since 0.26 and 0.27): in the main menu
press the lower right key, "My car". Or green menu 7 to 10, or
`sh /mnt/app/mmi-reskin/set.sh MMIRESKIN_COLOUR blue`. Smooth edges change with
the next restart of the MMI, the others at once.

**Remove**, any of these:

    ssh mib 'sh /mnt/app/mmi-reskin/uninstall.sh'
    # by hand, should the script be missing:
    ssh mib 'mount -uw /mnt/app; rm -rf /mnt/app/mmi-reskin /mnt/app/mmi-reskin.new /mnt/app/mmi-reskin.conf /mnt/app/eso/hmi/engdefs/mmi-reskin.esd /mnt/app/eso/hmi/lsd/mibsettings/apps/mmi-reskin.*; mount -ur /mnt/app'

By hand, our line stays in the interface's start file if the menu was on. It does
nothing without the folder.

or green menu, MmiReskin, 11; or put an empty file named `UNINSTALL` in the
`MmiReskin` folder on the card and run the software update again.

What it puts on the unit: the folder `/mnt/app/mmi-reskin`, the choices in
`/mnt/app/mmi-reskin.conf` and the menu page
`/mnt/app/eso/hmi/engdefs/mmi-reskin.esd`. (0.25 also put two files
`mmi-reskin.*` among the pages of the "Add-on settings" package; they are taken
away.) Nothing else is changed until the
menu is turned on.

## Rules

- Nothing of Audi's goes in here: no 3D files, pictures, fonts, jars or
  decompiled code. The program reads the car from the unit's own
  `/eso/content.kzb`, in the car.
- Everything can be removed, also when it is broken: in the green menu, with
  the card, with one SSH command and from the phone app. After it the unit is
  byte for byte as before; `tests/package.sh` checks that for whole and for
  broken copies, and every new version has to pass it.
- One thing of the unit's own is changed, and only by turning the menu on: one
  line in `/mnt/app/eso/hmi/lsd/lsd.sh`. Apart from that nothing is, and nothing starts by itself
  that a restart, SSH or the card cannot get rid of.

## Building and checking

    ./build.sh                                  # program and card package, in out/
    tests/all.sh                                # every check below, some five minutes
    gcc tests/anim_check.c src/anim.c -lm       # the menu's movement by itself
    tests/draw.sh <content.kzb> <folder>        # the same program on a computer: pictures, memory, leaks
    tests/same.sh <content.kzb> <folder>        # every scene against how 0.5 drew it
    tests/threads.sh <content.kzb>              # loading in a second thread: kept apart, ends well at any moment
    tests/live.sh <content.kzb> <folder>        # the menu that follows the knob, told by files what to show
    tests/menu.sh <HMI jar>                     # our Java inside the stock menu's own classes
    tests/memory.sh <content.kzb>               # memory over a run of the real length
    tests/libs.py <unit's files>                # does the program find every library in the unit
    tests/shaders.sh <folder>                   # every shader, with the unit's own compiler
    tests/train.sh <HMI jar> <runtime> <asm.jar>  # does our Java fit another train
    tools/look.sh                               # drive select and the flight, to look at
    tests/package.sh                            # installs and removes the package in a stand-in unit

`tests/` needs the images `mmi-reskin-mesa:1` (tests/Dockerfile) and
`mib-unit-sim:3` (from clusterMapPrj's tests/unit_sim). The unit's program
itself cannot run on a computer: how fast it is shows only in the car.
