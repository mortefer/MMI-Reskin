#ifndef SCENE_H
#define SCENE_H
#include "anim.h"
#include "kzb.h"
/* Draws the menu with OpenGL ES 2.0. Needs a current context. */
typedef struct {
    const char *title, *line, *left, *right, *engine;       /* each may be NULL, but engine */
    int active;             /* the drive mode that is set, as entry + 1; 0: none is marked */
    int off;                /* a bit for each entry that cannot be chosen */
    int arrows;             /* the car's height: 1 it is up, 2 going down, 3 going up */
} Words;
/* The empty stage comes first and the car while one looks at it:
 *   scene_read     starts reading the car in a second thread; needs no context yet
 *   scene_stage    what the empty stage needs; from here on scene_draw works
 *   scene_more     a little more of the car for the chip, once per picture: 0 not yet, 1 it is there, below 0 failed
 * scene_init does all of it at once, for the tests; the car's memory may be freed after it. */
typedef struct { int type, line; const char *scene, *atlas, *engine; } Which;
const Which *scene_which(int type, int line);            /* never NULL: an unknown car gets the nearest */
int  scene_read(const char *file, const Which *which);
int  scene_stage(char *err, int errlen);
int  scene_more(char *err, int errlen);
int  scene_init(Car *c, char *err, int errlen);
void scene_draw(int w, int h, const Anim *a, const Words *t);
/* The radio's scene behind the playing station, for an Anim with K_RADIO alone. 1: only the waves were drawn, which costs
 * little. scene_station_new: the station has just been opened. */
int  scene_station(int w, int h, const Anim *a);
void scene_station_new(void);
void scene_free(void);
/* The parts of a picture, to measure what each costs, and to compare with how 0.5 did it. */
enum { PART_BACK = 1, PART_FLOORCAR = 2, PART_BEAMS = 4, PART_FLOOR = 8, PART_CAR = 16, PART_FRONT = 32, PART_ALL = 63, PART_OLD = 64, PART_LIGHTS = 256 /* set: the lights of the scene are left out */, PART_EMPTY = 512 /* set: a cleared picture and no more */, PART_WHOLE = 128 /* also what is off the screen */ };
extern int scene_parts;
extern int scene_covers;                            /* the window smooths edges by coverage, which has to be cleared too */
extern int scene_corners;                           /* of the car */
extern long scene_gpu_bytes;                        /* points, triangles and pictures handed to the graphics chip */
#endif
