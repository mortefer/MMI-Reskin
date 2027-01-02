# Where it stands (2027-01-02)

Read this first in a new session; keep it current. Details are in the other three files of this folder.

## Now

- **Last build: 0.46** (2027-01-02), sent to the owner, release v0.46, the latest one on GitHub; not in a car yet. All 14 parts of the check passed on it.
- **0.45** (2027-01-02), sent to the owner, release v0.45; not in a car yet. All 14 parts of the check passed on it.
- **0.44** (2027-01-02), sent to the owner, release v0.44; not in a car yet. Replies posted on issues #2 and #3, both still open. All 14 parts of the check passed on it.
- **0.43** (2027-01-02), sent to the owner, not released on GitHub; in the owner's car since that day. All 14 parts of the check passed on it.
- **0.42** (2027-01-02), sent to the owner, not released on GitHub; in the owner's car since that day: **its lights are not told there** (InTheCar.md). All 14 parts of the check passed on it.
- **0.41** (2026-12-31), release v0.41. All 13 parts of the check passed on it, its Java also against P3634 (1,781 screens) and K3341 (1,777).
  In the owner's car since 2026-12-31: the menus are right again (by their word, no logs yet). So are the arrows in Navigation, the Android Auto view
  and Tone without the driver's side wheels. Tone was slow only in the first start after installing, by the logs of 2027-01-02.
- **One package for everybody** since 0.41 (the owner, 2026-12-31): the C7-test zip. The one named K3663 was the same without READ-ME-FIRST and Swdlautorun.txt; it is not made any more
  (`tools/package.py`; changed after 0.41 was built, tried in a copy).
- **New in 0.46:** the installer takes K2587, K2568, P3236 (Europe), K3334 and P3327 (US) too, by the owner's wish (2027-01-02). **Not one of them was seen, not even on a
  computer**; README.md and READ-ME-FIRST.txt say so. Who reports one: ask for the logs and, if it can be had, the firmware.
  Passed: package (all 14 parts, with each of the twelve names).
- **Also new in 0.46: K2519 (Europe)**, fits as it is (Design.md, "Other C7 trains"); README.md and READ-ME-FIRST.txt name those that do not work (K0539, K0538, P0040, K1006).
- **`tests/train.sh` could not see what a train lacks, mended 2027-01-02:** `Refs` looked into K3663's own classes first. Again with the train's first: K3663, P3634, K3341, K2589, K2570, K3324
  (and K1006) 3,727 uses, none missing; K0539, K0538, P0040 nine, the light fields.
