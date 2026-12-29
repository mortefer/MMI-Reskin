#ifndef SCENE_H
#define SCENE_H
#include "kzb.h"
/* Draws the allroad scene with OpenGL ES 2.0. Needs a current context. */
int  scene_init(Car *c, char *err, int errlen);     /* the car's memory may be freed after it */
void scene_draw(int w, int h, float t, int stage, const char *title, const char *line, const char *right, const char *left);
void scene_free(void);
extern long scene_gpu_bytes;                        /* points, triangles and pictures handed to the graphics chip */
#endif
