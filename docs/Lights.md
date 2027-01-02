# The real car's lights: what each car tells

For the day the menu comes to other cars. Read in the programs of twelve trains on 2027-01-02 (K1006, K3331, K3341, K3342, K3346, K3663, P3241, P3634, P4526,
P4709, P5089 with the same program as P5088, P5098); P4521 has no such program in what we have. **Read, not measured**: only the C7 has been looked at in a car (0.41 and 0.42, K3663), and there it fits.

## The way of a light to our menu

The car's network -> the radio processor (a fixed signal table picks what goes on) -> its car services -> Audi's Java services -> `Real.java` -> `/tmp/mmi-reskin.lights` -> `mmi3d`.

What is missing in the table never comes, whatever the Java interface lists. **No coding changes it**: the coding list for such functions has wheel buttons, trailer, oil level, parking
sound, VIN, driving school, key and battery, no lights. Another table would mean changing the radio processor's software: not done.

Each unit carries the tables of all families and takes the one of its car. So the car decides, not the train: in all twelve each family gets the same lights.

## What each family gets

| Family (the table's name) | Cars, by our list of trains | High, low beam, daytime, fog | Signals | Brake | Reverse | Button lighting |
|---|---|---|---|---|---|---|
| `mlb` | A6/A7 C7.5, A8 D4 | no | no | no | yes | yes |
| `mlb_evo` | A4 B9, Q5 FY, Q7 4M | no | **yes** | **yes** | yes | yes |
| `mqb` | A3 8V, Q2, Golf, Superb, SEAT | **yes** | **yes** | **yes** | yes | yes |
| `mss` | not known; its table names the C7/D4 and the TT | no | no | no | yes | yes |
| `mlb_porsche` | Porsche | no | no | no | no | yes |

The cars are put to the families by the tables' names and the networks they name, not by trying. The TT has a case of its own in the program: look before promising anything.

## From which service

- **Lights, signals, brake**: `DSICarVehicleStates` 15; 13 says which of them exist. `0/0` there = never came.
- **Reverse**: `DSIGeneralVehicleStates` 20. The gear of the first service is filled in by no table.
- **Button lighting**: `DSIGeneralVehicleStates` 16, `DisplayDayNightDesign`; night = the buttons are lit. Our stand-in for the low beam where that is not told.
- **`DimmedHeadlight`** (5 of the same): nothing found that fills it in (read in K3663 only).
- Whether signals come as each flash or as "on" is not known; the drawing takes both.

## To do in our code for other cars

- **A3 and the like**: nothing, as far as is known. All of it is asked for and drawn since 0.42, but was never seen with a car that tells it.
- **A4 B9, Q5, Q7**: `Real.changed()` takes a car without daytime light and low beam for one that tells nothing, so **signals and brake would be lost**. They must go through with `PART`, and
  `drive_parse()` lets only low beam and reverse through with it. Low beam from the button lighting, as on the C7.
- The 3D cars: only the C7's file has been taken apart (`lampgeo`, Design.md). Other cars' lamps must be looked at anew.
- The first log from such a car answers most: `the car has: ...` (2/0 = there), `on for the first time: ...`, `the buttons are lit: night`.
