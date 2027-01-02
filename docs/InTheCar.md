# In the car: what ran, what to look at

As of 2026-12-31. The user's car: A6 allroad C7.5, 3.0 TDI, MHI2_ER_AU57x_K3663_1 (MU1425), English.

Other cars, by their owners' words only: a US C7.5 with K3341 (2026-12-31) and an RS 6 with P3634 (2027-01-01, issue #3). Status.md has both.
Taken by the installer since 0.45, in no car yet: K2589 and K2570 (Europe), K3324 (US). Since 0.46 K2519 too (Europe), and, never seen by us at all: K2587, K2568, P3236, K3334, P3327.

## What the car has shown

- **0.26 runs there (the user, 2026-12-30: "looking very very good")**: "My car" opens, a colour is on the car almost at once, another
  model takes a couple of seconds, with the waiting light meanwhile ("works absolutely fine"). That answers A and the first halves of C and D below.
- 0.19 (photos of 2026-12-29, 22:45). The 3D menu is there from the start without the stock one,
  "good job". Radio lists, station screen and logos liked; the font was still Audi's.
- 3D speed: 19 to 22 pictures a second in the menu (0.14), 20 to 39 in the speed test.
- On the drive with 0.26 (2026-12-30): the cockpit map "looks ok", the car menu "looks cool", Android Auto on the main screen is fine.
  **No car behind the lists**: found in Audi's code and made to happen in the tests, mended in 0.27 and 0.28 (Design.md, "The live car behind the playing station").
  The cockpit map with a list open is to be looked at again: until now nothing of ours was seen there.
- **Of 0.20 to 0.26 nothing else is confirmed yet**: the list below is still open. Logs: the private app's "Get logs", before a restart.

- **0.27 (2026-12-30): Radio and Tone were Audi's again**, the car fine: a pop-up made our code give up all lists until the
  next restart; its log shows it 6 s after the start, so the new lists were never there. Mended in 0.28. Changing Smooth edges made the screen black for a while, then it had changed: since 0.28 only with a restart.

- **0.28 (2026-12-30): the lists are new and the car is behind all of those the user looked at**; the cockpit map with a list open "seems fine".
  Wish: what moves there three times slower (0.29). Smooth edges not tried, still off.

- **A US C7.5 with K3341 (2026-12-31)**, the first car but the user's: works, "a little laggy sometimes", no other issues; no logs. More in Status.md.
- **0.40 (2026-12-31)**: runs in the user's car. Tone, Telephone and Setup MMI showed Audi's old pictures in our places (mended for 0.41, Status.md). By its log: the 3D menu,
  "My car" and the wheels were read, short stalls of 0.4 to 1 s, no hang in 16 minutes.
  The same drive to its end (logs of 13:49, the same start of the unit): 45 minutes, no hang, no error, nothing refused or unreadable. Ours stalled 0.45 s at the most, with hardly any
  processor time of our own in it; the interface once 1.5 s, on the main menu, while our picture went on. 13 pictures a second in the resting menu is as meant (`CALM`). 992 MB free.
