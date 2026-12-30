/* The whole menu on the centre screen for a minute, turned by itself, to see how fast the unit draws it.
 *
 *   mmi3d live <width> <height> <smooth edges 0|1> <3D file>     the menu itself, see live.c
 *   mmi3d <width> <height> <smooth edges 0|1> <3D file> [seconds per scene] [seconds of fast turning]
 *
 * It only makes a window and draws in it; run.sh puts that window on the screen
 * and takes it off again. Between the two it waits for each other's file:
 *   /tmp/mmi-reskin.ready   from here: the first picture is there
 *   /tmp/mmi-reskin.go      from run.sh: the window is on the screen
 * It ends by itself, on SIGTERM, and if it hangs a second thread ends it. */
#include "live.h"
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
static volatile sig_atomic_t stopping;
static void onsig(int s) { (void)s; stopping = 1; }
#ifdef STEP                         /* the tests: time runs in even steps, however slow the drawing */
static double now(void) { static double t; return t += STEP / 2.; }
#else
static double now(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return t.tv_sec + t.tv_nsec / 1e9; }
#endif
static void *guard(void *a) { int s = *(int *)a; while (s-- > 0) sleep(1); fprintf(stderr, "HUNG: ended by the guard\n"); fflush(NULL); _exit(9); return NULL; }
/* How busy the whole unit is, us included, since the last call: right after its start it has much else to do. */
static int busy(void) { static double t0, i0; double t = now(), i; int n, r; i = window_idle(&n); r = i >= 0 && n > 0 && t > t0 && t0 > 0 ? (int)(100 - (i - i0) * 100 / ((t - t0) * n) + .5) : -1; t0 = t; i0 = i; return r; }
static void say(const char *what) { printf("%s: free memory %.1f MB\n", what, window_free_kb() / 1024.); fflush(stdout); }

static const int RING[] = { K_CAR, K_TEL, K_CONNECT, K_PHONE, K_NAV, K_MEDIA, K_RADIO, K_SOUND };
static const char *NAME[] = { "Car", "Telephone", "Audi connect", "Android Auto", "Navigation", "Media", "Radio", "Sound" };
#define N ((int)(sizeof RING / sizeof *RING))
/* a hand at the knob: seconds, clicks (one by one), seconds between them */
static const float HAND[][3] = { { .6f, 6, .11f }, { 2.f, -4, .10f }, { 3.2f, 1, .1f }, { 4.2f, 5, .09f }, { 5.3f, -8, .13f } };
static int hand(float a, float b) { int i, k, n = 0; for (i = 0; i < 5; i++) for (k = 0; k < (int)(HAND[i][1] < 0 ? -HAND[i][1] : HAND[i][1]); k++) { float t = HAND[i][0] + k * HAND[i][2]; if (t > a && t <= b) n += HAND[i][1] < 0 ? -1 : 1; } return n; }

/* What each part of a picture costs, in the heaviest scene standing still: all of it, then without one part at a time. */
static void costs(int w, int h, Anim *a, Words *t) {
    static const struct { int parts, small; const char *name; } C[] = { { PART_ALL, 0, "all of it" }, { PART_ALL | PART_OLD, 0, "as in 0.5" }, { PART_ALL | PART_WHOLE, 0, "with what is off the screen" }, { PART_ALL, 1, "a quarter of the points" }, { PART_LIGHTS, 0, "nothing, not even the scene's lights" }, { PART_EMPTY, 0, "an empty picture" }, { PART_EMPTY, 1, "a quarter of an empty picture" }, { PART_ALL | PART_LIGHTS, 0, "without the scene's lights" }, { PART_ALL & ~PART_BACK, 0, "without the background" }, { PART_ALL & ~PART_FLOORCAR, 0, "without the car in the floor" },
        { PART_ALL & ~PART_BEAMS, 0, "without the beams" }, { PART_ALL & ~PART_FLOOR, 0, "without the floor" }, { PART_ALL & ~PART_CAR, 0, "without the car" }, { PART_ALL & ~PART_FRONT, 0, "without the ring and words" }, { PART_ALL, 0, "all of it again" } }; unsigned i;
    anim_to(a, 1); for (i = 0; i < 720; i++) anim_step(a, 1 / 240.f);
    window_interval(0);
    for (i = 0; i < sizeof C / sizeof *C && !stopping; i++) { int n = 0, k; double b, e; clock_t c;
        scene_parts = C[i].parts; t->line = C[i].name;
        for (k = 0; k < 3; k++) { scene_draw(C[i].small ? w / 2 : w, C[i].small ? h / 2 : h, a, t); window_swap(); }
        glFinish(); b = e = now(); c = clock();
        while (!stopping && e - b < .9) { scene_draw(C[i].small ? w / 2 : w, C[i].small ? h / 2 : h, a, t); window_swap(); n++; e = now(); }
        glFinish(); e = now(); if (n) printf("cost %s: %.1f ms, processor %.1f ms\n", C[i].name, (e - b) * 1000 / n, (double)(clock() - c) * 1000 / CLOCKS_PER_SEC / n);
        fflush(stdout); }
    scene_parts = PART_ALL;
}