- **New in 0.45:** the installer takes K2589 and K2570 (Europe) and K3324 (US) too (the owner's yes, 2027-01-02); studied in Design.md,
  "Other C7 trains". `Page.java` knows the lower right key by its name there (`skSEAsia`), or our settings page would not open. None of the three was in a car: a tester is needed, above all
  for K2589 or K2570, whose graphics files are others than in any car so far.
  Passed: menu on K3663, K2589, K2570 and K3324 (261 each), package (all 14 parts, each new version installed and taken off without a trace).
- **What each family of cars tells about its lights** is in [Lights.md](Lights.md), for the menu on other cars.
- **New in 0.44: the installer copies all files at once** (issue #3, 2027-01-02). An RS 6 with P3634: 0.41's final script was cut off at 60 s with 180 of 851 files copied, no script among them, so the green menu said
  "script not found". It started a program or more for each file; 0.42 raised the limit to 180 s (svintit), which would still have been tight with 926 files. Now one `ls`, one `awk`, one `cp`: in the stand-in unit
  under 1 s instead of 32 s. The idea is the reporter's, whose own version of it worked in that car (their words): **the first car with P3634**. `result.txt` says at once that it has started, so an old result
  cannot be taken for a new one. New tests in `tests/package_in_unit.sh`: few programs, cut off in the middle, no list, a file missing. Ours has not been tried in a car. Issue #2 asks for installing from USB: not tried, a tester is needed.
- **Also new in 0.44** (changed since 0.43; not in the car yet): **the low beam goes with the lighting of the buttons** (`Real.java`; the owner's yes, 2027-01-02), as 0.43's own signal for it is most likely never filled in by
  K3663. Buttons dark: the daytime strip, no glint (not behind the lists, where the car is a still picture). **The switch at Off shows the strip, too**: nothing tells it from Auto by day (Design.md).
  **The touch pad turns the car** (the owner's yes, 2027-01-02) at Car in the main menu, on "My car" and in drive select, and it goes back by itself after 5 s: Design.md, last part. New: `Turn.java`, `src/turn.c`, `tests/turn_check.c`.
  Passed for both: move, menu (all nine parts), same, live, live_car, station, draw, threads, the unit's compiler; on P3634 and K3341 every class and method used is there. Nothing of it tried in the car.
  **Off shows the strip too: the owner's yes** (2027-01-02). **Where the time of a picture goes** (their yes): `menu.log` says it each time the menu closes, `a picture of the menu, on average: ...`: drawing, the chip, handing over, resting.
  Evaluated, not built: leaving out the car's far side (Design.md, "Ideas not built").
  **The wheels seemed to run backwards while driving** (the owner, 0.43): they turned the right way, but 53 to 70 degrees from one picture to the next at 11 to 14 pictures a second, and the spokes look the same
  after 36. Now slower, and never more than 14 degrees a picture (`anim.c`). Passed: move, menu, same, live, live_car. Log: `the buttons are lit: night`, `the buttons are not lit: day`.
  Found with it: high beam, signals and brake cannot be had in a C7, and not by coding either: the unit's own signal table for these cars leaves them out (Design.md, "Read in the radio processor's own program").
- **New in 0.43** (changed since 0.42): **the first click in the main menu after a start went the wrong way** (seen by the owner in the car, 2027-01-02). The 3D engine counts a right turn as the entry before;
  `Knob.java` assumed the next one until the first click showed it. The starting value is turned round, and so is the stand-in engine in `tests/menu.sh`: with the old value it shows the same
  fault. Passed: menu, all nine parts.
  **Lights from a second source, as far as there is one** (the owner's yes, 2027-01-02): low beam from `DSIGeneralVehicleStates`, if the car tells it; the reversing lights, which it does tell; the wheels
  turn back in reverse also when the lights are not known. The study: Design.md, "Where else the car might tell its lights". Turn signals: no other source found.
  Passed: move, live_car, menu, same, cars, live, station, draw, threads, the unit's compiler; on P3634 and K3341 every class and method used is there.
  Nothing of it tried in the car.
- **New in 0.42** (changed since 0.41): README with a guide for first-time users: known problem, checklist, steps, how the green menu opens (BACK + lower left in the owner's car; a long press of
  MENU reported by others), what to do when something is wrong. The same facts, shorter, in `tools/others/READ-ME-FIRST.txt`: in the zip from the next build on.
  **Installing turns the 3D menu on** (the owner, 2027-01-02), also over a version where it was off: so the card brings it back without the green menu and developer mode (`final/setup.sh`).
  A start file that is not as expected: installed, the menu stays off, `result.txt` says why. The phone app does not run `setup.sh`: there a first installation stays off as before.
  **Telephone in the main menu: the camera is closer** (the owner, 2027-01-02): 35 % fewer triangles with the allroad (39,311 to 25,347), 31 % with the RS 7, counted on the computer.
  Looked at, not done: the radio's waves drawn over the car. It would paint 67,000 points for each picture instead of 40,000 (the chip skips what the car hides). Telephone's waves are on top already.
  Passed: cars, same, station, drawn with a browser's OpenGL ES on the Mac because Docker did not answer; the installer by hand against a stand-in folder (first time, again, turned off and
  again, removed, odd start file, other train). The changed `tests/package_in_unit.sh` in the stand-in unit: passed, every part (one fault was the test's own, mended). Nothing of it tried in the car.
  **The second line under "Car" (the drive mode) was hidden by the clock bar** (the owner, 2027-01-02): the name is a little smaller and both are higher, for every entry and in drive select (`src/scene.c`).
  **The bar with the clock in our look** (their yes to the pictures, 2027-01-02): our font, flat and dark with a thin line, grey icons without frames; on every screen, also over the map. Audi makes the bar before our font is in, by the
  code; `Screens.registerWidget` gives it ours when the first screen borrows it. To be looked for in the logs: `our font in the bar with the clock`. Still Audi's: progress bars (media, updates, Google), Asian signs, a second phone's import, charging.
  **The car's height in drive select** (the same yes): our card with five bars, 10050 to 10070. Another build's picture, or one of ours missing: Audi's stays, all of it.
  Passed for the three: menu, skin (with the new `BarCheck`), P3634 and K3341 (`tests/train.sh`), same, cars, station. `tests/skin.sh` and `tests/train.sh` run their parts at once now. Nothing of it tried in the car. Pictures: 899 (`tools/package.py`).
  **The real car's lights on the 3D car, and wheels that stand and roll with it** (the owner's idea, their yes to the pictures, 2027-01-02): Design.md, "The real car's lights". Whether the
  values come in a real car is not known; if not, all stays as it was. The log names the lights seen, never the speed. New: `src/drive.c`, `Real.java`, `tests/move.sh`, `tests/live_car.sh`.
  How the Java and the 3D program talk is written down in Working.md (the owner's wish).
  Turn signals run from the middle of the car outwards, in front and behind, on every car (the owner, 2027-01-02: so it stays, no choice in "My car").
  Passed: move, live_car, live, menu (new part `car`, through Audi's own dispatcher), threads (its stand-in for the graphics first lacked a call), draw, station, same, cars, shaders, the unit's compiler; on P3634 and K3341 every class and method used is there.
  Nothing of it tried in the car.
  USB sticks: `13` Save logs also writes to `/fs/usb0_0` / `/fs/usb1_0` (`common.sh`); the final script gets 180 s instead of 60 s in the package (`package.py`), so a slower USB copy does not end in error 113. The 180 s timeout was tried in the US K3341 car; saving logs to a USB stick has not been tried in a car.
- **In the owner's car: 0.41.** 0.40 before it: one drive of 45 minutes without a hang (InTheCar.md). Its fault, Audi's old pictures in our places, is mended in 0.41, seen in the car.
- **A third car: an RS 6 C7.5 with P3634** (MU 0910, 2027-01-01, issue #3): the 3D menu and the green menu work, with 0.41 and its installer changed. So all three trains we take have run in a car.
  By its owner's words, no logs of a drive. Their wish: their own wheels, which are not among the five.
- **A second car: a US C7.5 with K3341** (2026-12-31): works, now and then a little slow, no other faults. By words only: no logs, the
  version was not said (0.39 was announced), whether smooth edges were on is not known. Its owner's wishes: wheels and colours.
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
- **New in 0.41** (nothing of it tried in the car yet):
  - **Tone, in the main menu and as a screen: the two wheels of the driver's side are not drawn** (the owner, 2026-12-31); through the bonnet one saw the front one. They fade
    on the way there (`far_` in `src/scene.c`). Also with other wheels chosen. Related checks passed: same, station, cars, threads, live, draw, shaders, the unit's compiler.
  - Android Auto: the camera inside the car stands further back (.85 instead of .36 in the file's lengths, a third of a metre in life; the owner chose B of three pictures, 2026-12-31), so that the dash's coarse pictures are
    drawn smaller. In the main menu and behind the lists. The way in through the window is a new curve: with the old one the camera came within .03 of the interior; now .20, as before,
    in all nine cars. Related checks passed: cars, same, station, live, the unit's compiler.
  - Navigation: the tips of the route's arrows point to the pin (the owner, 2026-12-31). They ran there already, but pointed back at the car; one sign in `FS_ROUTE`. In the main menu
    and behind the lists. Related checks passed: same, station, shaders, the unit's compiler.
  - **Audi's old pictures in our places: mended** (0.40 in the owner's car, 2026-12-31: Tone, Telephone, Setup MMI; photo and logs; their yes to the fix). No picture had failed
    to load, by the log. Audi's `ResourceManager` keeps for good the loader it finds when the first picture is asked for; asked before `Skin.pictures()` swapped it, every
    picture was Audi's until the next start. Ours is now put in there too (`Skin.remembered`), and what was kept beside the memory is forgotten (`Pictures.forget`). The log then says
    `the interface had asked for a picture before us`: **to be looked for in the first logs of 0.41**, for that it came first in the car is concluded, not seen.
  - A picture of ours that cannot be read is tried again after 10 s, three times in all, instead of being Audi's until the next start; `could not read picture N, try 1` in the log.
    Checked: the tests ask through Audi's own ResourceManager now, and 0.40's code fails them (Tone, Telephone, media library: none of ours). Passed: skin, menu, train for P3634 and K3341.
  - **The station logos go into the testers' zip too** (3 to about 21 MB), with a notice: `NOTICE` (in the zips `MmiReskin/notice.txt`), README, READ-ME-FIRST, a line in the green
    menu page. The owner's decision, 2026-12-31. The notice's address is the repo's issues page: only good while the repo is public.
    An owner who wants a logo out: `tools/logos_out.txt`. Checked in a copy: install, menu, others of the package; the logo file is the same as in 0.40 while that list is empty.
    The one check that wanted no logos in that zip now wants them together with the notice.
- The repo is public since 2026-12-31. Releases before 0.41: v0.37 and v0.32 (pre-releases). 0.38 to 0.40 were not released.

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
1. `the knob: right is the entry before`: so it is in the owner's car, and assumed after 0.42. `... the next entry` in another car: there the first click after a start goes the wrong way.
2. `prepared <n>: ms, way` and `behind <n>: ...`: what each background costs on the real chip.
3. `drive mode ...`: is the mode in the menu's Car the one that is set?
4. From the US car: which screen lags, and is it gone without smooth edges? In the owner's speed test (0.9) they cost 29-39 against 20-26 pictures/s
   (right after the start, not a clean comparison; the best guess then was 1 ms a picture).
5. From 0.40: `stalled: ...` and `the interface stood still: ...`: when, on which screen, and was it our own work (processor time) or waiting?

## Planned for Saturday, 2027-01-02: the short stalls (the owner, 2026-12-31)

With 0.41 the interface stood still for 3.9 s once, on leaving the main menu (InTheCar.md, 2027-01-02): the log should also name the entry that was pressed.
Nothing of it is written yet. Read from the logs of the 45 minutes with 0.40 (InTheCar.md):
- The 3D program: 14 stalls, 0.45 s at the most, 5 to 15 ms of our own processor time in the worst of nearly each line (60 ms once): waiting, not computing. On three
  of the four list screens the slowest picture (0.15 to 0.24 s) was well shorter than the stall (0.37 to 0.44 s): part of the wait is outside drawing.
- Probable for some, not proven: `keep_logs` (`common.sh`) makes `/mnt/app` writable and writes once a minute if there is a new line, while the loop
  in `src/live.c` reads `/mnt/app/mmi-reskin.conf` once a second (`settings_read`). Stalls at 448, 509 and 569.5 s fit that beat, and each stall
  writes the line that makes the next save. The others show no beat, some saves went without a stall, and at 2637 s no save was due.
- The interface: 15 stalls, 0.35 to 1 s, once 1.5 s; our picture had no stall then, so not the whole unit. One job on its thread, or all of Java
  (clearing memory)? Not in the log. None of this explains the hang: Audi's guard needs 20 s.

To do:
1. The 3D program reads its settings from a copy in `/tmp`, not from the flash. Everything that writes the settings (`set.sh`, installer, green
   menu, phone app) has to reach that copy. The logs go on outlasting a restart.
2. The log says where a stall was: drawing, waiting for the chip (swap), reading the settings, during a save. For the interface: did all of Java
   stop (our own thread late as well) or one job only?

## Offered, waiting for an answer

- Deleting the pre-release v0.32 (it has the pop-up fault).

## Parked: only when the owner says so

- Other platforms, RS3 / A3 8V (P5089) first: see "Other Audis" below.
- Not covered, nobody asked: we go on drawing behind the reversing camera (how to know that it is on, is not known).
- More ideas: Design.md, "Ideas not built".

Turned down: still pictures or a pre-rendered car behind the lists ("we are advertising that this is our feature"), our settings on
another project's page.

## Other Audis (study of 2026-12-30, nothing built, nothing run on a unit)

- A3 8V, Q2, Q7 4M, A4/A5/Q5, TT/R8 have Audi's newer "evo" interface (`de.esolutions.hmi.widgets.audi.evo`); the classes we hook
  into do not exist there. `java/` would be written anew. The C program, installer and tests are a base to adapt.
- Its main menu: `evo.widgets.MainWizardController`, with a public `setRenderer`, `getSlots`, `getFocusCursor`; drawn by
  `MainWizardRendererHigh`. `lsd.sh` takes jars as on K3663. Looks possible, unproven.
- Eleven trains share that menu class with P5089 (among them ER P5088, P5098, P5099); AUG22 and Q7 differ a little.
- The car: `CARMENU_AU37x.kzb` are plain A3 bodies, no RS3 found; another tree (`/Prefabs/AU373_PA/...`) and PNG pictures instead
  of ETC1, so the loader needs both. The shader compiler is another file: check the shaders with it.
- P5098 shows the whole MMI in the cockpit: another screen, not a copy of the A3's.