- **0.41 (2027-01-02, logs of 09:43, ten minutes since the unit's start)**: no error, no hang of ours, nothing refused, 1,029 MB free, 18 to 20 pictures a second while the menu was used.
  `the knob: right is the entry before` in both runs: the first click after a start went the wrong way (mended after 0.42).
  **Tone is quick**: prepared in 54 ms, slowest picture 9 ms. It was slow only in the very first start after installing 0.41: the interface stood still for 1.5 s just then.
  Ours stalled twice, 461 and 369 ms with 6 and 12 ms of our own work. **The interface stood still for 3.9 s once**, from the open main menu to a screen that is not ours, about 2.5 minutes
  after the unit's start; our picture missed 0.46 s at the most around then. The longest one seen so far. Which entry was pressed is not in the log, nor why;
  probably Android Auto (the owner, from memory). To compare: the same switch with the 3D menu off, and a second time in the same run.
- **0.42 (2027-01-02, logs of 10:09, the first minutes after installing)**: runs, no error. **The car's lights do not come**: `the car has: daytime 0/0, low 0/0, high 0/0, signals 0/0, brake 0/0,
  rear fog 0/0, gear 0/0`, and 0 is Audi's "not existing". The owner saw no headlights and no signals in the picture. What does come: reverse gear (the other service) and the speed.
  So the lamps glint as before. None of Audi's own Java uses the lights from there either. Not tried yet: `DimmedHeadlight` (5) of `DSIGeneralVehicleStates`, by its name the low beam.
  Signals, brake and high beam: no other source found in Audi's Java interfaces. Another car may tell them.
  A fault of ours: with the lights not known `drive_wheels` did not see the reverse gear, so the wheels rolled forwards then (mended after 0.42). Standing, they stood still, as meant (the owner).

## STOP: the unit hung and restarted, with ACC and brake guard faults (reported 2026-12-30, evening)

While the MMI hung, the car showed ACC and brake guard faults; then it restarted by itself. Smooth edges were on (off since), the radio's screen was open.
Version not confirmed (the user attached the 0.30 zip), 3D menu presumably on, no logs from before the restart (`/tmp` is gone with it). **Cause unknown; do not rule ours out.** The 3D program
hung in the graphics once before (0.27, "HUNG: ended by the guard", at a change of smooth edges), and the chip is shared with the whole
interface. Until it is understood: 3D menu off when driving, no new release, nothing to testers.
Second suspect: a pop-up over the station left its screen half ours, half Audi's while it was open (all versions to 0.32, mended in 0.33).
Should it happen again: start the unit, get the logs **before** a second restart; "the run before" is what counts.
Offered and not wanted for now (the user: "just make the logs survive the reboot"): still pictures behind the lists, no smooth edges, off by itself after a hang.

## 0.35 in the car, 2026-12-30 19:50
16 minutes, radio open, cockpit map on, smooth edges off: no freeze. Station background 14 pictures/s; slowest picture 309 ms, right
before a telephone screen (10002) came over the radio for 3 s: most likely the phone's battery message, before which the user saw it lag. First
picture of a background 620 and 722 ms, only the first times after the start. 1,079 MB free at the end.

## To look at with 0.44, 0.45 or 0.46 (the same on K3663)

- Installing: does it end in MMIRESKIN_INSTALLED, and sooner than before? It copies all files at once now.
- Light switch on Auto, main menu open, when it gets dark (or in a garage): do the headlights and rear lights in the picture come on together with the lighting of the buttons, and go with it?
- With the parking lights alone: does the picture show low beam?
- In the logs (menu.log): `a picture of the menu, on average: ...` with the cockpit map on and off. Which part is the big one decides what is worth making faster.
- By day, buttons dark: the daytime strip. With the switch at Off it shows as well: that cannot be told apart.
- Touch pad at Car, on "My car" and in drive select: does the car follow the finger the right way, fast enough, without jerks? Back by itself after 5 s? No station presets there, but as always at Radio, in the lists and on the map?
  Logs: `the touch pad turns the car` (java.log), `the car is turned by hand` (menu.log); only the first: the finger is not told. `/tmp/mmi-reskin.turn` has how far it went.

## To look at with 0.43

- Main menu right after a start: does the very first click go with the hand, to the right and, after another start, to the left?
- Standing, main menu open: low beam on and off (by the switch, not on automatic), 5 s each. Do the headlights in the picture follow? Reverse with the foot on the brake: reversing lights behind?
  Then the logs: `low beam, by the other service: ...` and `the map's colours: ...`; no such line = the car does not tell it.
- Rolling back with the main menu open (a passenger looks): do the wheels turn back?

## To look at with 0.42

Parked, engine on, main menu open. What is on at the car should be on at the one in the picture, within a moment:
1. Daytime light, low beam, high beam, left and right signal, hazards, rear fog light; brake and reverse with the foot on the brake.
2. Do the signals flash evenly, and about as fast as the real ones? 3. Standing: wheels and Navigation's road stand. Driving off: they start softly (a passenger looks).
4. Lights glint as ever and the wheels turn while standing: the car does not tell. Then the logs say why (`the car has: ...`).
5. Does the menu run as smoothly as before, with low beam on?

## To look at with 0.41

**In the owner's car (2026-12-31): the menus are fixed.** No logs yet, so the cause is not proven.
Navigation's arrows: yes. Android Auto: yes. Tone: no wheels on the driver's side, as meant; but it was slow to appear, opened right after the start of the unit.
Still to see: is Tone slow later on too? In the log: `prepared 9997: ... ms` and `behind 9997: ... slowest ... ms` (60 and 143 ms at the most with 0.40), `stalled`, `the interface stood still`.

- Tone, Telephone, Setup MMI, media: our pictures everywhere, right after a start too? **Get the logs once after the first start**: does the java log say
  `the interface had asked for a picture before us`? Then that was the cause; if not and all is well, it is not proven.
- Tone in the main menu: do the wheels fade without a jump on the way there and back?
- Any `could not read picture` in the log?

## To look at with 0.40
- The hint over "My car" (only with the colour silver and "My car" never opened): there once the car is there? BACK takes it away, and only that? What does
  BACK do in the main menu without it (not known: one press is taken from Audi)? Gone for good after "My car"?
- "My car", Wheels: how long until all five are there (log: `the wheels rs6: read in ...`)? Does the way to the wheel run smoothly? Do the chosen ones stay after a
  restart, in the main menu, lists and drive select?
- The menus with less painting (smooth edges off): `shown for ..., n pictures, longest ... ms` against that of 0.39.
- Logs: `stalled: ...` and `the interface stood still: ...`.

## To look at with 0.39
- A right turn: does the front go to the right in the main menu, drive select, "My car", sound, telephone and media? "My car", Knob direction,
  Reversed: all of them the other way? Tone, a value such as bass: right is more with both. The very first click after a start may go
  wrong once; the java log then says `the knob: right is ...`.
- Audi's own menu (3D menu off): the knob as ever.

## To look at with 0.38
- Main menu, Car: the mode that is set? Change it with the car's own button while looking. Right after a start: the car alone for some seconds?
- Never a wrong mode? If so: the java log, lines `drive mode ...`, with their time.
- Logs: `prepared <number>: ms, way`: which took long, and is it way 1 (but 9999 and 10001: 2)? Are the first pictures (`behind ...`) quicker now?
- Display off with a station playing, on again: do the waves go on? The log says `the display is off: nothing is drawn`.

## To look at with 0.36
- After a restart: is `last.txt` there (app, "Get logs")? With 0.37 after more of them: `last2.txt`, `last3.txt`?

## To look at with 0.35
- Main menu: leave the knob alone for 3 s. Is the calmer movement (15 pictures/s) noticed? Does the first click answer at once?
- Backgrounds: all as before? After some time on the radio: the lines `behind 10017: ...` in the log, above all the slowest picture.

## To look at with 0.32 and 0.33

- 0.33: restart with the radio on; change the volume while a station plays: do name, logo, title and artist stay ours?
- Radio, station playing, then Menu: the texts go, the car behind stays dark until the menu is there?
- Main menu, then a list: is the menu's last picture seen brightly behind the list's texts for a moment? (The other way round; our program
  needs a moment for the new scene, Audi's screen too. Not measured in the car.)
- Telephone without a phone: dark behind the text, the green icon in the row? If not: the logs, before a restart.

## To look at with 0.29 to 0.31

0.30: the testers' card starts the update by itself. 0.31: is the line "Free software..." on the loading screen readable, does a phone
read the code on "My car" off the car's screen? Otherwise they are as 0.29.


**First: what moves behind the lists: slow enough now, and not jerky?** Also (a to c below) in a list that is already open when the car comes, soon after a start.
**Second: "Smooth edges" on our page**: the line says "after the next restart of the MMI"; no black screen; after the restart it is as
chosen. Is the menu quicker without?

New in 0.26, our own page:
- A. Main menu, lower right: "My car", once the car is there. Does the lower right key open it? (Audi's own menu does nothing with that key
  in this car as far as its code says; the car has the last word.)
- B. Turning, pressing, Back and the lower left key: right, and never through to Audi's menu behind it?
- C. Colour: does the car change while turning? Press: does it stay, also after a restart?
- D. Car model: how many seconds until another one is there? Does anything else stutter meanwhile (map in the cockpit, sound)?
- E. Radio, Media and the other keys while the page is open: do they leave it as they leave the menu? Reversing camera, a call?
- F. "3D menu" off: Audi's menu comes back at once, and is there after a restart? On again: green menu 4.
- G. The other package's "Add-on settings" page: no "MMI Reskin" row any more, its own rows as before.

New in 0.25, the car's own 3D model behind the lists:
- a. Lists, sound, phone, media, navigation, settings: is the car behind them, does its light move, is all text easy to read?
- b. **The cockpit map while such a list is open: as smooth as without?** The program now draws on many more screens.
- c. Opening a list: does the scene come at once, or does one see the one before for a moment? After a message has closed: is it
  still moving? (If not, the interface did not tell us the list is back.)
- d. Before the car has loaded, and with the 3D menu off: dark behind the lists, no car. That is meant to be so.
- e. Main menu with reflections and flares: as quick as before? If not, turn them off there.

Drive select (new in 0.24):
1. Does it open without a flash of Audi's page or a jump?
2. Pressing a mode: is it set, does the tick go there? Is a mode the car refuses shown fainter?
3. Does the body stand as high as the car, and follow it up and down? **Level 2 as the normal height is a guess**; if it stands too
   high or low, change `(level - 2) * .055` in `anim_height()` (`src/anim.c`).
4. Height bars, corner buttons, title and messages over our picture: all there and readable?
5. Into "Individual" (Audi's live car) and back. Back to the main menu.

From before:
6. Text in our font everywhere, large enough on every screen (0.20).
7. Rings on sound, phone and media turn like the main menu (0.20).
8. The other car pages still show Audi's moving 3D car (0.21).
9. Icons before rows fit what the row says; messages on their card (0.22).
10. A playing station: waves smooth, the cockpit map as smooth as without it (0.22).
11. The flight to Android Auto from Sound and from Car goes through the side window (0.23).
12. The log names the right car: "the car: 572 4" (0.23).
13. Radio and reversing camera there as early as before after a start (since 0.15, never answered).

## Turning things on and off

| Green menu, MmiReskin | Over SSH, in `/mnt/app/mmi-reskin` | |
|---|---|---|
| 1, 2 | `run.sh`, `run.sh smooth` | speed test, about a minute, parked |
| 3 | `result.sh` | its last result |
| 4 | `menu_on.sh` | the menu on, from the next restart |
| 5 | `menu_off.sh` | everything stock |
| 6 | `look.sh` | only the inner look, off or on, from the next restart; drive select goes with it |
| 7, 8 | `next_car.sh`, `next_colour.sh` | the next car, the next colour; the script says which |
| 9 | `shine.sh` | reflections and flares off or on |
| 10 | `smooth.sh` | smooth edges off or on |
| 11 | `turn.sh` | knob direction of our rings, normal or reversed (0.39) |
| 12 | `uninstall.sh` | removed, the unit as before (11 until 0.38) |
| 13 | `logs.sh` | our logs on the card (12 until 0.38) |
| | `set.sh MMIRESKIN_CAR rs7` | any choice by name (Design.md, "The user's choices") |

- Our own page has all seven choices too: main menu, lower right key, "My car". Only while the 3D menu is on.
- Installing with the phone app: since 0.25 the menu comes back by itself if it was on, as a new trial.
- The first start after turning it on is a trial: restarted within a minute, it is stock again. After that it stays.
- On the card: an empty `MmiReskin/OFF` keeps the stock menu, `MmiReskin/UNINSTALL` plus the software update removes it.
- Restart with the unit's own keys or the phone app. **Never `mib2_ioc_flash`**: its reboot left the car's screen dark.

## When something is wrong

`/tmp` is empty after a start, so read before restarting. The command and what each file means: Design.md, "When the menu does not
show". For drive select, `/tmp/mmi-reskin.java.log`:
- "drive select: ..." with a reason: one of its parts was not found; Audi's page stays.
- "could not put drive select back": should never be there; report it.
- `/tmp/mmi-reskin.menu`, first line: `MR2 number shown front pressed night active arrows level entries`. The last but one is the level
  the car tells: with the page open, compare it with Audi's bars.

Do not use the user's drives for more than one question when it can be answered on the computer.
