# The look, the ideas and what we know

Written 2026-12-29 so that the work can go on from here by itself. Pictures and
videos stay out of this repo (they show Audi's model); they are in
`Tooling/mmi-reskin/` beside it, see the end.

## The idea

The stock main menu is flat and still. The new one is the car itself, in 3D, in
the middle of a ring of icons. Turning the knob turns the ring and the car, and
every entry has its own light and does something with the car. The car shown is
the car it runs in, taken from the unit's own 3D file. We start with the allroad.

Tried as pictures first: cards, tiles, list with a live panel, 3D. 3D won.

## The look

- 800 x 480. Nearly black background (`#050609`), tall thin light strips behind
  the car in the entry's colour, a dark shiny floor with the car's reflection.
- The car stays **silver**; only light and strips take the entry's colour.
- The ring lies flat around the car. The entry in front is big, in a coloured
  disc with a glow; the others are small and fade outwards (rule 11).
- Under the ring: the name (bold, 30 px) and one line of small grey text.
  Later that line is live: song, station, "Connected". At the top: small status.
- Fonts: Roboto and Material Symbols Rounded (both free), baked by
  `tools/bake_font.py`. Audi's own font is not used.

## The scenes

| Entry | Icon | Colour (RGB) | What happens | While the knob rests |
|---|---|---|---|---|
| Car | directions_car | that of the mode | since 0.38 the drive mode that is set, as in drive select, its name below (the user: "not only about the engine but mostly about the suspension, handling, lights"). A car without drive select: the bonnet opens, a V6 TDI under it | as in drive select; light runs along the pipes |
| Telephone | call | 60 205 130 | camera close to the driver's window (closer since 0.42), waves at the seat | waves go on |
| Audi connect | public | 70 150 255 | a globe of points rises over the antenna | it turns, data runs up |
| Android Auto | smartphone | 90 220 170 | flight along the side and in through a front door's window to the MMI screen rising from the dash | the map on it drives on |
| Navigation | navigation | 60 120 255 | the car drives a blue route to a red pin | wheels turn, road runs |
| Media | music_note | 255 45 75 | a ring of equaliser bars around the car | bars play |
| Radio | radio | 255 150 50 | camera to the roof antenna, waves from it | waves go on |
| Sound | graphic_eq | 165 95 255 | see-through car, speakers light up | speakers beat |
| Any other | | | camera to the grille (rule 10) | |

The engine, globe, bars, pin, map and speakers are our own shapes, made in
`src/scene.c`: Audi's model has no engine.

## The user's rules

1. **It works while turning fast too.** A scene starts at once with its entry and
   never waits or queues. Each entry has its own effect level (quick) and camera
   level (slower), all blended, so fast turning mixes scenes. Ring and name follow
   the knob at once, the car catches up (springs in `src/anim.c`).
2. **While the knob rests, the scene loops** until it is turned on.
3. **The main menu first, then the screens behind it** (since 0.17). They are to look as drawn, not nearly so ("I want it
   to look as you draw it").
4. **Everything can be removed cleanly**, with the card, over Wi-Fi, from the
   phone app, also when it is broken.
5. Run every check, memory too, before a build goes to the car; but only once, when the iteration is done (2026-12-31).
6. A picture or video first; build once it is liked.
7. The zip chosen in the phone app decides which software the app is about, so
   it can go into the public app later. It is in the public app since its 0.8.2.
8. **The stock menu is to be replaced, not shown first.** It is only the way back when ours fails.
9. A loading screen: the empty stage while the car is loaded. Smooth edges are off unless chosen (after 0.39; "stay on" before the hang). Icons 1.25 times the first size
   (1.5 was too big). More entries to be seen than the two neighbours.
10. **Entries we do not know** (people add their own, such as MIB custom): the camera goes to the grille, with the
    entry's own name (user's idea, picture approved). There may be several side by side (`Anim.plain`).
11. Icons: chosen and first on each side 100 %, second 70, third 40.
12. In the user's car every test starts with the unit freshly on: a first run is always disturbed, never compare it with
    a later one.
13. A part of an approved picture that a version leaves out is asked about before, not told after (0.18 had no logos).
14. Only finished pictures are shown, never working sheets of the unit's own pieces.
15. Backgrounds behind the inner screens: liked, but well faded, so they never fight with the text.
16. What is chosen is never boxed as Audi does it (the user hates that): rings as in the main menu, lit rows.
17. Audi's live 3D car stays on the car pages, with all it does. Drive select is the one exception (0.24): there our car and
    ring stand in for it, and everything else on that page stays.
18. Nothing stands still: drive select has a camera angle for each mode and wanders slowly.
19. The model does what the car does where the car tells us (height, since 0.24).
20. The camera flies into the car through a side window, never through the windscreen.
21. Screens nobody photographed get the look too, found through the firmware.

## Ideas not built

- **A calm mode** (the owner, 2027-01-02, for the future): less flashy, calmer, more strict. To choose in "My car". Might draw less too, not measured. Pictures first.
- Slow the loop down after a minute without the knob (saves the chip). Unanswered.
- Bars that follow the real music: not known whether the unit lets us hear it.
- Live second line: song, station, phone's name, next turn.
- Other platforms (A3, A4, Q7): their 3D files not looked at.
- Offered 2026-12-30, not chosen yet: the menu's car mirrors the real one (doors, lights), its paint and wheels, a welcome scene, a
  glow in the drive mode's colour elsewhere, a glow from the album cover, an evening look.
- **Leaving out the car's far side** (the owner's question, 2027-01-02: doors and wheels on the other side, the rear seen from the front). Evaluated, not built. What is hidden already costs no painting: back faces
  are skipped by the chip, and the body is drawn before what is behind it. Left is the work on the corners. Counted on the computer with the allroad in 17 views, every 80 cm block that shows not one point: 19 to 40 % of the
  car's triangles in view, mostly 23 to 31; the wheels alone at most 3,500 of 39,000. That is the most it could bring, by 0.6's and 0.9's numbers some 3 ms a picture. Telephone lost a third of its triangles in 0.8 and no gain was seen in
  the car. It would also need a list for every direction now that the car can be turned, and a wrong one shows holes. First find out where the 70 to 90 ms of a picture in the menu go.
- Small rings with a boxed name over a playing title and during a call: still Audi's way, not done.
- Info and breakdown call: a scene of their own; for now they get the grille, like all unknown ones.

## The steps

1. Speed test in the car: done, 20 to 39 fps.
2. Make heavy scenes lighter: goes on, see Speed.
3. The knob add-on, one line in the unit's `lsd.sh`: done, runs in the car.
4. The live menu over the stock one: **done, comes by itself in the car since 0.14** (2026-12-29).
5. The inner screens and the other eight cars: made (0.17 to 0.23). Drive select with our car: made (0.24).
6. Live car behind every list, our own page, less load on the chip, rings that turn with the hand: made (0.25 to 0.39).
7. A zip for P3634 and K3341, without the logos: done (0.29); both run in a car (K3341 2026-12-31, P3634 2027-01-01). K2589, K2570 and K3324 since 0.45, not in a car yet. K1006 needs a Chinese font first.
8. **Now**: [Status.md](Status.md).

## How the unit does it

- **Graphics**: Tegra 3, OpenGL ES 2.0, driver 17.42.02; about 1,130 MB free.
- **Our window**: id 5, screen setup 99: `dmdt dc 99 5`, `dmdt sc 0 99`; the old
  setup's number is read before and put back after (24 on the user's car).
- **Shaders** are compiled in the unit by `libcgdrv.so` in `/root/lib-target`.
  It must be in `LD_LIBRARY_PATH`. If not, every shader fails with an empty
  message. That stopped 0.3 in the car.
- **3D file**: `/eso/content.kzb`, 50.6 MB, Kanzi. Directory big-endian from 0x3c;
  models under `/Scenes/AU57x_*_PA_Geometry`, one ETC1 picture each. `src/kzb.c`
  reads it in 0.2 s in the car.
- **Free memory** is the size of `/proc`.
- **The stock menu** is Java (`SystemScreenBag1.mainGroupsWizard`, screen 1): knob,
  selection, labels and events; only its icons are painted by the 3D engine.
- **Hearing the knob**: the 3D engine answers every turn with an
  `Engine3DCallbackEvent`: function 20000, param1 = the entry, param2 = the turn's
  number; 20001 pressed, 20002 released. We stand between menu and engine (The knob).
- Entries: 1002 charge, 1003 car, 1004 telephone, 1005 connect, 1006 info,
  1007 navigation, 1008 media, 1009 radio, 1010 sound, 1011 breakdown,
  1012 smartphone, 1013 CarPlay, 1014 Android Auto.
- Our Java there must get along with other add-ons' starters, be class version 46 and
  hold no StackMapTable.
- **How the stock menu is built** (`SystemScreenBag1`): the screen (id 1) holds a `BorderWidgetD4`, that holds the ring
  (`WizardWidget3D`, 13 buttons, label mode 1: all names; 3: none). The screen setup is a fixed number, 24 = {16, 41}.
