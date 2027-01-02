/* The menu itself: follows the stock main menu, from the start of the unit to its end.
 *
 *   mmi3d live <width> <height> <smooth edges 0|1> <3D file> [<type> <line>: the car, as the unit is coded]
 *
 *   /tmp/mmi-reskin.ready   from here: the window has a picture
 *   /tmp/mmi-reskin.go      from menu.sh: the window has its place in the screen setup
 *   /tmp/mmi-reskin.menu    from our Java: what the menu shows
 *   /tmp/mmi-reskin.lights  from our Java: the real car's lights, and how fast its wheels turn, roughly; see drive.h
 *   /tmp/mmi-reskin.turn    from our Java: the finger on the touch pad, see turn.h
 *   /tmp/mmi-reskin.alive   from here, ten times a second: when it stops counting, the stock menu comes back
 *                           with a c behind the number once the car is there: from then on a station may show it
 * It draws only while the menu, our page or a screen with a scene of ours behind it is on. */
#include "live.h"
#include "drive.h"
#include "turn.h"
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
#define REST 2.5                    /* seconds after the knob moved: then calmer, CALM s from one picture of the menu to the next */
#define CALM (1 / 15.)
#define HANG 10                     /* seconds without a turn of the loop */
#define SLOW .35                    /* so long for one turn of it: a stall one sees */
#ifndef APART
#define APART 30                    /* seconds from one word about stalls to the next */
#endif
static volatile sig_atomic_t stopping; static unsigned turns;
static void onsig(int s) { (void)s; stopping = 1; }
static double now(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return t.tv_sec + t.tv_nsec / 1e9; }
static void *guard(void *a) { unsigned last = __atomic_load_n(&turns, __ATOMIC_RELAXED), is; int still = 0; (void)a; for (;;) { sleep(1); is = __atomic_load_n(&turns, __ATOMIC_RELAXED); still = is == last ? still + 1 : 0; last = is; if (still >= HANG) { fprintf(stderr, "HUNG: ended by the guard\n"); fflush(NULL); _exit(9); } } return NULL; }
/* Stalls, for the log: the first at once, then all since the last word in one line. Our processor time tells work of our own from waiting for
 * the chip or for others. end: the last chance to say it. */
static double used(void) { struct timespec t; return clock_gettime(CLOCK_PROCESS_CPUTIME_ID, &t) ? 0 : t.tv_sec + t.tv_nsec / 1e9; }
static void stalls(double t, double took, double cpu, const Menu *m, int car, int end) {
    static int n; static double worst, its, told = -1e9; static char on[40];
    if (took >= SLOW) { n++; if (took > worst) { worst = took; its = cpu; if (m->behind) snprintf(on, sizeof on, "a list, %d", m->behind); else strcpy(on, m->page ? "our page" : m->shown ? "the menu" : "nothing of ours"); if (!car) strcat(on, ", car loading"); } }
    if (!n || (!end && t - told < APART)) return;
    printf("stalled: %d x, up to %.0f ms, %.0f of it our processor time, on: %s, unit on for %.0f s\n", n, worst * 1000, its * 1000, on, t); fflush(stdout); n = 0; worst = 0; told = t; }
/* Where the time of a picture in the menu goes, for the log: a line each time the menu closes, 20 at the most. Every 16th picture waits for the chip
 * before it is handed over: only so its own time is known, and so seldom that it costs next to nothing. */
enum { T_DRAW, T_CPU, T_CHIP, T_SWAP, T_REST, T_ALL };
static struct { double s[T_ALL]; int n, chips; } spent;
static void spent_say(void) {
    static int lines; double *s = spent.s; int n = spent.n;
    if (n >= 32 && lines++ < 20) { printf("a picture of the menu, on average: drawing %.1f ms (%.1f of it our processor time), then the chip %.1f, handing over %.1f, resting %.1f; %d pictures\n", s[T_DRAW] / n * 1000, s[T_CPU] / n * 1000, spent.chips ? s[T_CHIP] / spent.chips * 1000 : 0, s[T_SWAP] / (n - spent.chips) * 1000, s[T_REST] / n * 1000, n); fflush(stdout); }
    memset(&spent, 0, sizeof spent); }
