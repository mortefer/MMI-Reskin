# MMI-Reskin

A modern main menu for the Audi A6/A7 C7.5 head unit (MIB2 High), private.
The car stands in the middle of a ring of icons and turns with the knob, with
its own light and scene for each item. **Only the main menu**: the menus
behind it stay stock for now.

A project of its own: it shares nothing with MIB Cluster Map, in the car or on
the card.

## Where it stands

1. **3D speed test (now)**: shows the allroad on the centre screen for a
   minute and measures how fast the unit draws it. It changes nothing of the
   stock menu and starts only when asked.
2. Plain icons in place of the stock main menu, with a way back.
3. The whole menu.

## The 3D test in the car

For MHI2_ER_AU57x_K3663 only; the installer refuses any other train.

**Install**: unzip `out/MMI-Reskin-3D-test-<version>-K3663.zip` onto the card.
Its `metainfo2.txt` takes the place of another package's (ClusterMap's):
rename that one first and put it back afterwards. Then the software update as
usual, and a restart. `MmiReskin/result.txt` on the card says how it went.

**Run** (parked, knob left alone): green menu, MmiReskin, 1 or 2. Or over SSH:

    ssh mib 'sh /mnt/app/mmi-reskin/run.sh'          # or run.sh smooth
    ssh mib 'sh /mnt/app/mmi-reskin/result.sh'

It ends by itself after about a minute; a guard ends it when it hangs. The
result is also on the card, in `MmiReskin/results/`.

**Bring the picture back at once**:

    ssh mib 'sh /mnt/app/mmi-reskin/stop.sh'

Nothing starts by itself, so a restart of the unit always ends it too.

**Remove**, any of these:

    ssh mib 'sh /mnt/app/mmi-reskin/uninstall.sh'
    # by hand, should the script be missing:
    ssh mib 'mount -uw /mnt/app; rm -rf /mnt/app/mmi-reskin /mnt/app/eso/hmi/engdefs/mmi-reskin.esd; mount -ur /mnt/app'

or green menu, MmiReskin, 4; or put an empty file named `UNINSTALL` in the
`MmiReskin` folder on the card and run the software update again.

What it puts on the unit: the folder `/mnt/app/mmi-reskin` and the menu page
`/mnt/app/eso/hmi/engdefs/mmi-reskin.esd`. Nothing else is changed.

## Rules

- Nothing of Audi's goes in here: no 3D files, pictures, fonts, jars or
  decompiled code. The program reads the car from the unit's own
  `/eso/content.kzb`, in the car.
- Every package can be removed three ways: in the green menu, with the card,
  and with one SSH command.

## Building and checking

    ./build.sh                                  # program and card package, in out/
    tests/draw.sh <content.kzb> <folder>        # the same program on a computer: pictures, memory, leaks
    tests/memory.sh <content.kzb>               # memory over a run of the real length
    tests/package.sh                            # installs and removes the package in a stand-in unit

`tests/` needs the images `mmi-reskin-mesa:1` (tests/Dockerfile) and
`mib-unit-sim:3` (from clusterMapPrj's tests/unit_sim). The unit's program
itself cannot run on a computer: how fast it is shows only in the car.
