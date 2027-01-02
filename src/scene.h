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
    const char *key;        /* what the lower right key does; may be NULL */
    int car;                /* the entry of the car's own menu + 1: it keeps its icon whichever drive mode is seen there; 0: none */
    int hint;               /* a card over that key's name: a colour can be chosen there */
} Words;
/* The empty stage comes first and the car while one looks at it:
 *   scene_read     starts reading the car in a second thread; needs no context yet
 *   scene_stage    what the empty stage needs; from here on scene_draw works
 *   scene_more     a little more of the car for the chip, once per picture: 0 not yet, 1 it is there, below 0 failed
 * scene_init does all of it at once, for the tests; the car's memory may be freed after it. */
typedef struct { int type, line; const char *scene, *atlas, *engine, *name; } Which;
const Which *scene_which(int type, int line);            /* never NULL: an unknown car gets the nearest */
/* May be changed at any time; what is drawn next has it. The names: silver white black grey blue red brown green. */
int  scene_paint(const char *name);                     /* 0: no such colour, it stays as it is */
const float *scene_colour(int silver);                  /* of the paint now, or of the silver */
void scene_tilts(float *least, float *most);           /* how far that tilt may go, from the last picture */
void scene_orbit(float yaw, float tilt);                /* the car turned by hand, and the camera higher (above 0) or lower: radians, 0 0 as the scene is made */
void scene_lamps(int lit, float sweep);                 /* the lights that are on in the real car, see Drive in drive.h; -1: not known, then they only glint. Only seen with scene_shine */
void scene_shine(int on);                               /* lamps mirrored in paint and windows, and lights that dazzle */
const Which *scene_named(const char *name);             /* a6 s6 a6avant s6avant rs6avant a6allroad a7 s7 rs7; NULL: none of them */
int  scene_read(const char *file, const Which *which);
int  scene_stage(char *err, int errlen);
int  scene_more(char *err, int errlen);
int  scene_next(const char *file, const Which *which);     /* another car instead, once one is there: then scene_more again */
int  scene_init(Car *c, char *err, int errlen);
/* Other wheels than the car's own. The unit's file has four designs; they are at the same place on all nine cars. A set is read beside the car,
 * which keeps its own: they are back at once, and stay when a set cannot be read. */
int  scene_wheels(const char *name);                    /* auto: the car's own; a6 s6 rs6 rs7; 0: no such. Before scene_read: they come with the car. Seen once they are there */
int  scene_wheels_more(const char *file, int page);     /* once per picture while the car is there; page: 1 our page is on (pictures of the wheels), 2 all designs are wanted. 1: nothing is left to do */
int  scene_wheels_there(const char *name);              /* 1 yes, 0 not yet, -1 they could not be read */
int  scene_busy(void);                                  /* something is being read: scene_next would not work now */
void scene_draw(int w, int h, const Anim *a, const Words *t);
/* The scene behind one of the unit's own screens, by the number of the shade over it, for an Anim with its kind alone.
 * 1: only the lights were drawn, which costs little. scene_behind_new: draw the car anew, it looks different now. */
enum { SCENE_STATION = 10017 };                         /* the playing station */
int  scene_behind_kind(int number);                     /* -1: no such scene */
int  scene_behind(int w, int h, int number, const Anim *a);
void scene_behind_new(void);
int  scene_behind_number(int i);                        /* of the i-th scene, -1 after the last */
int  scene_behind_way(void);                            /* how the last one was drawn: 1 lights and one picture over them, 2 the slower way, 0 all of it */
/* Our own page "My car": the car as it would be, and a ring of choices before it. */
typedef struct { const char *icon, *text, *paint, *wheels; } Button;      /* one of them: a letter of the icons, a short text, a paint's name or that of wheels */
typedef struct { const char *head, *title, *line, *back; int active; float near, faint; } Page;     /* active: the choice that is set, as entry + 1; 0: none. near: 0 the whole car, 1 its front wheel; faint: 1 the ring is not to be seen yet */
void scene_page(int w, int h, const Anim *car, const Anim *ring, const Button *b, const Page *p);
void scene_free(void);
/* The parts of a picture, to measure what each costs, and to compare with how 0.5 did it. */
enum { PART_BACK = 1, PART_FLOORCAR = 2, PART_BEAMS = 4, PART_FLOOR = 8, PART_CAR = 16, PART_FRONT = 32, PART_ALL = 63, PART_OLD = 64, PART_LIGHTS = 256 /* set: the lights of the scene are left out */, PART_EMPTY = 512 /* set: a cleared picture and no more */, PART_LATE = 1024 /* set: the car after what is behind it */, PART_WHOLE = 128 /* also what is off the screen */ };
extern int scene_parts;
extern int scene_covers;                            /* the window smooths edges by coverage, which has to be cleared too */
extern int scene_corners;                           /* of the car */
extern long scene_gpu_bytes;                        /* points, triangles and pictures handed to the graphics chip */
#endif