static int look(Menu *m) { char b[MENU_SIZE]; int n, f = open(TMP ".menu", O_RDONLY); if (f < 0) return 0; n = read(f, b, sizeof b); close(f); return n > 0 && menu_parse(b, n, m); }
/* The real car. Said once each, for the log: never how fast it goes. */
static void car_does(Drive *d, double s) {
    static int told; char b[65]; int n, f = open(TMP ".lights", O_RDONLY); if (f >= 0) { n = read(f, b, sizeof b - 1); close(f); if (n > 0) drive_parse(b, n, d); }
    drive_step(d, s > 1 ? 1 : (float)s); scene_lamps(d->lit, d->sweep);
    if (d->bits >= 0 && d->bits & L_PART && !(told & 4)) { told |= 4; printf("the car tells some of its lights, unit on for %.0f s\n", now()); fflush(stdout); }
    if (d->bits >= 0 && !(d->bits & L_PART) && !(told & 1)) { told |= 1; printf("the car tells its lights, unit on for %.0f s\n", now()); fflush(stdout); }
    if (drive_known(d) && !(told & 2)) { told |= 2; printf("the car tells whether it moves, unit on for %.0f s\n", now()); fflush(stdout); } }
/* The touch pad turns the car: at Car in the main menu, in drive select, and on our page while the whole car is there. Menu.turns() in our Java says the same. */
static int turned(Turn *n, const Menu *m, const Menu *was, int car, double s) {
    static int told; char b[65]; int k = menu_kind(m->front), i, f = open(TMP ".turn", O_RDONLY); float least, most; if (f >= 0) { i = read(f, b, sizeof b - 1); close(f); if (i > 0) turn_parse(b, i, n); }
    if ((!m->shown && !m->page) || m->page != was->page) turn_reset(n);
    scene_tilts(&least, &most); i = turn_step(n, car && (m->page ? m->front < PAGE_WHEELS : m->shown && (k == K_CAR || (k >= K_OFFROAD && k < K_PLAIN))), m->front != was->front, least, most, s > 1 ? 1 : (float)s); scene_orbit(n->yaw, n->tilt);
    if (i && !told) { told = 1; printf("the car is turned by hand, unit on for %.0f s\n", now()); fflush(stdout); }
    return i; }
static void same(Anim *a, const Menu *m) { int i, k[MAXITEMS], c = a->coming; float th = a->there; for (i = 0; i < m->n; i++) k[i] = menu_scene(m, i); anim_init(a, k, m->n, menu_entry(m)); a->there = th; a->coming = c; anim_height(a, m->level, m->arrows, m->front == m->active); if (a->held) a->ride = a->height; }
/* Nobody turns: fewer pictures, the cockpit's map needs the same chip. The knob ends it at once. */
static void rest(const Menu *m, double t, double touched) { while (t - touched > REST && now() - t < CALM && !stopping) { Menu q = *m; usleep(5000); look(&q); if (q.number != m->number) break; } }
static int list_changed(const Menu *a, const Menu *b) { return a->n != b->n || memcmp(a->id, b->id, sizeof a->id); }

static const Which *named(const char *car, int type, int line) { const Which *w = scene_named(car); return w ? w : scene_which(type, line); }
/* What is looked at on our page: 1 a colour, 2 a car, 3 wheels, by the name the settings have for it; 0 neither. */
static int looked_at(const Menu *m, char *name, int size) { int k = !m->page ? 0 : m->front >= PAGE_WHEELS && m->front < PAGE_END ? 3 : m->front >= PAGE_COLOURS && m->front < PAGE_WHEELS ? 1 : m->front >= PAGE_CARS && m->front < PAGE_COLOURS ? 2 : 0; if (k) menu_part(m->name[menu_entry(m)], 2, name, size); return k; }
/* Our page, over the car as it would be. */
static void page(int w, int h, const Menu *m, const Anim *car, const Anim *ring, int there, const char *wheels, float near, float faint) {
    static char text[MAXITEMS][2][16]; static const char *const ICON[] = { "a", "u", NULL, "v", "y", "w", "x", "z" }; char title[96], line[96]; Button b[MAXITEMS]; Page p; int i;
    memset(b, 0, sizeof b); memset(&p, 0, sizeof p);
    for (i = 0; i < m->n; i++) { int id = m->id[i];
        if (id >= PAGE_TOP && id < PAGE_TOP + (int)(sizeof ICON / sizeof *ICON)) { if (!(b[i].icon = ICON[id - PAGE_TOP])) b[i].wheels = wheels; }        /* its button shows those that are set */
        else if (id >= PAGE_WHEELS) b[i].wheels = menu_part(m->name[i], 2, text[i][0], sizeof text[i][0]);
        else if (id >= PAGE_COLOURS) b[i].paint = menu_part(m->name[i], 2, text[i][0], sizeof text[i][0]);
        else b[i].text = menu_part(m->name[i], 3, text[i][1], sizeof text[i][1]);
        if (id == m->active) p.active = i + 1; }
    i = anim_front(ring); if (i >= m->n) i = 0;
    p.near = near; p.faint = faint; p.head = m->front >= PAGE_WHEELS ? "Wheels" : "My car"; p.back = "Back"; p.title = menu_part(m->name[i], 0, title, sizeof title); p.line = there ? menu_part(m->name[i], 1, line, sizeof line) : "The car is on its way";
    if (there && m->front >= PAGE_WHEELS && (there = scene_wheels_there(b[i].wheels)) != 1) p.line = there ? "They could not be read" : "On their way";
    scene_page(w, h, car, ring, b, &p);
}

