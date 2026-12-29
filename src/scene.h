#ifndef SCENE_H
#define SCENE_H
#include "anim.h"
#include "kzb.h"
/* Draws the menu with OpenGL ES 2.0. Needs a current context. */
typedef struct { const char *title, *line, *left, *right, *engine; } Words;     /* each may be NULL, but engine */
int  scene_init(Car *c, char *err, int errlen);     /* the car's memory may be freed after it */
void scene_draw(int w, int h, const Anim *a, const Words *t);
void scene_free(void);
/* The parts of a picture, to measure what each costs, and to compare with how 0.5 did it. */
enum { PART_BACK = 1, PART_FLOORCAR = 2, PART_BEAMS = 4, PART_FLOOR = 8, PART_CAR = 16, PART_FRONT = 32, PART_ALL = 63, PART_OLD = 64, PART_WHOLE = 128 /* also what is off the screen */ };
extern int scene_parts;
extern int scene_covers;                            /* the window smooths edges by coverage, which has to be cleared too */
extern int scene_corners;                           /* of the car */
extern long scene_gpu_bytes;                        /* points, triangles and pictures handed to the graphics chip */
#endif
