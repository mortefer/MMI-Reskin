# Where it stands (2026-12-31)

Read this first in a new session; keep it current. Details are in the other three files of this folder.

## Now

- **Last build: 0.41** (2026-12-31), release v0.41, the latest one on GitHub. All 13 parts of the check passed on it, its Java also against P3634 (1,781 screens) and K3341 (1,777).
  In the owner's car since 2026-12-31: the menus are right again (by their word, no logs yet). So are the arrows in Navigation, the Android Auto view
  and Tone without the driver's side wheels. Open: Tone was slow to appear, opened right after the start of the unit; is it also later on?
- **One package for everybody** since 0.41 (the owner, 2026-12-31): the C7-test zip. The one named K3663 was the same without READ-ME-FIRST and Swdlautorun.txt; it is not made any more
  (`tools/package.py`; changed after 0.41 was built, tried in a copy).
- **Changed since 0.41**: README with a guide for first-time users: known problem, checklist, steps, how the green menu opens (BACK + lower left in the owner's car; a long press of
  MENU reported by others), what to do when something is wrong. The same facts, shorter, in `tools/others/READ-ME-FIRST.txt`: in the zip from the next build on.
  Idea, not decided: the card turns the 3D menu on too, so that nobody needs the green menu and developer mode for it.
  USB sticks: `13` Save logs also writes to `/fs/usb0_0` / `/fs/usb1_0` (`common.sh`); the final script gets 180 s instead of 60 s in the package (`package.py`), so a slower USB copy does not end in error 113. The 180 s timeout was tried in the US K3341 car; saving logs to a USB stick has not been tried in a car.
  **Pop-ups (2027-01-01)**: the volume pop-up and the ventilation/climate pop-ins use our own pictures: the volume strip's nine card pieces and three volume/mute symbols, and the card backgrounds of the climate pop-ins (`8311`, `8315`, `8327`, `8416`). Four new rows in "My car": `Volume style` (`9009`) and `Ventilation style` (`9010`), each `Default`, `Subtle` or `Accent` (`MMIRESKIN_VOLUME`, `MMIRESKIN_VENT`; `Subtle` is quieter and see-through without an edge, `Accent` has the MMI orange edge); `Volume size` (`9011`) and `Ventilation size` (`9012`), each `Small`, `Normal` or `Large` (`MMIRESKIN_VOLUME_SIZE`, `MMIRESKIN_VENT_SIZE`; 60 %, 80 %, 100 % of the stock size, `Normal` by default). The styles and sizes are read when the interface starts, so a change says "after the next restart of the MMI"; the startup log names them (`inner screens: pop-up style ...`, `inner screens: pop-up size ...`). Sizes scale the whole pop-up through its root `Composite` (`Drawable.setScale`), keeping text, symbols and dial together: the volume strip stays bottom-centre; the climate pop-ins have their contents centred in the card (rotary and decorator exactly in the middle, temperature and high/low labels symmetric, background shift removed) and each pair is placed symmetrically and vertically centred on the screen; a failed scale is logged once and leaves Audi's size. `tools/skin_inner.py` draws the three style sets; other styles lie beside Audi's numbers as `8174-subtle.png` etc.; sizes add no pictures, `tools/package.py` still expects 876 files in `out/skin`. Widgets, models, keys and events are unchanged. Checks run here: Java build, `tests/menu.sh` (the four rows, saving them, picture mapping, size reading and placement), a small Java harness with the screen stand-ins for `Popups.apply` on the real volume and climate classes, Python compile, shell syntax, a synthetic run of the drawing functions (48 pop-up files), and a short run of the 3D program on a twelve-row page and a style list (no ASan). `tests/live.sh` could not be finished on this computer just now: the host load was 36 to 40 and its timing guard fired on untouched parts too. Not run here: `tests/skin.sh` and `tests/package.sh` (stock HMI images and fonts / `mib-unit-sim:3` are not on this computer). Not tried in a car; preview pictures made, no package built.
- **In the owner's car: 0.41.** 0.40 before it: one drive of 45 minutes without a hang (InTheCar.md). Its fault, Audi's old pictures in our places, is mended in 0.41, seen in the car.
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
1. `the knob: right is the next entry` = our assumption was right. `... the entry before` = change the starting value of `next` in
   `Knob.java`, or the first click after each start goes the wrong way (promised to the owner for the next build).
2. `prepared <n>: ms, way` and `behind <n>: ...`: what each background costs on the real chip.
3. `drive mode ...`: is the mode in the menu's Car the one that is set?
4. From the US car: which screen lags, and is it gone without smooth edges? In the owner's speed test (0.9) they cost 29-39 against 20-26 pictures/s
   (right after the start, not a clean comparison; the best guess then was 1 ms a picture).
5. From 0.40: `stalled: ...` and `the interface stood still: ...`: when, on which screen, and was it our own work (processor time) or waiting?

## Planned for Saturday, 2027-01-02: the short stalls (the owner, 2026-12-31)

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

- A closer camera in the menu's Telephone scene (35 % fewer triangles).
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