int live(int w, int h, int smooth, const char *kzb, int type, int line) {
    static Anim an, st, pg, pr; static Menu m, was; static Settings set, now_set; const Which *which = (settings_read(&set), named(set.car, type, line)), *want; Words tx = { NULL, NULL, NULL, NULL, which->engine, 0, 0, 0, NULL, 0, 0 }; char err[256] = "?", look_[96], paint[96], rims[96]; int wheels = 0; float zoom = 0, faint = 0; int got = 0, looks, i, rc = 0, beat = -1, car = 0, left = 0; long behinds = 0; pthread_t th;
    static Drive dr; static Turn tn; double drove = now(); static Anim wm; int warm = 0; double warmed = 0, took, slow = 0, since = 0, told = 0, touched = 0; long shots = 0;
    double last, t, seen, cpu, c, turned_ = 0, closed = -9, beaten = 0, checked = 0, worst = 0, opened = 0; long f, frames = 0; unsigned count = 0;
    signal(SIGTERM, onsig); signal(SIGINT, onsig); signal(SIGHUP, SIG_IGN); signal(SIGPIPE, SIG_IGN);
#ifdef __QNX__
    setprio(0, 10);                     /* the interface that starts us has 12: it comes first */
#endif
    drive_init(&dr); turn_init(&tn); unlink(TMP ".ready"); unlink(TMP ".alive"); now_set = set;
    f = window_free_kb(); printf("the car: %d %d, %s, %s, wheels %s\n", which->type, which->line, set.colour, set.shine ? "with lamps" : "without lamps", set.wheels); scene_paint(set.colour); strcpy(paint, set.colour); strcpy(rims, set.wheels); scene_wheels(rims); scene_shine(set.shine); printf("smooth edges %s\n", smooth && set.smooth ? "on" : "off"); printf("live: free memory %.1f MB, unit on for %.1f s\n", f / 1024., now()); fflush(stdout);
    if (f >= 0 && f < NEED_KB) { printf("ERROR: too little free memory, not starting\n"); return 4; }
    if (!scene_read(kzb, which)) { printf("ERROR: no thread to read the car\n"); return 1; }
    if (!window_open(w, h, WINDOW_ID, smooth && set.smooth, &got, err, sizeof err)) { printf("ERROR: %s\n", err); scene_free(); return 6; }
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
    last = seen = now(); cpu = used();
    while (!stopping) {
        __atomic_add_fetch(&turns, 1, __ATOMIC_RELAXED); t = now(); c = used(); stalls(t, t - seen, c - cpu, &m, car, 0); seen = t; cpu = c;
        if (t - beaten >= .1) { char b[16]; snprintf(b, sizeof b, "%010u%c\n", ++count, car ? 'c' : ' '); if (pwrite(beat, b, 12, 0) != 12) { printf("ERROR: cannot tell that we are here\n"); rc = 8; break; } beaten = t; }
        if (t - checked >= 1) { checked = t; f = window_free_kb(); if (f >= 0 && f < STOP_KB) { printf("ERROR: memory ran low (%ld KB), stopped\n", f); rc = 4; break; }
            settings_read(&now_set); }  /* looked at once a second: chosen in the green menu meanwhile. Smooth edges only at the start: see window.h */
        if (!car) {                     /* a menu opened this early sees the empty stage first */
            if ((car = scene_more(err, sizeof err)) < 0) { printf("ERROR: %s\n", err); rc = -car; break; }
            if (car) { an.coming = pg.coming = 1; if (!m.shown) an.there = 1; if (!m.page) pg.there = 1; printf("the car is there, unit on for %.1f s\n", t); fflush(stdout); } }
        was = m; look(&m); car_does(&dr, t - drove); if (turned(&tn, &m, &was, car, t - drove)) touched = t;
        drove = t;
        if (m.number != was.number || !car || (m.page ? pg.there : an.there) < 1) touched = t;
        if (m.number != was.number) { if (m.page) settings_read(&now_set); if (m.front != was.front || m.page != was.page) turned_ = t; }     /* the page says "kept" only once it is written */
        if (memcmp(&now_set, &set, sizeof set)) { if (now_set.shine != set.shine) { scene_shine(now_set.shine); scene_behind_new(); }
            set = now_set; printf("now %s, %s, %s, wheels %s\n", set.car, set.colour, set.shine ? "with lamps" : "without lamps", set.wheels); fflush(stdout); }
        looks = looked_at(&m, look_, sizeof look_);
        if (strcmp(paint, looks == 1 ? look_ : set.colour)) { strcpy(paint, looks == 1 ? look_ : set.colour); scene_paint(paint); scene_behind_new(); }
        /* Wheels: read beside the car. On our page they are all wanted as soon as one is at their entry. */
        if (strcmp(rims, looks == 3 ? look_ : set.wheels)) { strcpy(rims, looks == 3 ? look_ : set.wheels); scene_wheels(rims); }
        i = m.page && (looks == 3 || m.front == PAGE_TOP + 2);
        if (car && !scene_wheels_more(kzb, m.page ? 1 + i : 0) && i) touched = t;
        /* Another car takes its time: not while one turns past it, and not before the last one is there. The window stays, with an empty stage. */
        want = named(looks == 2 ? look_ : set.car, type, line);
        if (want != which && car && !scene_busy() && (looks != 2 || t - turned_ > .7)) {
            which = want; tx.engine = which->engine; car = 0; printf("another car: %s\n", which->name); fflush(stdout);
            if (!scene_next(kzb, which)) { printf("ERROR: no thread to read the car\n"); rc = 1; break; }
            an.there = pg.there = 0; an.coming = pg.coming = 0; st.n = 0; }
        if (was.shown && !m.shown) closed = t;
        if (was.behind && m.behind != was.behind && shots) { printf("behind %d: %.0f s, %ld pictures, slowest %.0f ms\n", was.behind, t - since, shots, slow * 1000); fflush(stdout); shots = 0; }
        if (was.shown) left = was.front;
        if (m.behind && car && (i = scene_behind_kind(m.behind)) >= 0) {        /* behind one of the unit's own screens */
            if (was.behind != m.behind || !st.n) {
                since = told = t; shots = 0; slow = 0;
                anim_init(&st, &i, 1, 0); last = t;
                /* It stands there already; only the station's comes near, unless one was looking at it in the menu. */
                if (m.behind != SCENE_STATION || (t - closed < 2 && menu_kind(left) == K_RADIO)) st.E[i] = st.Z[i] = 1;
                if (!behinds++ || m.behind == SCENE_STATION) { printf("behind a screen: %d, unit on for %.1f s\n", m.behind, t); fflush(stdout); } }
            anim_drive(&st, drive_known(&dr), drive_wheels(&dr)); anim_behind(&st, (float)(t - last)); last = t;
            took = now(); i = scene_behind(w, h, m.behind, &st);
            if (!window_swap()) { printf("ERROR: a picture was refused\n"); rc = 6; break; }
            while ((f = glGetError())) printf("ERROR: graphics 0x%lx\n", f);
            took = now() - took; shots++; if (took > slow) slow = took;
            if (t - told >= 300) { printf("behind %d for %.0f s, %ld pictures, slowest %.0f ms, unit on for %.0f s\n", m.behind, t - since, shots, slow * 1000, t); fflush(stdout); told = t; }
            if (i) { int k; for (k = 0; k < 3; k++) usleep(20000); }        /* the lights need no more than a dozen pictures a second */
            continue; }
        if (m.page) {
            if (!was.page) { static const int still[] = { K_PLAIN }; anim_init(&pg, still, 1, 0); pg.there = car; pg.coming = car; last = t; zoom = faint = 0; wheels = looks == 3; if (was.shown) { printf("shown for %.1f s, %ld pictures, longest %.0f ms\n", t - opened, frames, worst * 1000); } printf("our page\n"); fflush(stdout); }
            if (!was.page || list_changed(&m, &was)) { int k[MAXITEMS]; for (i = 0; i < m.n; i++) k[i] = K_PLAIN; anim_init(&pr, k, m.n, menu_entry(&m)); }
            else if (m.front != was.front) anim_to(&pr, menu_entry(&m));
            if (wheels != (looks == 3)) { wheels = !wheels; faint = 1; }     /* to the front wheel or back; meanwhile the other ring comes */
            zoom += (wheels ? 1 : -1) * (float)(t - last) / 1.1f; zoom = zoom < 0 ? 0 : zoom > 1 ? 1 : zoom; faint -= (float)(t - last) / .5f; if (faint < 0) faint = 0;
            anim_step(&pg, (float)(t - last)); anim_step(&pr, (float)(t - last)); last = t;
            page(w, h, &m, &pg, &pr, car, set.wheels, zoom, faint);
            if (!window_swap()) { printf("ERROR: a picture was refused\n"); rc = 6; break; }
            while ((f = glGetError())) printf("ERROR: graphics 0x%lx\n", f);
            rest(&m, t, touched);
            continue; }
        if (!m.shown) {
            if (was.shown) { printf("shown for %.1f s, %ld pictures, longest %.0f ms\n", t - opened, frames, worst * 1000); fflush(stdout); spent_say(); }
            if (car) an.there = 1;
            /* The first picture of a background took 0.6 to 0.7 s in the car (0.35): each is drawn once now, unseen, while nothing else is on. */
            if (car && t - warmed > .3 && (i = scene_behind_number(warm)) >= 0) {
                int k = scene_behind_kind(i); warm++; anim_init(&wm, &k, 1, 0); wm.E[k] = wm.Z[k] = 1; anim_step(&wm, .01f); took = now(); scene_behind(w, h, i, &wm); glFinish();
                while ((f = glGetError())) printf("ERROR: graphics 0x%lx\n", f);
                warmed = seen = now(); printf("prepared %d: %.0f ms, way %d\n", i, (warmed - took) * 1000, scene_behind_way()); fflush(stdout); }
            usleep(car ? 25000 : 2000); last = now(); continue; }
        if (!was.shown || list_changed(&m, &was)) { same(&an, &m); if (!was.shown) { if (!opened) { printf("first shown, unit on for %.1f s%s\n", t, car ? "" : ", empty stage"); fflush(stdout); } opened = last = t; frames = 0; worst = 0; } }
        else if (m.front != was.front) anim_to(&an, menu_entry(&m));
        for (tx.car = tx.active = tx.off = i = 0; i < m.n; i++) { an.kind[i] = menu_scene(&m, i); if (menu_kind(m.id[i]) == K_CAR) tx.car = i + 1; if (m.id[i] == m.active) tx.active = i + 1; if (!m.usable[i]) tx.off |= 1 << i; }     /* the drive mode may change while one looks */
        tx.key = m.key && car ? "My car" : NULL; tx.hint = m.hint && car; tx.arrows = m.arrows; anim_height(&an, m.level, m.arrows, m.front == m.active);
        if (frames > 1 && t - last > worst) worst = t - last;
        anim_drive(&an, drive_known(&dr), drive_wheels(&dr)); anim_step(&an, (float)(t - last)); last = t;
        i = anim_front(&an); tx.title = i < m.n ? m.name[i] : NULL; tx.line = i + 1 == tx.car ? menu_mode(&m) : NULL;
        { double a = now(), u = used(), b; int chip = spent.n % 16 == 15;
        scene_draw(w, h, &an, &tx); frames++; b = now(); spent.s[T_DRAW] += b - a; spent.s[T_CPU] += used() - u;
        if (chip) { glFinish(); a = now(); spent.s[T_CHIP] += a - b; spent.chips++; b = a; }
        if (!window_swap()) { printf("ERROR: a picture was refused\n"); rc = 6; break; }
        a = now(); if (!chip) spent.s[T_SWAP] += a - b;
        while ((f = glGetError())) printf("ERROR: graphics 0x%lx\n", f);
        b = now(); rest(&m, t, touched); spent.s[T_REST] += now() - b; spent.n++; }
    }
    stalls(now(), 0, 0, &m, car, 1);
    if (beat >= 0) close(beat);
    unlink(TMP ".alive"); unlink(TMP ".ready");
    printf(rc ? "FAILED\n" : "STOPPED\n"); fflush(stdout);
    scene_free(); window_close(); return rc;
}
