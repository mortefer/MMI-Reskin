/* The menu itself: follows the stock main menu, from the start of the unit to its end.
 *
 *   mmi3d live <width> <height> <smooth edges 0|1> <3D file> [<type> <line>: the car, as the unit is coded]
 *
 *   /tmp/mmi-reskin.ready   from here: the window has a picture
 *   /tmp/mmi-reskin.go      from menu.sh: the window has its place in the screen setup
 *   /tmp/mmi-reskin.menu    from our Java: what the menu shows
 *   /tmp/mmi-reskin.alive   from here, ten times a second: when it stops counting, the stock menu comes back
 *                           with a c behind the number once the car is there: from then on a station may show it
 * It draws only while the menu or a screen with a scene of ours behind it is on. */
#include "live.h"
#include "scene.h"
#include "window.h"
#include <GLES2/gl2.h>
#include <fcntl.h>
#include <pthread.h>
#ifdef __QNX__
#include <sched.h>
#endif
#include <signal.h>
#include <stdio.h>
#include <string.h>
#include <time.h>
#include <unistd.h>
#ifndef TMP
#define TMP "/tmp/mmi-reskin"
#endif
#define WINDOW_ID 5
#define NEED_KB (60 * 1024)
#define STOP_KB (25 * 1024)
#define HANG 10                     /* seconds without a turn of the loop */
static volatile sig_atomic_t stopping; static volatile unsigned turns;
static void onsig(int s) { (void)s; stopping = 1; }
static double now(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return t.tv_sec + t.tv_nsec / 1e9; }
static void *guard(void *a) { unsigned last = turns; int still = 0; (void)a; for (;;) { sleep(1); still = turns == last ? still + 1 : 0; last = turns; if (still >= HANG) { fprintf(stderr, "HUNG: ended by the guard\n"); fflush(NULL); _exit(9); } } return NULL; }
static int look(Menu *m) { char b[MENU_SIZE]; int n, f = open(TMP ".menu", O_RDONLY); if (f < 0) return 0; n = read(f, b, sizeof b); close(f); return n > 0 && menu_parse(b, n, m); }
static void same(Anim *a, const Menu *m) { int i, k[MAXITEMS], c = a->coming; float th = a->there; for (i = 0; i < m->n; i++) k[i] = menu_kind(m->id[i]); anim_init(a, k, m->n, menu_entry(m)); a->there = th; a->coming = c; anim_height(a, m->level, m->arrows, m->front == m->active); if (a->held) a->ride = a->height; }
static int list_changed(const Menu *a, const Menu *b) { return a->n != b->n || memcmp(a->id, b->id, sizeof a->id); }

static const Which *chosen(const Settings *s, int type, int line) { const Which *w = scene_named(s->car); return w ? w : scene_which(type, line); }