int main(int argc, char **argv) {
    static Anim an; Words tx = { "", "", "3D test", NULL, "V6 TDI", 0, 0, 0 }; static int limit; clock_t cpu; char err[256] = "?", right[32] = "", line[64]; int w, h, smooth, got = 0, i, rc = 0; float each = 3, turn = 6; pthread_t th; double t0; long low, f;
    if ((argc == 6 || argc == 8) && !strcmp(argv[1], "live")) {      /* the last two: which car, as the unit is coded */
        w = atoi(argv[2]); h = atoi(argv[3]);
        if (w < 320 || w > 1920 || h < 200 || h > 1080) { fprintf(stderr, "size %d x %d refused\n", w, h); return 2; }
        return live(w, h, atoi(argv[4]), argv[5], scene_which(argc == 8 ? atoi(argv[6]) : 0, argc == 8 ? atoi(argv[7]) : 0)); }
    if (argc < 5) { fprintf(stderr, "mmi3d <width> <height> <smooth 0|1> <3D file> [s s]\n"); return 2; }
    w = atoi(argv[1]); h = atoi(argv[2]); smooth = atoi(argv[3]);
    if (w < 320 || w > 1920 || h < 200 || h > 1080) { fprintf(stderr, "size %d x %d refused\n", w, h); return 2; }
    if (argc > 5) each = atof(argv[5]);
    if (argc > 6) turn = atof(argv[6]);
    if (!(each >= .5f && each <= 6)) each = 3;
    if (!(turn >= .5f && turn <= 10)) turn = 6;
    limit = (int)(each * N + turn * 2) + 42; if (limit > 85) limit = 85;
    signal(SIGTERM, onsig); signal(SIGINT, onsig); signal(SIGHUP, SIG_IGN); signal(SIGPIPE, SIG_IGN);
    unlink(TMP ".ready");
    if (pthread_create(&th, NULL, guard, &limit)) { printf("ERROR: no guard, not starting\n"); return 1; }
    if (window_idle(&i) >= 0) printf("the unit has been on for %.1f minutes\n", now() / 60);
    busy(); say("start"); low = window_free_kb();
    if (low >= 0 && low < NEED_KB) { printf("ERROR: too little free memory, not starting\n"); return 4; }
    if (!scene_read(argv[4], scene_which(0, 0))) { printf("ERROR: no thread to read the car\n"); return 1; }
    t0 = now();
    if (!window_open(w, h, WINDOW_ID, smooth, &got, err, sizeof err)) { printf("ERROR: %s\n", err); scene_free(); return 6; }
    printf("graphics: %s, %s\nwindow %d x %d, smooth edges %s\n", (const char *)glGetString(GL_RENDERER), (const char *)glGetString(GL_VERSION), w, h, got ? "on" : smooth ? "NOT AVAILABLE" : "off");
    scene_covers = COVERS(got);
    if (!scene_stage(err, sizeof err)) { printf("ERROR: %s\n", err); scene_free(); window_close(); return 7; }
    anim_init(&an, RING, N, 0); an.there = 0; tx.title = NAME[0]; tx.line = "loading"; scene_draw(w, h, &an, &tx); glFinish(); window_swap();
    printf("the empty stage after %.2f s\n", now() - t0); say("ready");
    { FILE *r = fopen(TMP ".ready", "w"); if (r) { fputs("1\n", r); fclose(r); } }
    /* the stage until the car is read; it stays for a second even if the car is faster, to be seen */
    {   double t = now(), last = t, begin = t, shown = 0, worst = 0; long n = 0; int car = 0; window_interval(1);
        while (!stopping && an.there < 1) {
            t = now(); if (shown > 0) { n++; if (n > 1 && t - last > worst) worst = t - last; }
            if (!(shown > 0)) { if (!access(TMP ".go", F_OK)) shown = t; else if (t - begin > 10) { printf("ERROR: nobody put the window on the screen\n"); stopping = 1; rc = 8; break; } else if (car) usleep(20000); }
            if (!car && (car = scene_more(err, sizeof err)) < 0) { printf("ERROR: %s\n", err); stopping = 1; rc = -car; break; }
            if (car && shown > 0 && t - shown >= 1) an.coming = 1;
            anim_step(&an, (float)(t - last)); last = t; scene_draw(w, h, &an, &tx);
            if (!window_swap()) { printf("ERROR: a picture was refused\n"); stopping = 1; rc = 6; }
        }
        if (!rc && n) printf("loading: %ld pictures in %.2f s, longest %.0f ms, unit busy %d %%\n", n, t - shown, worst * 1000, busy());
        say("car there"); }
    tx.right = right;
    /* each scene by itself as fast as it goes, then fast turning: as fast as it goes, and in step with the screen */
    for (i = 0; i < N + 2 && !stopping; i++) {
        int fast = i >= N, pace = i == N + 1; float secs = fast ? turn : each, skip = fast ? 0 : each * .3f; double begin, last, mark, t; double worst = 0, from; long n = 0, nm = 0, all; static float free_fps;
        if (fast) { anim_to(&an, 0); } else { anim_to(&an, i); snprintf(line, sizeof line, "%d of %d", i + 1, N); }
        window_interval(pace); begin = last = mark = from = now(); cpu = clock(); all = 0;
        while (!stopping && (t = now()) - begin < secs) {
            if (fast) { int c = hand((float)(last - begin), (float)(t - begin)); if (c) anim_turn(&an, c); snprintf(line, sizeof line, pace ? "fast turning, in step with the screen" : "fast turning"); }
            anim_step(&an, (float)(t - last)); tx.title = NAME[anim_front(&an)]; tx.line = line;
            if (t - last > worst && n > 1) worst = t - last;
            last = t; if (n == 0 || t - begin < skip) { from = t; n = 0; }
            if (t - mark >= .5) { snprintf(right, sizeof right, "%.0f fps", nm / (t - mark)); nm = 0; mark = t;
                f = window_free_kb(); if (f >= 0) { if (f < low) low = f; if (f < STOP_KB) { printf("ERROR: memory ran low (%ld KB), stopped\n", f); stopping = 1; rc = 4; } } }
            scene_draw(w, h, &an, &tx);
            if (!window_swap()) { printf("ERROR: a picture was refused\n"); stopping = 1; rc = 6; }
            n++; nm++; all++;
        }
        t = now(); { float fps = t > from ? n / (t - from) : 0;
            if (pace) printf("%d Fast turning: fastest %.1f fps, in step with the screen %.1f fps, worst wait %.0f ms\n", N + 1, free_fps, fps, worst * 1000);
            else if (fast) free_fps = fps;
            else printf("%d %s: fastest %.1f fps, longest picture %.0f ms, processor %.0f ms, unit busy %d %%\n", i + 1, NAME[i], fps, worst * 1000, all ? (double)(clock() - cpu) * 1000 / CLOCKS_PER_SEC / all : 0, busy()); }
        while ((f = glGetError())) printf("ERROR: graphics 0x%lx\n", f);
        fflush(stdout);
    }
    if (!stopping) costs(w, h, &an, &tx);
    while ((f = glGetError())) printf("ERROR: graphics 0x%lx\n", f);
    printf("least free memory %.1f MB\n", low / 1024.);
    scene_free(); window_close(); say("closed"); unlink(TMP ".ready");
    /* Last: the phone app reads the end of the result. */
    printf(stopping && !rc ? "STOPPED\n" : rc ? "FAILED\n" : "DONE\n"); fflush(stdout);
    return rc;
}
