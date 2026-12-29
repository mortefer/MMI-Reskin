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
  disc with a glow; the others are small and dim, farther ones dimmer.
- Under the ring: the name (bold, 30 px) and one line of small grey text.
  Later that line is live: song, station, "Connected". At the top: small status.
- Fonts: Roboto and Material Symbols Rounded (both free), baked by
  `tools/bake_font.py`. Audi's own font is not used.

## The scenes

| Entry | Icon | Colour (RGB) | What happens | While the knob rests |
|---|---|---|---|---|
| Car | directions_car | 214 222 235 | the bonnet opens, a V6 TDI under it | light runs along the pipes |
| Telephone | call | 60 205 130 | camera to the driver's window, waves at the seat | waves go on |
| Audi connect | public | 70 150 255 | a globe of points rises over the antenna | it turns, data runs up |
| Android Auto | smartphone | 90 220 170 | flight through the rear window to the MMI screen rising from the dash | the map on it drives on |
| Navigation | navigation | 60 120 255 | the car drives a blue route to a red pin | wheels turn, road runs |
| Media | music_note | 255 45 75 | a ring of equaliser bars around the car | bars play |
| Radio | radio | 255 150 50 | camera to the roof antenna, waves from it | waves go on |
| Sound | graphic_eq | 165 95 255 | see-through car, speakers light up | speakers beat |

The engine, globe, bars, pin, map and speakers are our own shapes, made in
`src/scene.c`: Audi's model has no engine.

## The user's rules

1. **It works while turning fast too.** A scene starts at once with its entry and
   never waits or queues. Each entry has its own effect level (quick) and camera
   level (slower), all blended, so fast turning mixes scenes. Ring and name follow
   the knob at once, the car catches up (springs in `src/anim.c`).
2. **While the knob rests, the scene loops** until it is turned on.
3. **Only the main menu for now.** The menus behind it stay stock.
4. **Everything can be removed cleanly**, with the card, over Wi-Fi, from the
   phone app, also when it is broken.
5. Run every check, memory too, before a build goes to the car.
6. A picture or video first; build once it is liked.
7. The zip chosen in MIB2 Companion decides which software the app is about, so
   it can go into the public app later. Nothing of that is pushed before then.

## Ideas not built

- Slow the loop down after a minute without the knob (saves the chip). Unanswered.
- Bars that follow the real music: not known whether the unit lets us hear it.
- Live second line: song, station, phone's name, next turn.
- Other cars: the file also holds A6, S6, A6 Avant, S6 Avant, RS6 Avant, A7, S7
  and RS7. The unit knows its own from its coding.
- Entries without a scene yet (info, breakdown call): plain icon, or their own.
- Later the inner menus: about 3,500 plain pictures in the unit.

## The steps

1. **Speed test in the car** (now). Needed from it: fps of each scene, longest
   picture, fast turning in step with the screen, least free memory.
2. Make heavy scenes lighter if they need it.
3. **The knob add-on**: a small Java class of our own that hears the menu (below).
   It changes one line in the unit's `lsd.sh`, so only with the user's yes, with a
   backup and a way back over Wi-Fi and with the card.
4. The live menu over the stock one; the stock one stays underneath as the way back.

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
- **Hearing the knob** (studied, not built): the 3D engine answers every turn with an
  `Engine3DCallbackEvent`: function 20000, param1 = the entry, param2 = the turn's
  number; 20001 pressed, 20002 released. `EventDispatcher.addEventFilter` lets our
  own class listen without changing one of Audi's.
- Entries: 1002 charge, 1003 car, 1004 telephone, 1005 connect, 1006 info,
  1007 navigation, 1008 media, 1009 radio, 1010 sound, 1011 breakdown,
  1012 smartphone, 1013 CarPlay, 1014 Android Auto.
- Our Java there must get along with ClusterMap's starter, be class version 46 and
  hold no StackMapTable.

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
| 0.5 | finds the shader compiler; one refused effect no longer ends the test | not tried |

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
- The real menu starts loading 20 s after the interface: only a menu opened very early shows the stage. In the speed
  test it stays for at least a second, to be seen.
- `tests/threads.sh`: the thread checker, 48 stops at different moments of the loading, broken files.

### Turning the menu on (0.8, not tried in a car yet)

`menu_on.sh` adds one line to `/mnt/app/eso/hmi/lsd/lsd.sh`, before `lsd.jxe`: it asks `boot.sh`, and only on a yes the
jar is loaded. Without our folder, or with a broken `boot.sh`, the interface starts as it always did. The first start is
a trial: `boot.sh` takes `TRY` away before it says yes, `menu.sh` writes `GOOD` when the interface has run for a minute.
No `GOOD`: the next start is the stock one, by itself. Installing a new version starts a new trial.
The stock menu comes back about a second after our program stops answering, at once when it ends.
To watch in the car: the stock 3D goes on drawing beneath ours, so the chip has more to do than in the speed test.
- The user's wish: more entries to be seen than the two neighbours. The ring now keeps three on each side in front.
- The app called 0.5's good result failed: it wanted DONE as the last line. The program now ends with it.

## The knob: how the menu will follow (built and tested on the Mac, not in any package)

- `java/`: `KanziUtil` (our stand-in for a small stock class that logs) starts `local.mmireskin.Menu`. Menu puts `Wizard`
  and `Engine` between the stock menu and its 3D engine by reflection; they pass every call on and note the entries,
  their names in the car's language and the one in front in `/tmp/mmi-reskin.menu`. No Audi class is patched.
- `src/live.c` (`mmi3d live ...`) reads that file, draws only while the menu is on, and counts in `/tmp/mmi-reskin.alive`.
- For the main menu only, the screen setup becomes 99 = {16 the menu's window, 5 ours, 41 the stock 3D} and the stock
  labels go off. 99, not 70: ClusterMap uses 70. When the count stops, the stock menu is back in about half a second.
- `tests/menu.sh` runs it inside Audi's own classes with a stand-in engine. Found so: a screen's `id` is in ScreenWidget,
  not AbstractWidget. Once, with the computer busy, the count was seen as stopped: look at that before it goes into a car.
- The unit's Java is version 1.2: no "a" + b, no StringBuilder, no array clone; `java/build.sh` refuses them.
- Still to do: menu.sh (start mmi3d, `dmdt dc 99 16 5 41`), the line in lsd.sh with backup and removal, tests of the live
  mode, a picture for entries that cannot be used. Switches: the file ON on the unit, MmiReskin/OFF on a card.
