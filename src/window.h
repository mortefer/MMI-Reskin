#ifndef WINDOW_H
#define WINDOW_H
/* A window with OpenGL ES 2.0. window_qnx.c: the unit. tests/window_mesa.c: a computer. */
int  window_open(int w, int h, int id, int smooth, int *gotSmooth, char *err, int errlen);
void window_interval(int n);
int  window_swap(void);          /* 0: failed */
void window_close(void);
long window_free_kb(void);       /* the machine's free memory, -1 when unknown */
#endif
