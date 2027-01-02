# MMI-Reskin: start here

A modern 3D main menu and new inner screens for the Audi A6/A7 C7.5 head unit. A project of its own:
nothing of it goes into clusterMapPrj, and nothing of ClusterMap's into here.

Read, in this order (`CLAUDE.local.md`, if it is there, holds what is about the owner and this computer only):
0. `docs/Status.md`: where it stands, what is open, offered, parked. Keep it current.
1. `docs/InTheCar.md`: which version ran in the car, what is still to be looked at, how to read what went wrong.
2. `docs/Working.md`: what is where, **how our Java and the 3D program talk** (do not work that out again), building, checking, sending; tools; traps.
3. `docs/Design.md`: the look, the user's rules, how the unit works, how each version does it.
4. `docs/Lights.md`: only for the car's lights and for other cars: what each family tells, what our code still needs.

Never:
- Put anything of Audi's in here (3D files, pictures, fonts, jars, texts, decompiled code, tables made from them), nor the
  station logos. They are in `../Tooling/mmi-reskin/`, on this computer only. The zips hold some. The station logos may be in both zips from 0.41 on, always with `NOTICE` (the owner, 2026-12-31).
- Put names, numbers or messages from the car's screenshots in here, in tests or in pictures: invent some.
- Cover Audi's live 3D car on the car pages. The one exception is drive select (0.24), by the user's own wish.
- Let the installer take a train that is not in `card/MmiReskin/unit/trains.txt` (K3663, P3634, K3341: the user's yes, 2026-12-30; K2589, K2570, K3324: 2027-01-02; K2587, K2568, P3236, K3334, P3327 unseen, by the user's own wish the same day, and K2519).
- Leave something out of an approved picture without asking first. Show finished pictures only, no working sheets.

Always:
- One package for everybody, the owner too: `out/MMI-Reskin-<version>-C7-test.zip` (the owner, 2026-12-31). None named K3663 any more.
- Picture or film first, build once it is liked.
- **After a change run only the tests it touches, if any; not `tests/all.sh`, and no build to send.** Changes are collected. When the
  user says the iteration is done: build, then `tests/all.sh` once (the user, 2026-12-31: waiting 15 minutes per change wastes time).
- Then `tests/all.sh` with `failures 0` before that build is committed or sent. A failure is explained before it is run away.
  If the test itself was at fault and the zip is unchanged, repeat only that part (the user's yes, 2026-12-30); a changed build: all of it.
- Everything must come off cleanly: card, SSH, green menu, phone app, also when broken.
- Push this repo after each version that passed. It is public since 2026-12-31: read what goes up first (no names, places, quotes from chats).
- What is published on GitHub is a full release with the zip, marked as the latest, never a pre-release (the owner, 2026-12-31): the README's download link leads there.
- A new or changed test runs by itself first, before it is part of a full run.
- After a change: a line in `docs/Status.md`, "Changed since".
- Say plainly what has not been tried in the car.