- **How a screen opens**: `ScreenManager.connectScreen` calls `connected()` (it hands the 3D engine the entries), only
  then makes the screen the current one, and later draws it. `HWGManager.swapBuffers` switches the setup when the
  number it wants is not the one on the screen.
- **How the interface starts** (`HMITerminalImplMIBHigh3D.start`): `-Dshow3D=true` in `lsd.sh` makes it build its 3D
  engine (`KanziApplication`) at once. Connecting that to `/dev/kanzi` writes a log line through `KanziUtil`: our code
  starts there, some 7 s before the first screen opens. A screen takes the engine from the static field
  `ScreenWidget3D.engine3D` and asks for one only when it is empty, so what we put there first is what it uses.
- **Screen setups**: a list of windows from top to bottom. 0 = {16}: the menu's window alone. `dmdt dc` adds one, the
  interface can switch to it as to its own. `dmdt gs` tells which is on.
- **The clock bar** covers 432 to 479 of 480, the soft keys the top 65.

## Testing without the car

`tests/all.sh` runs everything at once in about a minute. The unit cannot be run
whole on a computer: its system and graphics chip are not to be had. So each part
is checked against the real thing where there is one:

| Check | What is real | What is not |
|---|---|---|
| `libs.py` | all libraries of the unit's software, our program, `run.sh`'s path | nothing is run |
| `shaders.sh` | the unit's own shader compiler | the chip |
| `draw.sh`, `memory.sh` | our source, the unit's 3D file | drawn by Mesa, not by the Tegra |
| `package.sh` | our scripts, the unit's shell version | its programs are fakes |

`libs.py` run on 0.3 gives one failure, `libcgdrv.so`: the very one from the car.
**Not covered: speed, and faults in the Tegra driver itself.**

Its unit folder: stage 1 (`mifs-stage1.img`: zlib from 0x800, then an image at the
`imagefs` with flags 4), stage 2 (`mifs-stage2_50.ifs`) and `/mnt/app` (`app.img`).

## Versions

