#ifndef SCENE_H
#define SCENE_H
#include "anim.h"
#include "kzb.h"
/* Draws the menu with OpenGL ES 2.0. Needs a current context. */
typedef struct { const char *title, *line, *left, *right, *engine; } Words;     /* each may be NULL, but engine */
int  scene_init(Car *c, char *err, int errlen);     /* the car's memory may be freed after it */
void scene_draw(int w, int h, const Anim *a, const Words *t);
void scene_free(void);
extern long scene_gpu_bytes;                        /* points, triangles and pictures handed to the graphics chip */
#endif
