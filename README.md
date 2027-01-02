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
install anything. Then read [which cars](#which-cars), the
[known problem](#known-problem-read-this-first) and [how to install](#install).

[All releases](https://github.com/mortefer/MMI-Reskin/releases): the older ones have
faults that are mended in the latest.

## What it is

A modern 3D main menu for the Audi A6 / A7 C7.5 head unit (MIB2 High). Your car
stands in the middle of a ring of icons and turns with the knob, with its own
light and scene for each item. The screens behind the menu have a new look too:
lists, corner buttons, windows, colours and font, with the car moving behind them.

**A test version, at your own risk.** It is not made or approved by Audi. So far
it has run in three cars, an A6 allroad, a C7.5 in the US and an RS 6.

## Which cars

A6 / A7 C7.5, also S and RS, with one of these software versions:

| Version | Region | MMI-Reskin | Tried |
|---|---|---|---|
| `MHI2_ER_AU57x_K3663_1` | Europe | all versions | in a car (A6 allroad) |
| `MHI2_ER_AU57x_P3634` | Europe | 0.29 and later | in a car (RS 6) |
| `MHI2_US_AU57x_K3341` | US | 0.29 and later | in a car |
| `MHI2_ER_AU57x_K2589` | Europe | 0.45 and later | on a computer only |
| `MHI2_ER_AU57x_K2570` | Europe | 0.45 and later | on a computer only |
| `MHI2_US_AU57x_K3324` | US | 0.45 and later | on a computer only |
| `MHI2_ER_AU57x_K2519` | Europe | 0.46 and later | on a computer only |
| `MHI2_ER_AU57x_K2587` | Europe | 0.46 and later | **not at all** |
| `MHI2_ER_AU57x_K2568` | Europe | 0.46 and later | **not at all** |
| `MHI2_ER_AU57x_P3236` | Europe | 0.46 and later | **not at all** |
| `MHI2_US_AU57x_K3334` | US | 0.46 and later | **not at all** |
| `MHI2_US_AU57x_P3327` | US | 0.46 and later | **not at all** |

"On a computer only" means: every screen was opened and the 3D menu drawn with that version's
own files, but nobody has told us yet how it runs in a car. Yours may be the
first: please [tell how it went](https://github.com/mortefer/MMI-Reskin/issues).

"Not at all" means: we never had that version, neither in a car nor on a computer. The
installer takes it because the versions next to it fit. If you have one, you are the
first to try it: know [how to remove it](#remove) before you start, and please tell how it went.

On K2589, K2570 and K2519 the menu has no Smartphone, Apple CarPlay or Android Auto entry.
That is how Audi made those versions; ours shows the entries Audi's menu has.

**These do not work.** We looked at them, and the installer refuses them:

| Version | Region | Why not |
|---|---|---|
| `MHI2_US_AU57x_K0539` | US | too old: Audi's menu is built differently there |
| `MHI2_US_AU57x_K0538` | US | the same |
| `MHI2_ER_AUG11_P0040` | Europe | the same; other `AUG11` versions are refused too |
| `MHI2_CN_AU57x_K1006` | China | our fonts have no Chinese letters, and the menu has no Info entry |

With one of them, or any other that is not in the first table, MMI-Reskin can only be
installed after the MMI itself was updated to a version that is.

The installer refuses every other version and changes nothing there.

## What it does

- **Main menu**: eight entries, each with its scene, for nine C7 models. The
  model is read from the unit's own 3D file, in the car.
- **Lists, sound, phone, media, navigation, settings**: a new look, the car behind them.
- **Audi drive select** with the same car and ring; the body follows the car's height.
- **My car** (main menu, lower right key): model, colour, wheels, reflections, smooth
  edges, knob direction, 3D menu off. Smooth edges change with the next restart, the others at once.
- The other car pages keep Audi's own live 3D car.

## Known problem: read this first

One car's MMI froze once with an earlier test version, then restarted by itself.
While it hung, the car also showed ACC and brake guard faults. It has not
happened again since, but **the cause is not known, and this software may be it**. So:

- **Turn the 3D menu off for driving**: main menu, lower right key, "My car",
  "3D menu", Off (it asks once more). **It is on after every installation.** To have it back: green menu, entry 4, then restart the MMI.
- **Leave "Smooth edges" off** in "My car".

## Install

Read all of it once before you start.

### Before you start

- [ ] **The right car**: A6 / A7 C7.5 with one of the versions [above](#which-cars).
      You do not know yours? Do steps 1 and 2: a version that does not fit is
      refused, nothing stays on the unit, and `MmiReskin/result.txt` on the card
      then names the version you have.
- [ ] **An SD card**, 2 to 32 GB, that may be erased.
- [ ] **Better with developer mode on in the MMI.** Without it the green menu does not open,
      and you need that menu to turn the 3D menu on again after you have turned it off,
      and to save logs. The installation itself turns it on. Developer mode is switched on in the coding of the MMI
      (address 5F) with OBDeleven, VCDS or a similar tool, or by somebody who has
      one. Try first whether [the green menu](#how-to-open-the-green-menu) opens: then it is on already.
- [ ] **The car is parked**, with the engine running outdoors or a charger connected.

### 1. Prepare the card

1. Format the card as **FAT32**. This erases it.
   Windows: right-click the card, `Format`, `FAT32`. Mac: Disk Utility, `Erase`,
   `MS-DOS (FAT)`.
2. Download `MMI-Reskin-<version>-C7-test.zip` from the
   [latest release](https://github.com/mortefer/MMI-Reskin/releases/latest) and unpack it.
3. Copy everything in it to the card, not into a folder of its own. The card then looks like this:

   ```text
   (SD card)
   ├── MmiReskin/
   ├── metainfo2.txt
   ├── READ-ME-FIRST.txt
   └── Swdlautorun.txt
   ```

### 2. Run the update

1. Switch the MMI on and wait until it is ready.
2. Put the card in **SD slot 1**, the other slot empty.
3. The update starts by itself within about two minutes. **Let it finish and
   do not switch anything off.** If it asks about versions or a diagnostic
   tester, press `Cancel`.
4. Did it work? On a computer, `MmiReskin/result.txt` on the card ends in
   `MMIRESKIN_INSTALLED`. Or look into the green menu: it now has a page `MmiReskin`.

**It does not start by itself?** Hold **BACK** and the **upper left** of the four
keys around the knob together, until the red service menu appears. Then
`Software updates/versions`, `Update`, the SD card, `MMI-Reskin`. This needs developer mode.

It starts by itself only once: `Swdlautorun.txt` on the card is renamed to
`_Swdlautorun.txt` right at the beginning. To use the card again, for example in a second car,
rename it back.

### 3. Restart and wait two minutes

The installation turns the 3D menu on (versions up to 0.41 do not: there, choose 4 in the green menu first).

1. Still Audi's menu after the update? Restart the MMI: hold **MENU**, and with it press the
   **knob** and the **upper right** of the four keys around it.
2. The 3D menu is there? **Leave it on for two minutes.** The first start is a trial: restarted
   sooner, Audi's own menu comes back by itself. To have ours back then:
   [green menu](#how-to-open-the-green-menu), `Main`, `MmiReskin`,
   `4. Turn the 3D menu on (then restart)`, or run the update once more.

That is all. Your model, colour and wheels: main menu, lower right key, "My car".

### How to open the green menu

- Hold **BACK** and the **lower left** of the four keys around the knob, both
  together, until it appears. This is how it opens in an A6 C7.5. (With the
  upper left key it is the red one, for updates.)
- Some owners report that a **long press of MENU** opens it instead. If a service
  screen comes up: `Testmode`, then `Green Developer Menu`.
- Neither works? Then developer mode is most likely off, see [above](#before-you-start).

### A newer version

The same steps with the new zip. Your choices are kept. The 3D menu is on after it, also if
you had turned it off.

## Something is wrong

**Save the logs first, before any restart**: green menu, 13 (12 up to version 0.38), with the card in the
slot. They go to `MmiReskin/results` on the card and hold no VIN, phone data or places.

**Audi's menu back**: green menu, 5, then restart the MMI. Without the green menu: an empty file
named `OFF` (no ending) in the folder `MmiReskin` on the card, and the card in the slot.

| What you see | What to do |
|---|---|
| The green menu does not open | Developer mode is most likely off, see [Before you start](#before-you-start) |
| The green menu has no page `MmiReskin` | The update did not run or was refused. Leave the green menu and open it again, then look into `MmiReskin/result.txt` |
| `result.txt` says `This test build is only for` | Your version is not supported. Nothing stays on the unit. The line above it names your version |
| `result.txt` says that a file is `missing or damaged` | Format the card and copy everything again |
| `result.txt` says the automatic start `could not be switched off` | The card is write-protected: move the little slider on its side |
| Still Audi's menu after the restart | The first start was shorter than two minutes: green menu, 4, then restart; or run the update again. `result.txt` says whether the menu was turned on |
| No `result.txt` at all | The update did not run: start it by hand, see step 2 |
| A fault `B201A00` in the MMI (5F) | Any update from an SD card can leave it. It says that software was changed |

Something else? [Open an issue](https://github.com/mortefer/MMI-Reskin/issues) with your
software version, a photo and the newest file from `MmiReskin/results`.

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
`/mnt/app/eso/hmi/engdefs/mmi-reskin.esd`. The installation also turns
the menu on: one line in the interface's start file, see [Rules](#rules).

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
- One thing of the unit's own is changed, and only while the menu is on: one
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