| Version | What | In the car |
|---|---|---|
| 0.1 | speed test, car on a ring | not tried; could leave the storage writable |
| 0.2, 0.3 | clean removal, stop, phone app | 0.3: file, memory and window fine, shaders refused |
| 0.4 | the whole menu, eight scenes, fast turning | not tried, has 0.3's fault |
| 0.5 | finds the shader compiler; one refused effect no longer ends the test | runs, 13-18 fps |
| 0.6 | faster, seven entries to be seen | 22-28 fps, smooth edges cost next to nothing |
| 0.7 | duplicate corners joined | not tried |
| 0.8 | the menu itself inside, off; off-screen blocks left out; bigger icons | not tried |
| 0.9 | loading screen | 29-39 fps, smooth 20-26 (right after the start); menu runs, unseen |
| 0.10 | says how busy the unit is | not sent |
| 0.11 | switches at the right moment | still the stock menu; by hand our picture is there |
| 0.12 | finds the ring; from the start, no stock menu first; clear of the clock bar | replaced by 0.13 |
| 0.13 | the dark limit no longer trusts the clock; three tries at the start | not sent |
| 0.14 | unknown entries zoom to the grille; icons fade outwards | **works in the car by itself**; the stock menu seen briefly first |
| 0.15 | in place before the interface's first screen: the stock menu is not drawn once; started again when it dies while shown | not tried |
| 0.16 | looks for the screen size every 0.2 s instead of 2 s, to be there sooner | not tried |
| 0.17 | first new look of the inner screens: lists, windows, corner buttons, colours, font | not tried |
| 0.18 | the playing FM station as drawn, glowing bars at the corner buttons, white titles | not tried |
| 0.19 | the stations' logos in the FM list and on the playing station's screen | seen in the car; Audi's font stayed: the bold font's kind was wrong, fixed in 0.20 |
| 0.20 | sound, phone, media: rings that turn like the main menu, lit knob, lists over the car, now playing, info card | not tried |
| 0.21 | pictures behind navigation, online, traffic, settings, bluetooth and the radio's settings; all knobs; car pages in our style with the live car untouched | not tried |
| 0.22 | pictures behind the smartphone, system and picture navigation screens; icons before the rows of menus; messages on a card; grey genre; chevrons; the live car behind the playing station | not tried |
| 0.23 | all nine cars of the 3D file, chosen by the unit's coding; the flight to the screen goes through a side window | not tried |
| 0.24 | Audi drive select with our car and ring: a scene for each mode, the car rises and sinks as the real one does | not tried |
| 0.25 | the car's own model, moving, behind all lists instead of pictures; car, colour, reflections and flares to choose, on the "Add-on settings" page or in the green menu | not tried |
| 0.26 | our own page "My car" in the main menu for car, colour, reflections, lists and 3D menu, tried on the car itself; another car without a restart; chrome rings in every colour | runs; My car works; **no car behind the lists** |
| 0.27 | the car behind the lists shows: the ground was solid black before it, and a car that came later was never asked for; smooth edges can be turned off | **every list was Audi's from the first pop-up on** |
| 0.28 | pop-ups are left alone; a fault in the background no longer turns the lists' look off; smooth edges change with the next restart, no longer while running | **works: lists new, the car behind all lists looked at**, cockpit map fine; smooth edges not tried |
| 0.29 | what moves behind the lists moves three times slower; a package for other C7 cars; logs on the card | not tried |
| 0.30 | as 0.29; the testers' card starts the update by itself, once (`setup.sh` renames the file first of all); licence in the package | not tried |
| 0.31 | says that it is free: loading screen (gone before the car comes), a code to scan on "My car", green menu page, instructions; licence PolyForm Noncommercial | not tried |
| 0.32 | the dark over the car is drawn by our program: it went missing on leaving a screen, and once on "Please connect a mobile phone"; more room for the interface's pictures | not tried |
| 0.33 | a pop-up over the playing station no longer gives its texts back to Audi (seen in the car after a restart: title and artist in Audi's look, name and logo gone, our car behind) | not tried |
| 0.34 | logs outlast a restart (the user's wish after the hang of 2026-12-30: only that) | never sent, part of 0.35 |
| 0.35 | the same look with less work, after the hang: car and dark in one go, no depth where none is needed, the radio's list searched only when something changed; the main menu draws 15 pictures/s once the knob rests for 2.5 s; closes also when Audi's engine fails while it does; the log's last lines are kept, and how long each background took | **one drive of 16 minutes with radio and cockpit map: no freeze** (smooth edges off); calmer menu not noticed, dark stays when the radio is left; the logs were NOT kept |
| 0.36 | the logs are kept in the car as well: `: >` on a read-only folder ends the function in the unit's shell, the stand-in was always writable | not tried |
| 0.37 | the logs of the last three runs are kept, not only of one (the user's yes) | not tried |
| 0.38 | backgrounds in one pass, "My car" rests as the menu does, backgrounds prepared while nothing is on, nothing drawn while the display is off; the menu's Car shows the drive mode that is set | not tried |
| 0.39 | all our rings go with the hand, "Knob direction" reverses them; every package takes K3663, P3634 and K3341 | **a US C7.5 with K3341 (2026-12-31, by the owner's words, no logs): works, now and then a little slow, no other faults**; whether smooth edges were on is not known. Wishes: wheels, colours (colours are in "My car") |
| 0.40 | wheels to choose in "My car", with a close look at the front wheel; a hint in the main menu that a colour can be chosen; the car is drawn first, 18 % less painting (without smooth edges); smooth edges off unless chosen; stalls in the logs | 45 minutes in the owner's car without a hang; **Tone, Telephone and Setup MMI with Audi's old pictures** |
| 0.41 | Audi's old pictures in our places mended; Tone without the driver's side wheels; the route's arrows point to the pin; Android Auto seen from further back; station logos in the testers' package too, with a notice | in the owner's car: menus, arrows, Android Auto view and Tone's wheels as meant; Tone slow to appear right after the start |
| 0.42 | the real car's lights on the 3D car, wheels and Navigation's road stand and roll with it; installing turns the 3D menu on; Telephone closer; the drive mode under "Car" visible; our look for the clock bar and the car's height; logs to a USB stick too | in the owner's car: runs; its lights are not told there, reverse and movement are |
| 0.43 | the first click after a start goes the right way; low beam from a second service, reversing lights, the wheels turn back in reverse | in the owner's car: runs; low beam is not told that way, the lighting of the buttons is |
| 0.44 | low beam with the lighting of the buttons, the daytime strip while they are dark; the touch pad turns the car; slower wheels; the log says where the time of a picture goes; the installer copies all files at once (issue #3) | not tried |
| 0.45 | the installer takes K2589 and K2570 (Europe) and K3324 (US); our settings page opens there too | not tried |
| 0.46 | the installer takes K2519, and K2587, K2568, P3236 (Europe), K3334, P3327 (US) without our having seen them; the docs name those that do not work | not tried |

## Pictures (outside this repo)

`Tooling/mmi-reskin/`: `allroad-scenes.mp4` (all scenes), `allroad-loop.mp4`,
`allroad-fast.mp4`, `menu-on-unit-program-0.4.mp4` (drawn by the real program),
`stock-vs-new.mp4`, `main-menu-samples.png` (the first four ideas), `pictures/`.
`allroad/scenes.html` and `live.html` are the prototype (three.js), `tools/` the
scripts, `firmware/` Audi's files for the tests. Never share those last two.

## Speed: what the car said (2026-12-29)

- 0.5 in the user's car (Tegra 3): it runs, 11 of 11 shaders, no errors, 1.1 GB stays free. Plain 13-18 fps
  (Telephone slowest 12.7, Navigation fastest 18.4), smooth edges (4 samples) 5-9 fps. Goal: 30 or more.
- Smooth edges halved it although they shade no more points: memory traffic, so painting over and over, counts most.
- 0.6, same look (`tests/same.c` compares each scene with 0.5's way): a simpler car in the floor (corners joined within
  5 cm, no inside), the body drawn before the inside, back faces left out (not with the bonnet open or the camera
  inside), floor and lamps from small ready pictures, light worked out at the corners, a simpler inside behind glass.
  The sound scene changed on purpose: with the back faces gone one sees the seats and the speakers.
- 0.6's result has `cost ...` lines (each part left out in turn, "as in 0.5", a quarter of the points) and the
  processor's time per picture: read these before the next step. If a quarter of the points is much faster, draw the 3D
  smaller and enlarge it; if not, fewer corners.
- **0.6 in the car: 22-28 fps**, longest picture 63-83 ms (0.5: 13-18). Heaviest scene 40.8 ms against 72.2 as in 0.5: about 11 is
  there with nothing drawn, 10 for the points, 19 for the rest, mostly the car's corners. A quarter of the points
  still took 33 ms, so drawing the 3D smaller is not worth it.
- Smooth edges the chip's own way (EGL_NV_coverage_sample): 41.1 ms against 40.8, and the user likes them. To be the
  normal way from now on.
- 0.7: the file has 84,211 corners for the car but only 30,673 different ones. `weld()` joins them, `order()` puts the
  triangles so that the chip can use a corner again, and the lamp is left out where no scene has it on. Sent
  2026-12-29, waits for its result.
- 0.8: what is off the screen is left out (the user's question). Whole parts would not do, the body is one of them and
  always partly in view, so every shape is cut in blocks of 80 cm. Left out: Radio 62 % of the triangles, Android Auto
  42, Telephone 34, the other scenes 0-3. `tests/same.sh` proves that it never shows.
- 0.8: icons a quarter bigger (1.5 times was too big for the user).

- **0.9 in the car (20:06 and 20:07): plain 29-39 fps** (0.6: 22-28), heaviest scene 31.3 ms (40.8). Smooth edges
  20-26 fps in the scenes, but 32.1 ms in the cost part of the same run: in its first half the unit was busy with
  something else (our processor time per picture was 6-10 ms instead of 4-7, reading the car took 0.59 s instead of 0.42).
  So smooth edges still cost about 1 ms; to be confirmed with a second smooth run.
- Leaving out what is off the screen: no gain to be seen in Telephone (within the noise, one run each way).
- The car in the floor: 12,531 triangles against the car's 41,095, 0 to 1.4 ms. Not worth removing.
- The biggest piece now is "nothing": 18-19 ms, over half of a picture. It is not quite nothing: the lights of the scene
  (the rings of Telephone) and handing the picture to the screen are in it. To be taken apart next.
- The inside seen through the windows still has 10,166 of its 11,669 triangles: 3 cm hardly simplifies it.
- Loading in the car: the stage after 1.3 s (2.3 s in the busy run), the car after 3.1 s (5.7 s), longest picture 82 ms (304 ms).

### Loading (0.9, the user's wish; the pictures were shown first and approved)

The empty stage at once, the icons already follow the knob, a light runs round the place of the car; then the car appears
behind a bar of light in about a second, then its scene starts. No word for it in the menu itself (the test says "loading").

- `scene_stage()`: seven shaders, our own shapes, the font. `scene_read()`: a second thread reads the 3D file and prepares
  the shapes, without one graphics call. `scene_more()`: once per picture, hands the chip 150 KB or compiles one shader.
- The threads tell each other what is ready by TELL and ASK only. The thread has 512 KB of stack: the unit gives little.
- `Anim.there` goes from 0 to 1 once `coming` is set; no scene starts before it is 1.
- Since 0.12 the real menu starts loading with the interface (20 s after it before). In the speed test the stage stays
  for at least a second, to be seen.
- `tests/threads.sh`: the thread checker, 48 stops at different moments of the loading, broken files.

### In the car (2026-12-29): 0.9 ran, unseen

The line, the trial, the jar, the program and its drawing all worked in the user's car, but the stock menu stayed on the
screen. `initializeWizard` is called from `ScreenManager.connectScreen`, which hands the window its current screen only
afterwards: our code asked "is this the main menu?" too early. 0.11 does the switch as the next event on the interface's
own thread, and looks once more 300 ms later. `MenuCheck` had the order wrong and has it right now.
0.11 stayed unseen too: the ring of entries is not on the screen itself but in a frame on it (`SystemScreenBag1`:
BorderWidgetD4), and we only looked on the screen. Fixed in 0.12, and the test has the frame. By hand
(`dmdt sc 0 99`) our picture was on the screen at once: the window order is right. The photo also showed the menu's clock
bar over our title: it covers 432 and below, the ring and the words moved up by 17.
Our Java writes what it does to `/tmp/mmi-reskin.java.log` (milliseconds since the interface started us), and
`.menu.log` says how long the unit had been on at each step: started, empty stage, first shown, car there.

### From the start (since 0.12, works in the car since 0.14)

0.14 in the user's car, 2026-12-29 20:58, seconds since the unit was on: interface starts our code about 7.6, `mmi3d`
starts 10.7, window ready 14.6, menu noticed open about 15, first shown 15.7 (empty stage), car there 16.6. Dark for
0.45 s. 316 pictures in 14.2 s and 130 in 6.9 s (22 and 19 fps), longest 454 ms while loading, then 150 ms. 1.5 GB free.
Afterwards "screen 0" is right: a flat screen such as radio was open. Trial passed (`GOOD`).
**0.16**: `date` is out of `menu.sh` (not there that early); 3 s passed between our Java and `mmi3d`, perhaps
`menu.sh` waiting 2 s for the screen size (a guess): it now looks every 0.2 s and logs how often, and the car may be
there before the menu is. Starting before the interface itself is the riskier step, only if needed.

The user wants the stock menu replaced, not seen first. The main menu opens by itself when the car starts, so:
- the jar starts `menu.sh` at once, no more waiting for 20 s. To compare: how soon radio and camera are there;
- a menu that is open already is taken over: its entries are read from the menu's own buttons;
- until our stage is there the menu has setup 0 (its window alone, nothing behind it) and no labels: dark, not stock.
  Our `Engine` is in `ScreenWidget3D.engine3D` before the first screen (since 0.15): the interface makes its engine as it
  starts (`-Dshow3D=true`), and that call is what starts our code, long before any screen opens.
  For 266 looks (40 s; not by the clock, the unit sets it while it starts) and only while `menu.sh` runs; then the stock menu, until ours is there after all.
- `menu.sh` tries three times when the program ends or hangs, before its first picture or later: early on something may be missing.
The stock menu is left for one case only: our program cannot run at all (three tries, or 40 s without a picture).
`tests/menu.sh` replays this start with Audi's classes, with our program early and late: 99 or 0, never 24.

### Turning the menu on (since 0.8)

`menu_on.sh` (run by the installer too since 0.42) adds one line to `/mnt/app/eso/hmi/lsd/lsd.sh`, before `lsd.jxe`: it asks `boot.sh`, and only on a yes the
jar is loaded. Without our folder, or with a broken `boot.sh`, the interface starts as it always did. The first start is
a trial: `boot.sh` takes `TRY` away before it says yes, `menu.sh` writes `GOOD` when the interface has run for a minute.
Restarted sooner: the next start is the stock one (the user's choice, 2026-12-29: three tries were built and taken out
again). From `GOOD` on it stays on over any restart; off stays off. Installing a new version starts a new trial.
The stock menu comes back about a second after our program stops answering, at once when it ends.
To watch in the car: the stock 3D goes on drawing beneath ours, so the chip has more to do than in the speed test.

## The knob: how the menu follows

- `java/`: `KanziUtil` (our stand-in for a small stock class that logs) starts `local.mmireskin.Menu`. Menu puts `Wizard`
  and `Engine` between the stock menu and its 3D engine by reflection; they pass every call on and note the entries,
  their names in the car's language and the one in front in `/tmp/mmi-reskin.menu`. No Audi class is patched.
- `src/live.c` (`mmi3d live ...`) reads that file, draws only while the menu is on, and counts in `/tmp/mmi-reskin.alive`.
- For the main menu only, the screen setup becomes 99 = {16 the menu's window, 5 ours, 41 the stock 3D} and the stock
  labels go off. 99, not 70: 70 is taken by others. When the count stops, the stock menu is back in about a second.
- `tests/menu.sh` also builds the main menu with Audi's own `SystemScreenFactory` and runs our code in it.
- It runs it inside Audi's own classes with a stand-in engine. Found so: a screen's `id` is in ScreenWidget,
  not AbstractWidget. With the computer busy the count was once seen as stopped: it now gets a second (7 looks).
- The unit's Java is version 1.2: no "a" + b, no StringBuilder, no array clone; `java/build.sh` refuses them.
- Still to do: a picture for entries that cannot be used. Switches: the file ON on the unit, MmiReskin/OFF on a card.

## The next screens: radio, media and others (look approved, first part in 0.17)

The user wants the "ugly screens of media player, radio and other" to look good next. First look for four screens on
2026-12-29 (radio list, radio playing, message, settings list): "your renders look superb". Pictures and the pages that
make them: `Tooling/mmi-reskin/pictures/inner/`, `tools/inner/`; the car's own screens: `pictures/stock-screens/`.

- **Look**: background, fonts and colours of the main menu. Selected row: a rounded glowing bar in the area's colour.
  A slim straight bar instead of the scroll arc. A short coloured line marks each corner label; the labels stay in the
  corners, they belong to the real buttons round the knob. Radio playing: the antenna scene behind it. Message: a card
  with a big icon. Only words the car itself shows. Small text not under 23 px.
- **Rows stay 50 px apart and in the same order**, so the knob feels the same.
- **How Audi draws them**: flat screens (setup 0) built from shared parts in `de/audi/tghu/hmi/view`: `d4/BorderWidgetD4`
  (frame), `d4/SoftKeyWidgetD4` (corners), `ListWidget`/`d4/MenuWidgetD4`, `d4/CursorBarWidgetD4` (selection),
  `d4/ScrollBarWidgetD4`, `d4/StatusBarWidgetD4`, sizes in `d4/LayoutD4`. Frame and corners are small pictures tinted with
  the area's colour (`setModulateColor`). Restyle these and most screens follow.
- Order of work: these shared parts; then logos and the radio screen; the moving scene behind it last (a still first).
- Not known yet: which row is what (for icons); media and phone screens (photos asked for).

**Where to step in (read 2026-12-29, nothing tried).** Everything the look needs goes through one place each, so no
class of Audi's has to be patched and nothing in its folders changed:

| What | Where | How |
|---|---|---|
| Pictures | `HMITerminalImpl.imageLoader` (public, static) and `HWGManager.imageLoader`; `loadHybridImage(number, file or stream, ...)` | ours in front of it: when we have a picture for that number, hand it over. It must extend `ImageLoader`, two places cast to it |
| Fonts | `FontLoader.STANDARD_FONT_PLAIN`, `_BOLD`, `_LIGHT` (static, changeable) | set to our font's name before the first screen; sizes are per screen in the `FontFactory` classes |
| Colours | `RedrawContext.foregroundColors[scheme][n]` | replace the numbers in the table |
| Places | `LayoutMIBHigh3D.getDistance(n)`, field `HMITerminalImpl.layout` | a subclass that answers some numbers differently |

A widget asks for pictures by numbers of its own screen (`AbstractWidget.getBitmap`), some it keeps for good
(`HWGManager.permanentBitmaps`): ours must be there before the first screen, as our 3D engine already is since 0.15.
The files are in `/mnt/app/eso/hmi/lsd/images/<area>/`. Where the numbers do not suffice (the straight scroll bar, the
row icons) the widget itself needs a stand-in: later.
First step: a list of the numbers used by frame, corners, selection and status bar, then our pictures for them.

### The inner screens: how 0.17 does it (not tried in the car yet)

Nearly all screens are put together from the same pictures, two fonts, a table
of colours and one of distances. `Skin.java` exchanges those four once, before
the first screen; no screen, entry or key is touched. Each part checks itself
and leaves Audi's in its place when it does not fit.

- **Pictures**: `tools/skin.py` draws all 86; 82 of them each with the size and kind of the
  one it replaces. `Pictures.java` is Audi's loader, except that a number we
  have is read from `/mnt/app/mmi-reskin/<number>.png`. Frame 8010-8045, row
  8081-8106, corner buttons 8000/8005/8119/8124, status bar 8848/8849, car
  screens' row 68371-68381. Arabic and other right-to-left languages keep
  Audi's row (9008-9029).
- **Distances** (`LayoutMIBHigh.distanceConstants`): the row's upper and lower
  picture 9 rows closer, the scroll line straight. Only if all five are the
  known values; otherwise no pictures either.
- **Colours**: every one passes `RedrawContext.getColor`; ours changes orange,
  green, blue, red and the pale ones. White accents (Setup) stay silver.
- **The bar with the clock** (after 0.41): one `StatusBarWidgetD4`, pop-up 16 of the system's factory; every screen's `StatusBarStub` borrows it and registers it,
  which is where `Screens` changes its font. Its icons: `tools/skin_inner.py`. The signs on the right keep Audi's widths, its places there depend on them.
- **The car's height** (after 0.41): `Screens.levels()`, three parts of screen 60138. `Menu.modes()` knows the direction, `Screens.way()` lights the arrow.
  On the way up the car tells the next step already: that bar is hollow until the goal is gone.
- **Fonts**: `tools/skin_font.py`, from Roboto. The unit reads its font folders
  once, as it starts, before any of our Java: so the line in `lsd.sh` names
  `/mnt/app/mmi-reskin/fonts` after Audi's folder. `menu_on.sh` makes that
  folder with only the two fonts in it. The Java asks for the font and looks at
  the name it gets before it uses it.
- **Upgrade**: `menu_on.sh` puts the new line in the place of an older version's.
- **Off alone**: green menu 6 or `look.sh` (file `NOLOOK`), next restart. An
  install brings it back.
- **Check**: `tests/skin.sh` lets Audi's own classes draw the lists and windows
  on our stand-in for the drawing library: first with Audi's pictures against
  real screens of the car (0.1 to 1.3 of 255 apart), then with ours. It found
  two corner pictures (8034, 8035) swapped. What it cannot show: whether the
  unit's own font code takes ours, and screens nobody has looked at.
- Log lines to look for in the car: "inner screens: our font / our pictures, 86 /
  our colours / our places".

### The places: how 0.18 does it (not tried in the car yet)

`Screens.java` takes the place of the interface's `WidgetRegistry`, which hears of every screen just before its parts are
drawn, and moves them. Only places, sizes, fonts, colours and picture numbers change; keys, events and texts do not.

- **Every screen**: the corner buttons become the glowing bar beside a bolder text (numbers 9990/9991), the title white.
  Only where place and size are exactly Audi's; anything else keeps the 0.17 look.
- **The FM station that plays** (screen 10053, `TunerScreenBag3.tunFmNowPlayingScreen`): Audi's box is made invisible,
  its icon becomes the picture behind everything (9992: car, waves and "FM", a still frame of our 3D menu made by
  `tools/skin.py` from a file outside this repo), then large name, title, artist, and our own (i) (9993).
- What goes in the lines depends on the unit (`Utilities.isSinglePiMode`): on = name, artist, title; off = frequency,
  name, artist, title. Both are laid out; the user's car shows the first.
- The box puts what it holds at layer 69, before the corner buttons (100; the lower number is in front). So the picture
  hangs on the screen itself, layer 500. The box takes its height from what it holds: that stays 236.
- Screen 10091 uses the same parts: they go back for it. Every change is noted with the old value; one surprise puts
  everything back, says so in the log and ends it until the next start.
- Numbers from 9990 are free: Audi's highest system picture is 9235, and a number it does not know is read as RGBA.
- **Check**: `tests/skin.sh` has Audi's own code build both screens, then ours moves the parts and Audi's draws them.
- Not yet: AM (10054), DAB, presets; the car and the waves stand still. Live 3D behind the screen looks possible (screen
  setup 99, our window under a see-through one); the user asked about it 2026-12-29. First the still one in the car.

### Station logos (0.19, not tried in the car yet)

- The unit's software has the service (`/eso/bin/apps/radiodata`, interface `DSIRadioData.requestRadioStationLogos`) and
  `activate_radio_stationlogo_DB.sh` / `deactivate_...` in the engineering menu's scripts. The Audi interface of K3663
  never calls it, and K3663's update brings no database.
- The updates of K3342, K3346, P4521, P4526 and P4709 do: `RadioStationDB/data/0/default/stl.1vw`, goes to
  `/mnt/boardbook/RSDB/VW_STL_DB.sqlite`. Plain SQLite, 107-118 MB, 1.10.40 is from 2022-11-29: 13,012 stations (9,272 FM),
  7,300 logos, PNG 160x120 with transparency.
- Tables: `Stations` (country, piSid, frequency in kHz, shortName, logoId), `StationLogos` (logoId, stationLogo).
- **Match by the station's code (PI) and frequency, not by name**: some stations send the song in their name. The radio
  gives both (`org.dsi.ifc.radio.Station`: pi, frequency, name). Some have no code in the database (FFFF): then frequency
  and name. A code alone is not unique across countries.
- Not checked: whether `radiodata` runs on this unit and takes the database. We need neither: our own small file, made on
  the computer from the user's update, leaves the unit's things alone. **All of Europe**: 7,299 logos,
  97 MB as they are, about 22 MB with a palette of 128 colours (from a sample of 250).
- Which logo: code + frequency + name leaves 8 of 8,211 FM stations with a code unclear (code alone 3,104, code +
  frequency 248); the 1,061 without a code: frequency + name leaves none. Unclear, or song in the name: our icon, never a guess.
- **The file**: `tools/logos.py` makes `logos.bin` (layout at its top): 9,258 FM stations, 6,037 different logos, each as a
  tile of 42 and of 112 pixels with round corners, 17.6 MB. `build.sh` takes the database from `STATIONS`.
- **As the unit reads it**: none of Audi's 3,461 pictures has a table of colours, so whether the unit takes one is not
  known. `Logos.java` therefore writes a plain RGBA picture to `/tmp/mmi-reskin.logo0..11.png` and has that loaded. A
  file, because the drawing library's `createBitmap(int, InputStream, int)` never hands the stream to its native part.
- **In the list** (screen 10024): the rows get one more picture cell in front, fed by the column with the frequency in kHz.
  So Audi's list asks for "picture 98500"; `Pictures.java` answers with the logo, on this screen only (Audi has real
  pictures with such numbers). The texts stay where they were.
- **On the station's screen** (10053): `Logo.java`, a part of our own, looks at every drawing which station plays.
- 9994, 9996: our radio icon, small and large, for a station without a logo. 9995: "the logo of what plays".
- **Match** (`Logos.search`, first that fits): code + name + frequency; code + name; code + frequency; name + frequency when
  one side has no code; the name within the same country's codes. Two different logos fitting equally: none.
- **Check** (`tests/java/LogosCheck.java`): every station of the file asked for in four ways: 91 to 97 of 100 get their
  logo, the rest none, never another's. A missing, cut or damaged file: no logos, everything else as before.
- **What the FM list is made of** (read from the interface): screen `TunerScreenBag1.tunSelectFM`, list `tGHUFolderList`,
  model 10054, 22 columns: 5 name, 6 frequency as text, 7 which kind of row, 8 code, 9 kHz, 10 genre, 12 the whole
  station. Two kinds of row (with a name; frequency only), each with its own cells; the text starts 52 into the row
  (135 on the screen), so 0 to 44 is free for the logo. Cell type 3 is a picture; its number comes from its column.
- The list is changed only when it is as expected (first cell on column 5 or 6 at 52); otherwise it stays as in 0.18.
- Room: the installer asks for 40 MB free. The user's unit had about 331 MB (2026-12-25).
- Not yet: AM, DAB, presets. The code of a station that is not received yet is unknown: the logo may come a little later.
- The database and the logos belong to others: never in this repo. In no package for others until 0.40; from 0.41 on in both, with `NOTICE` (the owner's decision, 2026-12-31). An owner who wants a logo out: its station into `tools/logos_out.txt`. Europe only: a US car shows our radio icon.

### To find out in the car with 0.19

0.15 to 0.19 are all untried (0.14 ran last), so whatever is seen first may come from any of them.

- Log, `/tmp/mmi-reskin.java.log`, gone after a restart: "our font / our pictures, 88 / our colours / station logos, 6037 /
  our places". "Audi's font, asked for ..." = the unit did not take ours. "could not read a logo", "which station plays",
  "Audi's places again, screen ..." each give the reason.
- To see: is the stock menu ever shown at the start; are the logos there and right; does the list scroll as smoothly; do
  the radio and the reversing camera come as fast as before; does any other screen look broken.
- Wrong look: green menu 6 and a restart. Everything off: 7.
- Photos still needed: media player, its sources, a track list, the phone.

## When the menu does not show: what to look at in the car

Over SSH, with the main menu open. `/tmp` is empty after every start.

    sh -c '. /mnt/app/mmi-reskin/common.sh; cat $DIR/version.txt; ls $DIR; cat $T.java.log; tail -n 8 $T.menu.log; echo "screen `context`"; rm -f $OUT'

- Folder: `ON` = turned on; `TRY` = trial at the next start; `GOOD` = ran for a minute, stays on. `ON` alone: the trial
  did not last, the stock menu until it is turned on again.
- `.menu.log`: our program and "shown for ... s": it follows the stock menu even when it cannot be seen.
- `.java.log` (since 0.12): what our Java did and why not; "screen setup 99" is ours, 24 stock, 0 dark.
- By hand: `dmdt sc 0 99` puts our picture on the screen until the menu is left.
- Installing a version with the phone app turns the menu off: green menu 4 and a restart after it.

## What we learned the hard way

- **A stand-in only finds what it copies.** Twice in one evening the checks were green and the car showed the stock
  menu, since our copy of the menu was simpler than Audi's: the order of opening, then the frame round the ring. Before
  relying on a stand-in, read how the real thing is built (`SystemScreenBag1`, `ScreenManager`) and copy that. When the
  car says otherwise: first make the test fail the same way, then fix.
- **Our code must say why it gives up**, in a file that can be read in the car. "The menu is not as expected" went
  nowhere, and cost the user a second trip through install and restart.
- A photo of the real screen shows what no check does: the clock bar over our title.
- Falling back to the stock menu worked every time: nothing was ever broken in the car.
- A stand-in must also write its files like the real program. Ours emptied the heartbeat file before each write, and a
  read in between looked like "the program is gone". The real one overwrites it in place; our Java forgives one empty read.
- Taking over something that is open already always shows the old one for a moment. To replace it, be there before it is made.
- Early in the unit's start not every program is there yet (`date` was not). `menu.sh` must not depend on such extras.
- Turning things off while something is being started is a race: `.keep` is taken away first, and the test tries 24 moments.
- **A test can spoil the next one.** A black line through the selected row looked like a fault of 0.17; it was the picture
  the test before it had damaged on purpose. A test puts back what it changes; look there before blaming the program.
- **Audi's own list, drawn on the computer first with Audi's look**, next to the photo from the car, shows whether the
  stand-in can be trusted. Only then does ours mean something.
- Each app keeps its fonts after the first use (`FontFactory.fontArrays`, 18 of them), as widgets keep their pictures.
  Ours go in before the first screen (`Menu` calls `Skin.put()`); done later, screens already used would stay as they were.
  Others keep what they once got: `ResourceManager` (one for each display, in `FwHMI.terminalManagers`) the loader, `HWGManager.permanentBitmaps` some pictures. Both are
  put right at the swap (0.41); until 0.40 an early question for any picture left Audi's pictures in our places until the next start.
- A method that takes a stream need not read it: the drawing library's own part never gets it. Look at what is passed on.
- What the unit has never been seen to do (pictures with a table of colours) is not relied on, if a plain way exists.
- "Never a wrong logo" was tested with every station of the file, not with six: it also showed how many get none and why.

### Sound, phone, media (0.20, not tried in the car yet)
- `Rings.java`: which screens get what. `Turning.java`: ring menus turn like the main menu; Audi's own light animation
  (`highlightPosition`) drives it. No box, no arrow; the user disliked Audi's way of marking what is chosen.
- `Playing.java`: what plays. `skin_inner.py`: all pictures; backgrounds well faded (user's wish); since 0.25 only shades.
- Small rings (options over a playing title, during a call) still have a box round the name.

### The rest of the interface (0.21, not tried in the car yet)
- **The live 3D car stays, with all it does** (the user's rule, 2026-12-30). A screen that shows something alive names a layer
  (`ScreenWidget.displayController`: map, video, 3D car); it is seen through what the screen does not paint. `Rings.behind` puts
  nothing there. A screen without one has those layers switched off by the interface itself (`HWGManager.handleContextSwitch`).
  Car pages never get a picture. One exception, by the user's wish: Audi drive select has our car since 0.24 (below). `tests/java/EveryCheck.java` opens every screen there is and checks this.
- This unit's car menu is a list beside the car (60207); its only ring is Audi drive select (60138), drawn by the 3D engine
  together with the car. Nothing is painted over it; since 0.24 our program's picture takes the place of the whole 3D picture.
- Changing Audi's own ring (not done, no longer needed): its pictures (`CharismaRing.png`, `CharismaSelector.png`, the buttons') are in `content.kzb`. The user would
  like our look "only if this is not too hard". It means changing a system file, and Audi's 3D program cannot run on the Mac.
  Found so far: both are small PNGs (16x256, 128x32) that could be exchanged in place; but the file's header holds 16 bytes at 0x1c
  that look like a checksum (not a plain MD5 of the file or of what follows). Whether the engine checks them is not known.
- The radio: only its settings have a picture, the station lists were approved without.

### Icons, cards and the live station (0.22, not tried in the car yet)
- **Icons before rows** (`Rows`, `Marks`): `tools/rows.py` finds a fitting icon for a row by its text number, from the unit's
  own texts at build time, and writes `rows.bin` and the pictures. The texts are Audi's: neither they nor the table go in
  here. Groups, and menus showing the speech numbers or running right to left, get none. The car's own pages neither.
- **Messages** (`Note`): one card in the middle, its colour and icon from what the message says (warning, delete, wait,
  help ...), its height from the number of lines. Never over a map, a video or the live car.
- **Genre** (`Genre`): grey, at the right, white in the chosen row (`Cursor` knows which that is).
- **The live car behind the playing station** (screen 10053). The screen gets a window list of its own
  (`DisplayControllerWidget`) with our context 99, a clear background, and picture 10017, which is the shade alone.
  The interface compares contexts at a screen's **first** picture only (`HWGManager.swapBuffers`, `screenPainted`); after that
  `switchToTargetContext()` has to be called (`Screens.live`, since 0.27).
- **Pop-ups come to the same registry** (`AbstractPartialPopupWidget.registerPopup`) and are no `ScreenWidget`: `Screens.whole()`. 0.27 asked
  one for its ground, which failed, and one failure puts all lists back (`off`). `EveryCheck.popups()` opens all of Audi's now.
- **The clear ground comes too late by itself** (black behind the lists in the car, 0.22 to 0.26): `ScreenWidget.connected` gives the
  screen's `clearColor` to `HWGManager` first and only then calls our registry. Since 0.27 `Screens.solid()` says it again.
  The tests opened screens without that first step; `SkinCheck.connect()` does it in Audi's order now.
  - Which of the two: the program puts a `c` behind its count in the alive file once the car is loaded. No `c`, or the
    count stands still: the still picture 9992 and context 0, about a second later at the most.
  - `Menu.station()` writes 2 for "shown". The program then plays the radio's scene, 215 to the right and 36 up, no swaying.
  - **It must stay cheap**, a cockpit map may run on the same chip. When the camera has arrived (2 s) the car is copied into a
    texture once, a second copy says where the car hides the waves, and from then on only the waves are drawn, about 15
    times a second (`scene_station()`). No room for the copies: the whole scene each time. `tests/station.sh` compares both.
  - The screen for storing a station shares its parts with this one: everything goes back whenever any other screen comes,
    pop-ups included.
- **Three times slower since 0.29** (`anim_behind`): the user, in the car, "it draws attention away from the content and road".
  The light at the aerial pulsed 1.4 times a second ("pulsates really fast"), the phone's once: both swell once in 6 s now, a third as strong.
  Only the lights behind the lists; the way of the camera, the menu, drive select and our page keep their speed.
- To look at in the car: is the waves' movement smooth, does the cockpit map lose pictures while a station is on, does the
  still picture ever flash when the station opens.

### Every car of the 3D file (0.23, not tried in the car yet)
- `content.kzb` holds nine: A6, S6, A6 Avant, S6 Avant, RS6 Avant, A6 allroad, A7, S7, RS7. `scene_which()` is the table.
- **Which one it is** comes from the unit's coding, as Audi's own 3D engine is told: class, generation and body make the type
  (571 saloon, 572 Avant, 573 Sportback), the supplement the line (0 plain, 4 allroad, 5 S, 6 RS). `Menu.coded()` reads it,
  `menu.sh <type> <line>` hands it on. No answer: the Allroad. An unknown line: the plain car of that type.
- **Why the A7 and others looked wrong before**: (1) the file holds an upside-down copy of each car for Audi's floor and a second
  inside, in folders named differently per car: we drew them on top; (2) A7, S7, RS7 and RS6 have two sets of picture
  coordinates, one for shadows, and we took that one; (3) each car lies elsewhere in its own measures. `kzb.c` now sorts parts by
  what they are (`role`), takes the first set, and puts every car on its wheels (`stand`).
- **The aerial** is looked for on the roof (`fin()`): at 1.6 on the saloons, 1.75 on the A7s, 2.3 on the Avants and the Allroad. The
  radio's camera, its waves and the lines to the globe follow it, on the pictures too.
- **The flight to the screen** (Android Auto): over a point outside a front door's window, on the side the camera is on or goes to.
  From 0.41 it ends further back (.85 instead of .36): past the dash, then back to its place. Whoever moves that place runs `tests/cars.sh`: it measures the way in all nine cars.
  Not through a rear door: the pillar is in the way. `tests/cars.sh` measures it on all nine.
- Lengths in the file are 1.5 times life size.

### Audi drive select (0.24, not tried in the car yet)
- Screen 60138 is built like the main menu (`ScreenWidget3D`, `WizardWidget3D`, 3D context 24), so `Menu` treats it alike: context
  99, Audi's names off, entries to the file. Only when the program is there *and* has its car (`c` in the alive file), and never
  dark: otherwise it is Audi's page, and it is again at once when the program stops. `NOLOOK` (green menu 6) turns it off too.
- **Audi's software keeps the work**: turning moves the pointer, pressing sets the mode, 8 s without turning goes back to the one
  that is set. `Menu.modes()` reads every 150 ms what nobody tells us: the mode that is set (`selectedPosition`), the height, the
  arrows. The file's head has them (`MR2 number shown front pressed night active arrows level entries`).
- **What stays Audi's on it**: small height bars, messages, corner buttons, title. Hidden while ours is on: the frame round the
  set mode (bitmaps 7 to 12 of the ring; ours is a tick) and the lift arrows, which stand where Audi's car has its wheels.
- **0.21 to 0.23 had a fault here**: `Rings.modes()` blanked that frame too, so the set mode was not marked. Put right.
- **Height**: the bars' numbers are the car's own level (60508) and its goal (60509, 0 once reached), 1 to 5. The body follows the
  level slowly, `(level - 2) * .055`, more than life size so it is seen; the wheels stay on the ground. While another mode is only
  looked at, the body shows that mode's height. A C7 allroad has no arrows of its own; ours come from level and goal. That
  level 2 is the normal height is a guess: look at it in the car.
- Each mode has its camera angle, and the camera wanders slowly while the page is open (the user: "not that static").
- "Individual" (60139) is a list beside Audi's live car and stays Audi's; so does the hybrids' page (60134).

### The live car behind every list (0.25, not tried in the car yet)
- The user's wish: no pictures made beforehand, the car's own model instead, moving like the radio's waves, and room saved. Before,
  13 pictures of the Allroad were in the package; for all nine cars and eight colours it would have been 20 MB more.
- **How**: `Rings.behind()` puts a shade (9997 to 10016, 10017 for the station: ours, `tools/skin_inner.py`) at the back of the screen;
  `Screens.window()` gives the screen a window list with our context 99 and a clear ground; `Menu.behind(number)` writes `2 <number>`
  into the menu file. `BEHIND` in `src/scene.c` says which scene that is, from where, how large and how far aside.
- **Cheap**: the car is drawn once and copied; then only the lights move over it, about 15 times a second. Lights that may be behind
  the car (waves, globe, road, bars at the back) go through a second copy, white where the car does not hide them. The car's wheels
  stand still there although the road moves. `tests/station.sh` compares every scene with the whole one.
- Only one screen is told at a time. The program's window keeps its last picture, so a list below a message stands still.
- No program, no car yet, or the 3D menu off: context 0, the shade over black.
- **Who draws the shade (0.32)**: our program, as the last thing in `scene_behind()` (`dark_at` has the same numbers as `skin.py` and
  `skin_inner.py`). Until 0.31 it was a picture of the interface. Seen in the car: on leaving a screen Audi frees all its parts before the
  next screen is there (`disConnectScreen` in `changeToNewScreen`), so the bare car stood there for a moment. While our program is there
  the part holds 8047 (nothing), 10040 to 10042 (the rings alone) or 10043 (the station's "FM"); without it the whole picture as before.
- **Less work (0.35)**. On the computer (no graphics chip) a background costs 48 to 85 % of what it did, the radio's 48 %; what it
  brings on the unit is not measured. Lists 0 to 3 and the players' are the same to the bit; those done in one go differ by about
  0.12 of 255 on average, more only at single points on edges. Coming near the station still draws the whole car for 2.2 s, then 13
  pictures/s. The log says for each background how long, how many pictures and the slowest one.
- **Which way the rings turn (0.39)**: in Audi's menus the light always goes with the knob. Our ring turns itself, and in the main menu a
  right turn brought the entry on the right to the front: what one saw went against the hand (the user). Now all our rings go with
  the hand, "Normal"; `MMIRESKIN_TURN=1`, "Reversed" ("Knob direction" on our page, green menu 11) turns all of them the other way: main
  menu, drive select, "My car", sound, telephone, media. Lists and Audi's own menu stay, also a list open at a ring and a
  button held to set a value: right is more. Inside, Audi's flat rings count the other way round than our order in the main menu (`Flat`).
  How the 3D engine counts is nowhere written: `Knob.went` sees it from the answer to a single click and says so in the java log.
- **One pass (0.38)**. Points per picture, counted on the computer: the radio painted the screen 1.9 times, main menu and drive select 3 to 4
  times. All lights behind a list only add to what is there, so car, dark and "what the car hides" are made one picture with an alpha
  (`bake`, `lay`): 1.0 times and a little. All but the players (lights before and behind the car). Eight of the thirteen the same to the
  bit; phone, sound and tone differ where lights were cut off at full white. Needs 8 bits of alpha in the window, else the old way: the
  log says it (`prepared 10017: 40 ms, way 1`; 2 is the old one).
- **Prepared (0.38)**: each background is drawn once, unseen, one every 0.3 s while no screen of ours is on. The first ones took 0.6 to
  0.7 s in the car; that it is the driver getting its shaders ready is a guess, these lines will tell.
- **The display is off (0.38)**: `Menu.black()` asks the unit's power manager by name (`HMI_ON_BLACKSCREEN`, `HMI_ON_NO_DISPLAY`, `HMI_STANDBY`
  ...), only after it was on once. The file then says that nothing is shown. The reversing camera is not covered: not known yet.
- **The drive mode (0.38)**: choice model 60124, told by the car itself on every screen (`Menu.chosen`). Before its first word Audi's code puts in
  a guess (the first mode the car has): a value counts after 5 s without a change, then every one at once. Until then the car
  just stands there; after 30 s without any, or with -1, bonnet and engine as before. In the menu's file it is the field `active`.
- **Logs over a restart (0.34)**: `menu.sh` writes both programs' logs to `now.txt` in our folder once a minute, if there is something new;
  the next start makes it `last.txt` (0.37: that one `last2.txt`, then `last3.txt`; the unit's clock starts at 1970, so how long it was off is not known), which goes with the phone app's and the card's logs. The last minute before a hang may be missing.
  Installing again takes both away.
- **The interface's picture memory** is 4 million bytes (`ImageCacheMain`), one shade was 1.3 million. Full, it throws out the oldest
  pictures even when the open screen shows them. That fits "Please connect a mobile phone" without shade and row icon (0.31, a photo),
  but was made to happen in the test only with a smaller memory (`-Droom=1500000`), so it is likely, not proven. `Skin.ROOM` adds
  4 million; the car has 1 GB free.
- Never on a screen with windows of its own (map, video, Audi's live car); `tests/java/EveryCheck.java` opens them all.

### Our own page "My car" (0.26, not tried in the car yet)
- The user: no settings on another project's page ("Do our own menu"). 0.25 had put them on "Add-on settings"; installing,
  "menu on" and removing take those two files away again (`tidy`). That package and its own settings are not touched.
- **Opened** with the lower right key in the main menu: "My car". Audi uses that key there only in cars with rear-seat screens; if its
  own key (`skSE`) is to be seen, we leave it alone. No program or no car yet: no key.
- **No screen of the interface**: the main menu stays open and `mmi3d` draws the page in its place. `Page.java` is a part of ours, never
  seen, put before all others into the main menu's screen. Audi gives knob and keys to the parts in their order until one takes them,
  so ours is asked first. While the page is open: knob, back, the four corner keys, joystick and touch pad are ours; Radio, Media and
  so on go through and leave the menu, which closes the page. Audi's title and corner names are made see-through meanwhile.
- **Never put parts in or out while Audi goes through them** (it counts them first): once, from a job of its own, and it stays in.
- Menu file: `shown` 4 = the menu with our key, 5 = the same with the hint over it (0.40, `Page.hint()`), 3 = our page. Entries 9001 to 9005 the page, 9100+ the cars, 9200+ the colours; the
  name holds, with tabs between: name, line below it, value, what the button says. `active` is the entry that is set (the tick).
- A colour is on the car as soon as it is in front, a car after 0.7 s without turning (reading takes some seconds). Back: as before.
  A press runs `set.sh`; the list closes only when that is done, or the old colour would show for a moment.
- **Another car without a restart** of the program: the window stays, the stage is empty until the new one is read
  (`scene_next`). Shaders and stage are kept: `Menu` takes the program for gone when it does not count for a second.
- "3D menu" off is asked twice: after it only the green menu, SSH or the phone bring ours back.
- The lists of cars, colours and wheels are in three places (`Page.java`, `common.sh`, `scene.c`); `MenuCheck` compares them.

### Other wheels (0.40, not tried in the car yet)
- In the 3D file the wheels are parts of their own on all nine cars, at the same place within 1 cm and as large within 5 %. Four designs: A6, A6 Avant and allroad;
  S6, S6 Avant, A7 and S7; RS 6; RS 7. Each is read from one car that has it (`RIM` in `scene.c`), wheels only (`kzb_load_only`).
- **A set beside the car** (`Rims`): its own shapes and its own picture (0.7 MB), because a wheel's places in the car's picture are taken by another car's body.
  The car keeps its own wheels: back at once, and there when a set cannot be read (`the wheels rs6 could not be read: ...`).
- **When read**: chosen ones with the car, in the same thread, so the car never comes with the wrong ones. The others once one is at the row "Wheels", in a thread of
  their own; meanwhile no other car can be read (`scene_busy`). Until a set is there the wheels before it stay on, and the page says "On their way".
- **Buttons**: each design drawn once from the side, unseen, read back and made smaller (`mini`). Nothing of Audi's is in our package for it.
- **The camera** (`Page.near`) goes from the whole car to the front wheel in 1.1 s; the code to scan is not there meanwhile.

### The car first (0.40)
- Once the car stands there, `scene_draw` draws it before what is behind it. Background, the ring's far side and its buttons get the farthest depth (`glDepthRangef(1, 1)`), so the
  chip leaves out what the car hides. The same to the dot as before (`tests/same.sh`, `PART_LATE` is the old order).
- Not while the car comes, and not with smooth edges: how the chip smooths by coverage in this order is not known.

### The real car's lights, and wheels that roll with it (0.42, not tried in the car yet)

The owner's idea and yes to the pictures, 2027-01-02. `Real.java` asks the car, `drive.c` keeps time, `scene.c` (`lampgeo`, `carlights`) draws; how they talk: Working.md.

- **Lights**: daytime strip, low beam (strip and rear lights with it), high beam, turn signals and hazards, brake with the third light, reverse, rear fog light on the
  left. They shine on the floor; signals are in the mirrors too. Front fog light: read, not drawn, the cars in the file have no lamp for it. Amber signals behind on every
  car, also the US one.
- **Lamps**: the file has one piece for each, no bulbs. `lampgeo` cuts it finely and notes for each point how far along the lamp and how high it is; `FS_LAMP` paints
  strip and lenses from that. 374 to 1,109 triangles for a lamp; only those that look at the camera and have a light on are drawn.
- **Turn signal**: whether the car tells every flash or only that it is on is not known. Both come out right: a flash begins when the bit comes and goes on by itself.
- **Nothing known, nothing changed**: until one of daytime light, low or high beam was on once, the lamps glint as before; a car that does not tell would look dark otherwise.
  The setting "Reflections and flares" off: no lights either.
- **Wheels**: in every scene of the main menu and in drive select they turn as the real ones, softly, up to a limit above which spokes seem to run backwards; standing they
  stand, in reverse they turn back. The road in Navigation does the same, also behind its lists. "My car" stands still, one chooses wheels there.
- **Behind the lists** the car is one still picture: there the lamps glint as before. A changing light would mean drawing it anew each time, which took 0.6 s in the car.
- **Where else the car might tell its lights** (studied after 0.42, all of Audi's Java interfaces in K3663; the owner's car has none in `DSICarVehicleStates`). `DSIGeneralVehicleStates` 5,
  `DimmedHeadlight`: by its name the low beam, asked since, drawn when it comes. 16, `DisplayDayNightDesign`: day or night for the map, Audi's navigation uses it; in 0.43 only logged,
  after it the low beam's stand-in (below). Dead ends: `DSICarLight` has settings and broken bulbs (its `ExtLightStatus` is left over, its listener has no call for it); `DSICarEco` lists fog lights only as users of power, on request;
  the unit's data server for phones gets its lights from the same service as we do. Signals, brake, high beam: no second source.
- **What other cars tell, and what is to do for them: [Lights.md](Lights.md).**
- **Read in the radio processor's own program** (K3663, 2027-01-02; it fills these services from the car's network). Read, not measured in a car:
  - High beam, low beam, daytime light, signals, fog lights and brake come in one message. It asks for it on every platform, also the C7's. `0/0` is what it says while a signal has never come valid: so in the
    owner's car they do not arrive.
  - **Why: the unit does not pass them on in a C7, and no coding changes that** (found 2027-01-02). The radio processor has one fixed signal table per family of cars, saying which signals of the car's network go to
    the programs. The C7's has none of the lights, nor signals or brake; the A4 B9 / Q7 family's has signals and brake but no beams; only the one of the MQB cars (A3 and the like) has all. The coding list for such functions has
    wheel buttons, trailer, oil level, parking sound, VIN, driving school, key and battery: no lights. Another table would mean changing the radio processor's own software: not done.
  - Dimming and reverse are in the C7's table.
  - `DimmedHeadlight` is never filled in by it: **the low beam asked for in 0.43 will most likely never come** with K3663.
  - `DisplayDayNightDesign` is made from the dimming signal of the button lighting (terminal 58s): night = the buttons are lit. The owner sees the low beam come on together with them (light switch on Auto).
    So it stands for the low beam (the owner's yes, 2027-01-02; after 0.43), until `DimmedHeadlight` is once told as on, which then counts alone. It is most likely on with the parking lights alone, too. Buttons dark:
    the daytime strip, and nothing glints. The owner's wish (2027-01-02): switch at Off nothing, Auto by day the strip, Auto at night the low beam. **Off and Auto by day cannot be told apart**: the buttons are dark in both,
    and nothing the interface is told says where the switch stands (looked through: both state services, `DSICarLight`, which has settings only). So Off shows the strip, too.
  - **Measured 2027-01-02** (0.43, K3663, the owner's car): the switch turned to 0 and back: `day`, `night` within 3 s. `DimmedHeadlight` was not told.
- **Only some known** (`L_PART`): reverse alone adds its lights to the glinting ones; the low beam brings the whole look, strip and rear lights with it. Off looks as if nothing was known.
- To look at: `tools/lamps.c`. To find out in the car, from `java.log`: `the car has: ...` (2/0 is there), `on for the first time: ...`, the times between `signal on` and
  `signal off`, `the car tells whether it moves`.

### The user's choices
- `/mnt/app/mmi-reskin.conf`, beside our folder so that installing again keeps it: `MMIRESKIN_CAR` (auto a6 s6 a6avant s6avant rs6avant
  a6allroad a7 s7 rs7), `_COLOUR` (silver white black grey blue red brown green), `_WHEELS` (auto a6 s6 rs6 rs7), `_SHINE`, `_SMOOTH`, `_LOOK`, `_MENU`, `_TURN` (1 or 0), `_HINT` (0 to 5: starts with the hint about the colour; 5: never again).
- **One way in**: `set.sh KEY VALUE`, for our page, the green menu's scripts and the phone.
- The program looks at the file once a second and follows, the car included. `_LOOK`, `_MENU` and `_SMOOTH` need a restart of the unit.
- Only our own scenes change. On Audi's car pages stays Audi's car, as coded.
- **Reflections and flares**: a small picture of a hall with lamps is mirrored in paint and windows (`FS_HALL`), head and rear lights
  dazzle when they point at the camera (`flares`). Both need more of the chip; how much is not known, so they can be turned off.
- **Smooth edges** (0.27, the user's wish; after 0.39 off unless chosen, a file that has them on keeps them): fixed in the window's format. 0.27 changed it while running, with a new surface on the
  same window: right on the computer, **a black screen in the car** (2026-12-30, log of 14:26: "done", then not one turn of the
  loop for 10 s, ended by the guard, started again with the new choice; Audi's menu for 15 s in all). Since 0.28 it is read once, at the start of the unit, and the page says so.
  Seen there too: a new start of the program while the unit runs takes 1 s to the empty stage and 3.5 s to the car.
- **The rings at nose and tail are chrome in every colour** (0.26). In the 3D file they are part of the paint; `rings()` finds them:
  loose pieces, wide, 240 triangles or more. The block that holds them on A6, A7 and S7 is black.

### Other C7 trains (checked on the computer 2026-12-30; K3341 runs in a US car since 2026-12-31)
- Again after each version: `tests/train.sh`. 0.24 on P3634: nothing missing, all 1,781 screens open. Drive select itself was only
  tried on K3663's classes.
- **P3634** (Europe): **runs in a car**, an RS 6 (MU 0910, 2027-01-01, issue #3: 0.41 with its installer changed; menu and green menu work, by the owner's words, no logs). 3D file, shader compiler, fonts, start-up file the same; every one of the 1,781 screens opens with our look.
- **K3341** (US): 3D file, fonts, start-up file the same, the compiler takes our shaders, all its 1,777 screens open. Texts are worded
  differently but the numbers mean the same.
- **K1006** (China): Java and shaders fit, the 3D file is another build with the same nine cars. Our two fonts have no Chinese
  letters, and it has no Info area. Not without a font.
- **K3324** (US, MU 0925; studied 2027-01-02, in `trains.txt` since 0.45, never in a car): 3D file, compiler, graphics libraries, screen tool, fonts and start file
  are the same files as K3341's. All 1,777 screens open, `tests/menu.sh` all ok. Nothing to change.
- **K2589** (MU 1429) and **K2570** (MU 0924), Europe (studied 2027-01-02, in `trains.txt` since 0.45, never in a car). Both have the same native files, others than
  K3663's: 3D file (all nine cars there), compiler (takes our shaders), graphics libraries (all found), screen tool (only compared: another file, as K3341's is).
  Fonts and start file as K3663. All 1,719 screens open. cars, draw, same, station, live, live_car passed with their 3D file.
  - Their main menu has no Smartphone, CarPlay or Android Auto entry (Android Auto and CarPlay came to it later): not a fault.
  - **The lower right key is called `skSEAsia` there, its label `skSELabelAsia`** (K3663: `skSE`), and it is hidden from the start. 0.44 does not know it, so our page would
    never open; `Page.java` does since 0.45, and `MenuCheck` knows both menus.
- **K2587, K2568, P3236 (Europe), K3334, P3327 (US): in `trains.txt` since 0.46 without having been seen** (the owner's wish, 2027-01-02). Their names come from the
  update lists of K2589 and K3341; P3236 is known from a car's report. What guards such a unit: `menu_on.sh` changes only a start file it knows, and the first start is a trial.
- **K2519** (Europe, MU 0389; studied 2027-01-02, in `trains.txt` since 0.46, never in a car): the same native files as K2589 and K2570. 3,727 uses, none missing; all 1,719 screens open; menu 261 ok. It fits as it is.
  So K2568 and K2587, between it and K2589 by number, very likely have those files too.
- **K0539, K0538 (US) and P0040 (Europe, `AUG11`): do not fit, studied 2027-01-02.** The program does: with their own 3D files and compilers shaders, cars, station, same, live,
  live_car and draw all pass; the start file has our place. The Java does not:
  - **Audi's parts have no names there** (`AbstractWidget` has no `widgetName`). `Menu.part`, `Screens`, `Skin` and `Page` find things by name: they would have to go by place, event or picture instead.
  - Nine light fields of `DynamicVehicleInfoMidFrequent` and its view options are missing (`Real.java` uses them by name).
  - `MenuCheck`, `SkinCheck` and `InnerCheck` do not even compile against them, so nothing is known of their screens.
  - Their software is in the folders 20 and 70 (on K0539 and K0538 the same in both), not 50. `AUG11` is the early name of the C7.5: K3663's update takes `AUG11` and `AU57x` units.
- **Since 0.41 one package for everybody, the owner too.** Since 0.29 a package for testers (the user, 2026-12-30): K3663, P3634, K3341, without the logos until 0.40,
  `tools/others/`. 0.29's Java on P3634 and K3341: 2,818 uses checked, none missing, all 1,781 and 1,777 screens open, pop-ups too.
- Green menu 13 (12 until 0.38), `logs.sh`: our logs on the card, for testers without SSH; no VIN, phone data or places.

## The touch pad turns the car (0.44, not tried in the car yet)

- **Where** (the owner, 2027-01-02): at Car in the main menu, on "My car" while the whole car is to be seen, in drive select. Not behind the lists: the car there is a still picture, 0.6 s for a new one.
- **How it feels**: once across the pad is a good half turn, all the way round as often as one likes; up and down from just over the floor to some 49 degrees from above. It follows the finger softly, stays as it was left and goes back
  by itself 5 s after the last touch, or at once when the knob is turned. A finger resting on the pad holds it, for a minute at the most. All of it in `src/turn.c`, the numbers at its top.
- **The pad**: a screen says what the unit is to make of a finger (`setDesiredRecognizerMode`): 9 is Audi's radio presets, the default, 6 movement as for its map. `Turn.java`, a part without a picture in both screens, asks for 6 while the
  car can be turned (not for an entry that is only passed: 0.3 s) and gives back what was there. So **the presets do not open there, and do everywhere else**. When the screen goes, Audi tells its parts (`disconnecting`): then only
  what this screen asks for next time is put right, for the next one asks for its own.
- In movement mode the steps are bytes with a sign, as Audi's map reads them. How fine and how often they come, only the car can say.
- On "My car" the camera goes further back from the side, so that the car stays clear of the words beside it.
