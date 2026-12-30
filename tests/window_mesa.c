/* The same window on a computer: Mesa draws into memory. FRAMES=n saves a picture every n
 * frames to /out; STEP=s makes the time run in steps, so that slow drawing shows it all. */
#define _GNU_SOURCE
#include "../src/window.h"
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES2/gl2.h>
#include <stdio.h>
#include <stdlib.h>
static EGLDisplay d; static EGLSurface s; static EGLContext c; static int W, H, n, every, k;
static EGLSurface made(int smooth, EGLContext with, EGLContext *x, int *got) {
    EGLint a[] = { EGL_SURFACE_TYPE, EGL_PBUFFER_BIT, EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8, EGL_DEPTH_SIZE, 16, EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, EGL_SAMPLES, smooth ? 4 : 0, EGL_NONE };
    EGLint pb[] = { EGL_WIDTH, W, EGL_HEIGHT, H, EGL_NONE }, ca[] = { EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE }, cnt = 0, sm = 0; EGLConfig f;
    if (!eglChooseConfig(d, a, &f, 1, &cnt) || !cnt || (*x = eglCreateContext(d, f, with, ca)) == EGL_NO_CONTEXT) return EGL_NO_SURFACE;
    eglGetConfigAttrib(d, f, EGL_SAMPLES, &sm); *got = sm; return eglCreatePbufferSurface(d, f, pb);
}
int window_open(int w, int h, int id, int smooth, int *got, char *err, int l) {
    (void)id; W = w; H = h; if (getenv("FRAMES")) every = atoi(getenv("FRAMES"));
    d = eglGetPlatformDisplay(EGL_PLATFORM_SURFACELESS_MESA, EGL_DEFAULT_DISPLAY, NULL);
    if (!eglInitialize(d, 0, 0) || !eglBindAPI(EGL_OPENGL_ES_API) || (s = made(smooth, EGL_NO_CONTEXT, &c, got)) == EGL_NO_SURFACE) { snprintf(err, l, "egl 0x%x", eglGetError()); return 0; }
    return eglMakeCurrent(d, s, s, c);
}
void window_interval(int i) { (void)i; }
int window_swap(void) {
    if (every && n++ % every == 0) { char p[64]; unsigned char *b = malloc(W * H * 4); FILE *f; int y, x; glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, b); snprintf(p, sizeof p, "/out/f%04d.ppm", k++); f = fopen(p, "wb"); fprintf(f, "P6 %d %d 255\n", W, H); for (y = H - 1; y >= 0; y--) for (x = 0; x < W; x++) fwrite(b + (y * W + x) * 4, 3, 1, f); fclose(f); free(b); }
    glFinish(); return 1;
}
void window_close(void) { eglMakeCurrent(d, 0, 0, 0); eglDestroyContext(d, c); eglDestroySurface(d, s); eglTerminate(d); }
double window_idle(int *n) { *n = 0; return -1; }
long window_free_kb(void) { return getenv("LOWMEM") ? 30000 : 500000; }