int live(int w, int h, int smooth, const char *kzb, int type, int line) {
    static Anim an, st; static Menu m, was; static Settings set, now_set; const Which *which = (settings_read(&set), chosen(&set, type, line)); Words tx = { NULL, NULL, NULL, NULL, which->engine, 0, 0, 0 }; char err[256] = "?"; int got = 0, i, rc = 0, beat = -1, car = 0, left = 0; long behinds = 0; pthread_t th;
    double last, t, closed = -9, beaten = 0, checked = 0, worst = 0, opened = 0; long f, frames = 0; unsigned count = 0;
    signal(SIGTERM, onsig); signal(SIGINT, onsig); signal(SIGHUP, SIG_IGN); signal(SIGPIPE, SIG_IGN);
#ifdef __QNX__
    setprio(0, 10);                     /* the interface that starts us has 12: it comes first */
#endif
    unlink(TMP ".ready"); unlink(TMP ".alive");
    f = window_free_kb(); printf("the car: %d %d, %s, %s\n", which->type, which->line, set.colour, set.shine ? "with lamps" : "without lamps"); scene_paint(set.colour); scene_shine(set.shine); printf("live: free memory %.1f MB, unit on for %.1f s\n", f / 1024., now()); fflush(stdout);
    if (f >= 0 && f < NEED_KB) { printf("ERROR: too little free memory, not starting\n"); return 4; }
    if (!scene_read(kzb, which)) { printf("ERROR: no thread to read the car\n"); return 1; }
    if (!window_open(w, h, WINDOW_ID, smooth, &got, err, sizeof err)) { printf("ERROR: %s\n", err); scene_free(); return 6; }
    scene_covers = COVERS(got);
    if (!scene_stage(err, sizeof err)) { printf("ERROR: %s\n", err); scene_free(); window_close(); return 7; }
    { static const int first[] = { K_CAR }; anim_init(&an, first, 1, 0); an.there = 0; }
    scene_draw(w, h, &an, &tx); glFinish(); window_swap(); window_interval(1);
    { FILE *r = fopen(TMP ".ready", "w"); if (r) { fputs("1\n", r); fclose(r); } }
    printf("ready: free memory %.1f MB, unit on for %.1f s\n", window_free_kb() / 1024., now()); fflush(stdout);
    for (i = 0; i < 200 && !stopping && access(TMP ".go", F_OK); i++) usleep(100000);
    if (access(TMP ".go", F_OK)) { printf("ERROR: the window got no place on the screen\n"); stopping = 1; rc = 8; }
    else if ((beat = open(TMP ".alive", O_WRONLY | O_CREAT | O_TRUNC, 0644)) < 0) { printf("ERROR: no " TMP ".alive\n"); stopping = 1; rc = 8; }
    if (!stopping && pthread_create(&th, NULL, guard, NULL)) { printf("ERROR: no guard, not starting\n"); stopping = 1; rc = 1; }
    last = now();
    while (!stopping) {
        turns++; t = now();
        if (t - beaten >= .1) { char b[16]; snprintf(b, sizeof b, "%010u%c\n", ++count, car ? 'c' : ' '); if (pwrite(beat, b, 12, 0) != 12) { printf("ERROR: cannot tell that we are here\n"); rc = 8; break; } beaten = t; }
        if (t - checked >= 1) { checked = t; f = window_free_kb(); if (f >= 0 && f < STOP_KB) { printf("ERROR: memory ran low (%ld KB), stopped\n", f); rc = 4; break; }
            settings_read(&now_set);    /* looked at once a second: chosen in the settings meanwhile */
            if (memcmp(&now_set, &set, sizeof set)) { set = now_set; if (chosen(&set, type, line) != which) { printf("another car: %s\n", set.car); rc = ANOTHER_CAR; break; }
                scene_paint(set.colour); scene_shine(set.shine); scene_behind_new(); printf("now %s, %s\n", set.colour, set.shine ? "with lamps" : "without lamps"); fflush(stdout); } }
        if (!car) {                     /* a menu opened this early sees the empty stage first */
            if ((car = scene_more(err, sizeof err)) < 0) { printf("ERROR: %s\n", err); rc = -car; break; }
            if (car) { an.coming = 1; if (!m.shown) an.there = 1; printf("the car is there, unit on for %.1f s\n", t); fflush(stdout); } }
        was = m; look(&m);
        if (was.shown && !m.shown) closed = t;
        if (was.shown) left = was.front;
        if (m.behind && car && (i = scene_behind_kind(m.behind)) >= 0) {        /* behind one of the unit's own screens */
            if (was.behind != m.behind || !st.n) {
                anim_init(&st, &i, 1, 0); last = t;
                /* It stands there already; only the station's comes near, unless one was looking at it in the menu. */
                if (m.behind != SCENE_STATION || (t - closed < 2 && menu_kind(left) == K_RADIO)) st.E[i] = st.Z[i] = 1;
                if (!behinds++ || m.behind == SCENE_STATION) { printf("behind a screen: %d, unit on for %.1f s\n", m.behind, t); fflush(stdout); } }
            anim_step(&st, (float)(t - last)); last = t;
            i = scene_behind(w, h, m.behind, &st);
            if (!window_swap()) { printf("ERROR: a picture was refused\n"); rc = 6; break; }
            while ((f = glGetError())) printf("ERROR: graphics 0x%lx\n", f);
            if (i) { int k; for (k = 0; k < 3; k++) usleep(20000); }        /* the lights need no more than a dozen pictures a second */
            continue; }
        if (!m.shown) {
            if (was.shown) { printf("shown for %.1f s, %ld pictures, longest %.0f ms\n", t - opened, frames, worst * 1000); fflush(stdout); }
            if (car) an.there = 1;
            usleep(car ? 25000 : 2000); last = now(); continue; }
        if (!was.shown || list_changed(&m, &was)) { same(&an, &m); if (!was.shown) { if (!opened) { printf("first shown, unit on for %.1f s%s\n", t, car ? "" : ", empty stage"); fflush(stdout); } opened = last = t; frames = 0; worst = 0; } }
        else if (m.front != was.front) anim_to(&an, menu_entry(&m));
        for (tx.active = tx.off = i = 0; i < m.n; i++) { if (m.id[i] == m.active) tx.active = i + 1; if (!m.usable[i]) tx.off |= 1 << i; }
        tx.arrows = m.arrows; anim_height(&an, m.level, m.arrows, m.front == m.active);
        if (frames > 1 && t - last > worst) worst = t - last;
        anim_step(&an, (float)(t - last)); last = t;
        i = anim_front(&an); tx.title = i < m.n ? m.name[i] : NULL;
        scene_draw(w, h, &an, &tx); frames++;
        if (!window_swap()) { printf("ERROR: a picture was refused\n"); rc = 6; break; }
        while ((f = glGetError())) printf("ERROR: graphics 0x%lx\n", f);
    }
    if (beat >= 0) close(beat);
    unlink(TMP ".alive"); unlink(TMP ".ready");
    printf(rc && rc != ANOTHER_CAR ? "FAILED\n" : "STOPPED\n"); fflush(stdout);
    scene_free(); window_close(); return rc;
}
