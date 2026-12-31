# Where it stands (2026-12-31)

Read this first in a new session; keep it current. Details are in the other three files of this folder.

## Now

- **Last build: 0.40** (2026-12-31), all 13 parts of the check passed, its Java checked against P3634 and K3341 too; sent to the owner. Neither 0.39 nor 0.40 has
  been driven in their car yet: the last word from there is 0.35 (16 minutes, no freeze) and "last 3 runs ok" on the evening of 2026-12-30.
- **A second car: a US C7.5 with K3341**, a friend of the owner, 2026-12-31: "I got working it's super cool, a little laggy
  sometimes ... no other issues there I just wish I could change the wheels and colors". By their words only: no logs, which
  version was not said (0.39 was announced), and whether smooth edges were on is not known. The owner has asked them to turn those off.
- **New in 0.40**:
  - Smooth edges are off unless chosen (`src/menu.c`, `Page.java`, `common.sh`). Who has a settings file keeps what it says:
    installing writes all seven lines, so everybody who has had 0.39 or older in the car keeps them **on** until they turn them off.
    Related checks passed (menu, live, settings part of the package); not the full run.
  - READ-ME of the testers' zip and README: it has run in two cars.
  - READ-ME of the testers' zip: the freeze, 3D menu off while driving, smooth edges off, and where model and colour are chosen
    (the owner's yes, 2026-12-31).
  - Stalls are in the logs (the owner's yes, 2026-12-31): `stalled: ...` in the 3D program's (`stalls()` in `src/live.c`, from 0.35 s, with our
    own processor time in it), `the interface stood still: ...` and, while it lasts, `the interface does not answer, for 3 s now` in the java log
    (`Pulse.java`). Related checks: `tests/menu.sh`, `tests/live.sh`. Not in a car yet.
  - **A hint in the main menu**, over "My car": "Choose a colour, BACK: not now" (the owner's idea and yes, 2026-12-31). At each start while the colour is
    silver and "My car" was never opened, at five starts at the most (a start counts after 3 s of it, or with BACK). A visit to "My car" ends it for good, also with silver.
    Related checks passed (menu, live, station, draw, same, shaders; settings, install, menu, others of the package). `HINT` in the settings file, 0 to 5; menu file: `shown` 5. Who chose silver before 0.40 sees it until the first visit.
  - **Wheels** (the US owner's wish; film `pictures/wheels-screen.mp4` in Tooling approved by the owner, 2026-12-31): a row in "My car", the camera goes to the
    front wheel, a ring of five: as the car has them, A6 / allroad, S6 / A7 / S7, RS 6, RS 7. `WHEELS` in the settings file (nine lines now). Design.md, "Other wheels".
    Not in the green menu. New designs would mean drawing our own.
  - **Less painting in the menus** (the owner's wish, 2026-12-31): the car is drawn first, so background, floor and its mirror image are not painted where it hides
    them. 2.74 instead of 3.34 times the screen on average over 15 scenes (counted on the computer), not one dot different. Not with smooth edges on: there
    the order stays. What it brings in pictures per second only the car can say.
    Related checks for both: menu, live, threads (with a part for the wheels), same, station, draw, cars, shaders, the unit's compiler, libs; settings, install, menu, others of the package.
- **Changed since 0.40, in no build yet**: nothing.
- The repo is private. Releases there: v0.37 and v0.32 (pre-releases). 0.38 to 0.40 were not released.

## The open worry: the hang

On 2026-12-30 the owner's MMI froze on the radio screen, with ACC and brake guard faults, and restarted by itself. No logs exist, the
cause is **unknown** (InTheCar.md). Suspects: smooth edges (on then), the pop-up fault up to 0.32 (mended in 0.33), load on the chip
that the whole interface shares. Since then: less drawing (0.35, 0.38), logs that outlast a restart (0.36, 0.37), smooth edges off.
**A lead (read in Audi's code, 2026-12-31, not proven for that evening)**: when one job on the interface's thread takes 20 s, Audi's own
guard (`HMIEventDispatcher`, `ErrorManager`) writes an error report and restarts the unit (`rebootSystemCritical`). That fits "froze, then
restarted by itself". The report is a zip (`error_<7 digits>-<3 digits>.zip`, at most 20 are kept) with what every thread was doing, in the folder that `lsd.sh`
calls `$LOGFILES_DIR` (Audi's default: `/eso/hmi/errlog/`); where that is on this unit is not known yet. If one from that evening is still there, it names the
culprit. Careful: its `Pidin.txt` and `Env.txt` hold the java command line (VIN, IMSI): take out the threads only.
Until it is understood or many drives have gone well:
- the 3D menu is to be off while driving, for testers without exception; tell every new tester about the hang and the smooth edges.
  The READ-ME in the testers' zip says both from 0.40 on.
- we do not push builds at testers. The owner may hand the C7-test zip to somebody, and has.

## To ask, to read, after the next drive

What to look at is in InTheCar.md, per version. First of all, from the logs of 0.39:
1. `the knob: right is the next entry` = our assumption was right. `... the entry before` = change the starting value of `next` in
   `Knob.java`, or the first click after each start goes the wrong way (promised to the owner for the next build).
2. `prepared <n>: ms, way` and `behind <n>: ...`: what each background costs on the real chip.
3. `drive mode ...`: is the mode in the menu's Car the one that is set?
4. From the US car: which screen lags, and is it gone without smooth edges? In the owner's speed test (0.9) they cost 29-39 against 20-26 pictures/s
   (right after the start, not a clean comparison; the best guess then was 1 ms a picture).
5. From 0.40: `stalled: ...` and `the interface stood still: ...`: when, on which screen, and was it our own work (processor time) or waiting?

## Offered, waiting for an answer

- Deleting the pre-release v0.32 (it has the pop-up fault).
- A GitHub release of 0.40 (pre-release, the C7-test zip): asked the owner on 2026-12-31.

## Parked: only when the owner says so

- A closer camera in the menu's Telephone scene (35 % fewer triangles).
- Other platforms, RS3 / A3 8V (P5089) first: see "Other Audis" below.
- Station logos for everybody. Checked 2026-12-30: public catalogues give a right, usable logo for about one station in five, and
  the unit maker's set is not ours to ship; a line that the logos belong to the stations does not change that (asked 2026-12-31). Own coloured tiles with the
  name were offered again, a picture first; or everybody makes the file with `tools/logos.py` from their own copy of the update.
- Not covered, nobody asked: we go on drawing behind the reversing camera (how to know that it is on, is not known).
- More ideas: Design.md, "Ideas not built".

Turned down: still pictures or a pre-rendered car behind the lists ("we are advertising that this is our feature"), our settings on
another project's page.

## Before the repo goes public (the owner decides the day: "when we test everything")

1. GitHub still serves the commits from before the clean-up of 2026-12-30 by their id: delete the repo and create it again under the
   same name, push, upload the release again. Only with the owner's yes. Never push the old history (a bundle of it lies outside).
2. "Source: ... (not open yet ...)" in `tools/others/READ-ME-FIRST.txt`.
3. Read the docs once more for names, places, quotes from chats. `CLAUDE.local.md` is not in the repo and stays out.
4. Remind the owner of the YouTube text with the link.

## Other Audis (study of 2026-12-30, nothing built, nothing run on a unit)

- A3 8V, Q2, Q7 4M, A4/A5/Q5, TT/R8 have Audi's newer "evo" interface (`de.esolutions.hmi.widgets.audi.evo`); the classes we hook
  into do not exist there. `java/` would be written anew. The C program, installer and tests are a base to adapt.
- Its main menu: `evo.widgets.MainWizardController`, with a public `setRenderer`, `getSlots`, `getFocusCursor`; drawn by
  `MainWizardRendererHigh`. `lsd.sh` takes jars as on K3663. Looks possible, unproven.
- Eleven trains share that menu class with P5089 (among them ER P5088, P5098, P5099); AUG22 and Q7 differ a little.
- The car: `CARMENU_AU37x.kzb` are plain A3 bodies, no RS3 found; another tree (`/Prefabs/AU373_PA/...`) and PNG pictures instead
  of ETC1, so the loader needs both. The shader compiler is another file: check the shaders with it.
- P5098 shows the whole MMI in the cockpit: another screen, not a copy of the A3's.
