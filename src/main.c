/* The allroad, turning on the centre screen for a minute, to see how fast the unit draws it.
 *
 *   mmi3d <width> <height> <smooth edges 0|1> <3D file> [seconds per part, 3 numbers]
 *
 * It only makes a window and draws in it; run.sh puts that window on the screen
 * and takes it off again. Between the two it waits for each other's file:
 *   /tmp/mmi-reskin.ready   from here: the first picture is there
 *   /tmp/mmi-reskin.go      from run.sh: the window is on the screen
 * It ends by itself, on SIGTERM, and if it hangs a second thread ends it. */
#include "scene.h"
#include "window.h"
#include <GLES2/gl2.h>
#include <pthread.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>
#ifndef TMP
#define TMP "/tmp/mmi-reskin"
#endif
#define WINDOW_ID 5                 /* no window of the unit has this number */
#define NEED_KB (60 * 1024)         /* do not even start with less free memory */
#define STOP_KB (25 * 1024)         /* stop when so little is left */
#define FREE_S 3.                   /* the first seconds of a part: as fast as it goes */
static volatile sig_atomic_t stopping;
static void onsig(int s) { (void)s; stopping = 1; }
static double now(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return t.tv_sec + t.tv_nsec / 1e9; }
static void *guard(void *a) { int s = *(int *)a; while (s-- > 0) sleep(1); fprintf(stderr, "HUNG: ended by the guard\n"); fflush(NULL); _exit(9); return NULL; }
static void say(const char *what) { printf("%s: free memory %.1f MB\n", what, window_free_kb() / 1024.); fflush(stdout); }

int main(int argc, char **argv) {
    static Car car; static int limit; char err[256] = "?"; int w, h, smooth, got = 0, i, rc = 0; float secs[3] = { 12, 14, 32 }; pthread_t th; double t0, sum = 0; long low, f;
    static const char *name[3] = { "Car only", "Floor and lights", "Bonnet and engine" };
    if (argc < 5) { fprintf(stderr, "mmi3d <width> <height> <smooth 0|1> <3D file> [s s s]\n"); return 2; }
    w = atoi(argv[1]); h = atoi(argv[2]); smooth = atoi(argv[3]);
    if (w < 320 || w > 1920 || h < 200 || h > 1080) { fprintf(stderr, "size %d x %d refused\n", w, h); return 2; }
    for (i = 0; i < 3 && argc > 5 + i; i++) secs[i] = atof(argv[5 + i]);
    for (i = 0; i < 3; i++) { if (!(secs[i] >= 0 && secs[i] <= 60)) secs[i] = 0; sum += secs[i]; }
    limit = (int)sum + 25; if (limit > 85) limit = 85;
    signal(SIGTERM, onsig); signal(SIGINT, onsig); signal(SIGHUP, SIG_IGN); signal(SIGPIPE, SIG_IGN);
    unlink(TMP ".ready");
    if (pthread_create(&th, NULL, guard, &limit)) { printf("ERROR: no guard, not starting\n"); return 1; }
    say("start"); low = window_free_kb();
    if (low >= 0 && low < NEED_KB) { printf("ERROR: too little free memory, not starting\n"); return 4; }
    t0 = now();
    if (!kzb_load(argv[4], "/Scenes/AU572_Allroad_PA_Geometry/", "/Resource Files/Images/Texture_Car/Atlas_A6_PA_Allroad_1024.png", &car, err, sizeof err)) { printf("ERROR: %s\n", err); return 5; }
    printf("car read in %.2f s\n", now() - t0); say("car read");
    if (!window_open(w, h, WINDOW_ID, smooth, &got, err, sizeof err)) { printf("ERROR: %s\n", err); kzb_free(&car); return 6; }
    printf("graphics: %s, %s\nwindow %d x %d, smooth edges %s\n", (const char *)glGetString(GL_RENDERER), (const char *)glGetString(GL_VERSION), w, h, got ? "on" : smooth ? "NOT AVAILABLE" : "off");
    t0 = now(); i = scene_init(&car, err, sizeof err); kzb_free(&car);
    if (!i) { printf("ERROR: %s\n", err); scene_free(); window_close(); return 7; }
    printf("prepared in %.2f s, %.1f MB on the graphics chip\n", now() - t0, scene_gpu_bytes / 1048576.);
    scene_draw(w, h, 0, 1, "MMI", "starting", "", "3D test"); glFinish(); window_swap(); say("ready");
    { FILE *r = fopen(TMP ".ready", "w"); if (r) { fputs("1\n", r); fclose(r); } }
    for (i = 0; i < 100 && !stopping && access(TMP ".go", F_OK); i++) { usleep(100000); scene_draw(w, h, 0, 1, "MMI", "starting", "", "3D test"); window_swap(); }
    if (access(TMP ".go", F_OK)) { printf("ERROR: nobody put the window on the screen\n"); stopping = 1; rc = 8; }
    for (i = 0; i < 3 && !stopping; i++) {
        double begin = now(), last = begin, mark = begin, t = begin, worst = 0, vb = 0; long n = 0, nf = 0, nm = 0; char right[32] = "", line[64]; int paced = 0; float raw = 0, fps = 0;
        if (secs[i] <= 0) continue;
        window_interval(0);
        while (!stopping && (t = now()) - begin < secs[i]) {
            if (!paced && t - begin >= FREE_S) { window_interval(1); paced = 1; raw = nf / (t - begin); vb = t; n = 0; worst = 0; last = t; }
            if (t - mark >= .5) { fps = nm / (t - mark); nm = 0; mark = t; snprintf(right, sizeof right, "%.0f fps", fps);
                f = window_free_kb(); if (f >= 0) { if (f < low) low = f; if (f < STOP_KB) { printf("ERROR: memory ran low (%ld KB), stopped\n", f); stopping = 1; rc = 4; } } }
            if (paced) snprintf(line, sizeof line, "%d of 3    fastest %.0f fps    worst wait %.0f ms", i + 1, raw, worst * 1000); else snprintf(line, sizeof line, "%d of 3    measuring", i + 1);
            scene_draw(w, h, (float)(t - begin), i + 1, name[i], line, right, got ? "3D test, smooth edges" : "3D test");
            if (!window_swap()) { printf("ERROR: a picture was refused\n"); stopping = 1; rc = 6; }
            if (paced && n > 2 && t - last > worst) worst = t - last;
            last = t; n++; nf++; nm++;
        }
        t = now(); if (!paced) { raw = nf / (t - begin); }
        printf("%d %s: fastest %.1f fps", i + 1, name[i], raw); if (paced && t > vb) printf(", in step with the screen %.1f fps, worst wait %.0f ms", n / (t - vb), worst * 1000); printf("\n");
        while ((f = glGetError())) printf("ERROR: graphics 0x%lx\n", f);
        say("after it");
    }
    printf("least free memory %.1f MB\n", low / 1024.);
    printf(stopping && !rc ? "STOPPED\n" : rc ? "FAILED\n" : "DONE\n"); fflush(stdout);
    scene_free(); window_close(); say("closed"); unlink(TMP ".ready");
    return rc;
}
