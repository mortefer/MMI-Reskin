#ifndef WINDOW_H
#define WINDOW_H
/* A window with OpenGL ES 2.0. window_qnx.c: the unit. tests/window_mesa.c: a computer. */
int  window_open(int w, int h, int id, int smooth, int *gotSmooth, char *err, int errlen);
/* got: 0 no smooth edges, or how many samples; COVERS() tells whether they are the unit's chip's own kind */
#ifdef __QNX__
#define COVERS(got) ((got) > 0)
#else
#define COVERS(got) ((got) < 0)
#endif
/* Smooth edges are part of the window's format, so they are chosen once, here. Another surface on the same window while it runs
 * (0.27) made the car's screen black for a while (2026-12-30). */
void window_interval(int n);
int  window_swap(void);          /* 0: failed */
void window_close(void);
double window_idle(int *processors);     /* seconds they had nothing to do, all together, since the start; -1 when unknown */
long window_free_kb(void);       /* the machine's free memory, -1 when unknown */
#endif
