# MMI-Reskin

[![Watch the film: MMI Reskin on YouTube](https://img.youtube.com/vi/BeSfsUnBuEQ/maxresdefault.jpg)](https://youtu.be/BeSfsUnBuEQ)

**[Watch the film on YouTube](https://youtu.be/BeSfsUnBuEQ)** (one minute)

[![Buy me a coffee](https://img.shields.io/badge/Buy%20me%20a%20coffee-optional-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/mortefer)

> **MMI-Reskin is free. If you paid for it or for its installation, you were
> cheated: ask for your money back.** The real one is only here, on this page.

If you like it, you can buy me a coffee. A donation does not
buy support or a guarantee.

## Download

**[Download the latest version](https://github.com/mortefer/MMI-Reskin/releases/latest)**

On that page, under **Assets**, take `MMI-Reskin-<version>-C7-test.zip`. The other
two files there, "Source code", and the green "Code" button on this page do not
install anything. Then: [which cars](#which-cars) and [how to install](#install).

Read "Known problem" on that page first, and turn the 3D menu off for driving.
[All releases](https://github.com/mortefer/MMI-Reskin/releases): the older ones have
faults that are mended in the latest.

## What it is

A modern 3D main menu for the Audi A6 / A7 C7.5 head unit (MIB2 High). Your car
stands in the middle of a ring of icons and turns with the knob, with its own
light and scene for each item. The screens behind the menu have a new look too:
lists, corner buttons, windows, colours and font, with the car moving behind them.

**A test version, at your own risk.** It is not made or approved by Audi. So far
it has run in two cars, one in Europe and one in the US.

## Which cars

A6 / A7 C7.5, also S and RS, with one of these software versions:

| Version | |
|---|---|
| `MHI2_ER_AU57x_K3663_1` | runs in a car |
| `MHI2_ER_AU57x_P3634` | checked on a computer only |
| `MHI2_US_AU57x_K3341` | runs in a car |

The installer refuses every other version and changes nothing there.

## What it does

- **Main menu**: eight entries, each with its scene, for nine C7 models. The
  model is read from the unit's own 3D file, in the car.
- **Lists, sound, phone, media, navigation, settings**: a new look, the car behind them.
- **Audi drive select** with the same car and ring; the body follows the car's height.
- **My car** (main menu, lower right key): model, colour, wheels, reflections, smooth
  edges, knob direction, 3D menu off. Smooth edges change with the next restart, the others at once.
- The other car pages keep Audi's own live 3D car.

## Install

Park first. You need an empty SD card (FAT32) and the green engineering menu.

1. Get the zip from the [latest release](https://github.com/mortefer/MMI-Reskin/releases/latest)
   and unzip `MMI-Reskin-<version>-C7-test.zip` onto the card, so that
   `metainfo2.txt` lies at the top.
2. Put it in SD slot 1, the other slot empty. The update starts by itself
   within about two minutes, once: `Swdlautorun.txt` on the card is renamed to
   `_Swdlautorun.txt` right at the beginning. Let it finish; if it asks about
   versions or a tester, press Cancel. `MmiReskin/result.txt` on the card then
   ends in `MMIRESKIN_INSTALLED`.
   Nothing happens? Hold BACK and the upper left key at the knob together until
   the service menu appears (developer mode must be on in the unit), then
   `Software updates/versions`, `Update`, the SD card, `MMI-Reskin`.
3. Green menu, MmiReskin, 4: the 3D menu on.
4. Restart the MMI: hold MENU, press the knob and the upper right key.
5. Leave it on for two minutes. The first start is a trial: restarted within
   the first minute, the next start is Audi's own menu again.

The same steps are in `READ-ME-FIRST.txt` in the zip.

## Something is wrong

- **Logs first, before any restart**: green menu 13 (12 up to version 0.38) writes them to
  `MmiReskin/results` on the card. They hold no VIN, phone data or places.
- **Audi's menu back**: green menu 5, then restart. Or an empty file
  `MmiReskin/OFF` on the card in the slot.

## Remove

Any of these:

- green menu, MmiReskin, 12 (11 up to version 0.38)
- an empty file `UNINSTALL` in the `MmiReskin` folder on the card, and
  `_Swdlautorun.txt` renamed back to `Swdlautorun.txt`: the card then removes it by itself
- over SSH: `sh /mnt/app/mmi-reskin/uninstall.sh`

Should the script be missing, over SSH by hand (our one line then stays in the
interface's start file; it does nothing without the folder):

    mount -uw /mnt/app; rm -rf /mnt/app/mmi-reskin /mnt/app/mmi-reskin.new /mnt/app/mmi-reskin.conf /mnt/app/eso/hmi/engdefs/mmi-reskin.esd /mnt/app/eso/hmi/lsd/mibsettings/apps/mmi-reskin.*; mount -ur /mnt/app

What it puts on the unit: the folder `/mnt/app/mmi-reskin`, the choices in
`/mnt/app/mmi-reskin.conf` and the menu page
`/mnt/app/eso/hmi/engdefs/mmi-reskin.esd`. Nothing else is changed until the
menu is turned on.

## More

- [docs/InTheCar.md](docs/InTheCar.md): what ran in the car, what to look at next, turning things on and off
- [docs/Working.md](docs/Working.md): building, checking, looking at scenes, traps
- [docs/Design.md](docs/Design.md): the look, the scenes and how the unit works

These are working notes. "The user" in them is the owner of this project and of
the car it is tried in.

## Rules

- Nothing of Audi's goes in here: no 3D files, pictures, fonts, jars or
  decompiled code. The program reads the car from the unit's own
  `/eso/content.kzb`, in the car.
- Everything can be removed, also when it is broken: in the green menu, with
  the card and with one SSH command. After it the unit is
  byte for byte as before; `tests/package.sh` checks that for whole and for
  broken copies, and every new version has to pass it.
- One thing of the unit's own is changed, and only by turning the menu on: one
  line in `/mnt/app/eso/hmi/lsd/lsd.sh`. Apart from that nothing is, and nothing starts by itself
  that a restart, SSH or the card cannot get rid of.

## Building and checking

Audi's files are needed for it and are not in here: they come from your own
copy of the unit's software ([docs/Working.md](docs/Working.md)). `build.sh`
makes one package, `MMI-Reskin-<version>-C7-test.zip`: it has the instructions in
it and starts by itself.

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
`mib-unit-sim:3` (a stand-in for the unit, not in this repo). The unit's program
itself cannot run on a computer: how fast it is shows only in the car.

## Station names and logos

Station names and logos are trademarks and property of their respective owners.
They are shown only to identify the stations. The licence below does not cover
them. This project is not connected with, or approved by, any station, AUDI AG
or the Volkswagen Group. The logos are not in this repo, only in the finished
packages, and are for Europe's FM stations.

If you own a logo and want it removed, [tell us](https://github.com/mortefer/MMI-Reskin/issues)
and we will take it out.

## Licence

Copyright (C) 2026 mortefer. [PolyForm Noncommercial 1.0.0](LICENSE): use it,
change it and pass it on for free, with the licence and its notices. **No
commercial use: do not sell it, and do not take money for installing it.** There
is no warranty. The source is open to read, but this is not an "open source"
licence in the strict sense.

(The test package 0.30 went out under GPL-3.0; that copy keeps it.)

Not ours, under their own licences in `thirdparty/`: the fonts Roboto and
Material Symbols, and the package header from the MIB2 Toolbox. Audi's names and
files belong to Audi; none of its files are in here.
