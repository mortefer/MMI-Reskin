/* The window on the unit, made with the factory's libdisplayinit as its own programs do. */
#include "window.h"
#include <EGL/egl.h>
#include <dlfcn.h>
#include <stdio.h>
#include <sys/neutrino.h>
#include <sys/stat.h>
#include <sys/syspage.h>
#include <time.h>

static EGLDisplay dpy = EGL_NO_DISPLAY; static EGLSurface sur = EGL_NO_SURFACE; static EGLContext ctx = EGL_NO_CONTEXT;
static int kd; static void *lib; static EGLNativeWindowType win; static EGLConfig cfg;
#define FAIL(...) do { snprintf(err, errlen, __VA_ARGS__); return 0; } while (0)

#ifndef EGL_COVERAGE_BUFFERS_NV
#define EGL_COVERAGE_BUFFERS_NV 0x30E0
#define EGL_COVERAGE_SAMPLES_NV 0x30E1
#endif
/* Smooth edges the chip's own way: it keeps how much of a point is covered, not a colour for each part of it.
 * The usual way, 4 samples, halved the speed (0.5, 2026-12-29). */
static EGLint pick(EGLConfig *c, int samples) {
    EGLint n = 0, a[] = { EGL_SURFACE_TYPE, EGL_WINDOW_BIT, EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 1, EGL_DEPTH_SIZE, 16,
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, samples ? EGL_COVERAGE_BUFFERS_NV : EGL_SAMPLE_BUFFERS, samples ? 1 : 0, samples ? EGL_COVERAGE_SAMPLES_NV : EGL_SAMPLES, samples, EGL_NONE };
    if (!eglChooseConfig(dpy, a, c, 1, &n)) n = 0;
    return n;
}
/* The format for it; got: how many samples. */
static int format(int smooth, EGLConfig *c, int *got) {
    EGLint s = 0;
    if (!(smooth && (pick(c, 5) || pick(c, 2))) && !pick(c, 0)) return 0;
    if (!smooth || !eglGetConfigAttrib(dpy, *c, EGL_COVERAGE_SAMPLES_NV, &s)) s = 0;
    eglGetError(); *got = s; return 1;
}
static const EGLint ca[] = { EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE };
int window_smooth(int smooth, int *got) {
    EGLConfig c; EGLContext x; int s;
    if (!format(smooth, &c, &s)) return 0;
    if ((x = eglCreateContext(dpy, c, ctx, ca)) == EGL_NO_CONTEXT) { printf("smooth edges: no context (0x%x)\n", eglGetError()); return 0; }
    /* A window can have one surface only: the old one has to go first. */
    eglMakeCurrent(dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT); eglDestroySurface(dpy, sur);
    sur = eglCreateWindowSurface(dpy, c, win, NULL);
    if (sur != EGL_NO_SURFACE && eglMakeCurrent(dpy, sur, sur, x)) { eglDestroyContext(dpy, ctx); ctx = x; cfg = c; *got = s; return 1; }
    printf("smooth edges: no surface (0x%x)\n", eglGetError());
    if (sur != EGL_NO_SURFACE) eglDestroySurface(dpy, sur);
    eglDestroyContext(dpy, x); sur = eglCreateWindowSurface(dpy, cfg, win, NULL);
    return sur != EGL_NO_SURFACE && eglMakeCurrent(dpy, sur, sur, ctx) ? 0 : -1;
}
int window_open(int w, int h, int id, int smooth, int *got, char *err, int errlen) {
    void (*init)(int, int); void (*create)(EGLDisplay, EGLConfig, int, int, int, EGLNativeWindowType *, int *);
    lib = dlopen("libdisplayinit.so", RTLD_LAZY);
    if (!lib) FAIL("libdisplayinit.so: %s", dlerror());
    init = (void (*)(int, int))dlsym(lib, "display_init");
    create = (void (*)(EGLDisplay, EGLConfig, int, int, int, EGLNativeWindowType *, int *))dlsym(lib, "display_create_window");
    if (!init || !create) FAIL("libdisplayinit.so is not as expected");
    init(0, 0);
    dpy = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (dpy == EGL_NO_DISPLAY || !eglInitialize(dpy, NULL, NULL)) FAIL("no graphics (0x%x)", eglGetError());
    if (!format(smooth, &cfg, got)) FAIL("no fitting picture format");
    create(dpy, cfg, w, h, id, &win, &kd);
    if (!win) FAIL("the window was not made");
    sur = eglCreateWindowSurface(dpy, cfg, win, NULL);
    if (sur == EGL_NO_SURFACE) FAIL("no window surface (0x%x)", eglGetError());
    eglBindAPI(EGL_OPENGL_ES_API);
    ctx = eglCreateContext(dpy, cfg, EGL_NO_CONTEXT, ca);
    if (ctx == EGL_NO_CONTEXT || !eglMakeCurrent(dpy, sur, sur, ctx)) FAIL("no graphics context (0x%x)", eglGetError());
    eglSwapInterval(dpy, 0);
    /* The driver loads its shader compiler by name at the first shader and says nothing when it is not there. */
    { void *cg = dlopen("libcgdrv.so", RTLD_LAZY); if (!cg) cg = dlopen("/mnt/app/root/lib-target/libcgdrv.so", RTLD_LAZY); printf("shader compiler: %s\n", cg ? "found" : dlerror()); }
    return 1;
}
void window_interval(int n) { eglSwapInterval(dpy, n); }
int window_swap(void) { return eglSwapBuffers(dpy, sur) == EGL_TRUE; }
void window_close(void) {
    /* the window goes with the process: display_destroy_window's arguments are not known */
    if (dpy == EGL_NO_DISPLAY) return;
    eglMakeCurrent(dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    if (ctx != EGL_NO_CONTEXT) eglDestroyContext(dpy, ctx);
    if (sur != EGL_NO_SURFACE) eglDestroySurface(dpy, sur);
    eglTerminate(dpy); dpy = EGL_NO_DISPLAY;
}
/* The kernel (process 1) has one idle thread per processor, numbered from 1; their running time is what nobody used. */
double window_idle(int *n) {
    double sum = 0; int i; struct timespec t; *n = _syspage_ptr->num_cpu;
    for (i = 1; i <= *n; i++) { int c = ClockId(1, i); if (c == -1 || clock_gettime(c, &t)) return -1; sum += t.tv_sec + t.tv_nsec / 1e9; }
    return sum;
}
/* QNX gives the free memory as the size of /proc. */
long window_free_kb(void) { struct stat s; return stat("/proc", &s) ? -1 : (long)(s.st_size / 1024); }
