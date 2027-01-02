/* The menu's movement without graphics: tests/move.sh */
#include <string.h>
#include "../src/anim.h"
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
static int bad; static void ok(const char *w, int c) { printf("%s %s\n", c ? "ok  " : "FAIL", w); bad += !c; }
static void run(Anim *a, float s, float dt) { while (s > 0) { anim_step(a, dt); s -= dt; } }
static int sane(const Anim *a) { int i; if (!isfinite(a->pos) || fabsf(a->pos) > 200 || !isfinite(a->car)) return 0; for (i = 0; i < NKIND; i++) if (!(a->E[i] >= 0 && a->E[i] <= 1 && a->Z[i] >= 0 && a->Z[i] <= 1)) return 0; return 1; }
int main(void) {
    static const int r[] = { K_CAR, K_TEL, K_CONNECT, K_PHONE, K_NAV, K_MEDIA, K_RADIO, K_SOUND }; static const int odd[] = { 77, -3, K_CAR }; Anim a, b; int i, n, good = 1, k; float d[4] = { 1 / 60.f, 1 / 30.f, 1 / 12.f, .5f };
    anim_init(&a, r, 8, 0); run(&a, 3, d[0]); ok("the first scene comes on", a.E[K_CAR] > .99f && a.Z[K_CAR] > .99f);
    anim_to(&a, 7); ok("the short way round", a.target == -1 && anim_entry(&a) == 7); run(&a, 3, d[0]); ok("it is there", anim_front(&a) == 7 && a.E[K_SOUND] > .99f && a.E[K_CAR] < .01f);
    for (k = 0; k < 4; k++) for (n = 1; n <= MAXITEMS; n++) { anim_init(&a, r, n > 8 ? 8 : n, 0); srand(n); for (i = 0; i < 4000; i++) { if (rand() % 3 == 0) anim_turn(&a, rand() % 5 - 2); anim_step(&a, d[k]); good &= sane(&a); } run(&a, 4, d[k]); good &= anim_front(&a) == anim_entry(&a); }
    ok("any knob, any speed: sane, and ends at the entry chosen", good);
    anim_init(&a, r, 8, 0); for (i = 0; i < 100000; i++) { anim_turn(&a, 1); anim_step(&a, d[0]); } ok("a hundred thousand clicks one way", sane(&a) && abs(a.target) <= 32);
    run(&a, 4, d[0]); ok("and it settles", fabsf(a.pos - a.target) < .001f);
    anim_init(&a, r, 8, 3); anim_init(&b, r, 8, 3); run(&a, 3, d[0]); run(&b, 3, d[1]); ok("the same at 60 and 30 pictures", fabsf(a.Z[K_PHONE] - b.Z[K_PHONE]) < .01f);
    anim_turn(&a, 1); i = 1; for (n = 0; n < 60; n++) { float c = a.car; anim_step(&a, d[0]); if (a.Z[K_PHONE] > .36f && fabsf(a.car - c) > .001f) i = 0; } ok("the car stays while the camera leaves it", i);
    anim_init(&a, odd, 3, 9); ok("unknown entries are plain ones", a.kind[0] == K_PLAIN && a.kind[1] == K_PLAIN && a.kind[2] == K_CAR && a.target == 0);
    i = a.target; anim_step(&a, -1); anim_step(&a, NAN); ok("no time, no movement", sane(&a) && a.t == 0);
    { Anim b; anim_init(&a, r, 8, 0); anim_to(&a, 3); b = a; for (i = 0; i < 180; i++) { anim_step(&a, 1 / 60.f); anim_behind(&b, 1 / 60.f); }
      ok("behind a list: the lights three times slower", fabsf(a.t - 3 * b.t) < .01f && a.t > 2.9f); ok("and the road", fabsf(a.road - fmodf(3 * b.road, 48)) < .05f); b.t = a.t; b.road = a.road; ok("and the camera as quick as ever", !memcmp(&a, &b, sizeof a)); }
    { static const int m[] = { K_OFFROAD, K_ALLROAD, K_ECO, K_COMFORT, K_AUTO, K_DYNAMIC, K_OWN }; float up, down, was;
      anim_init(&a, m, 7, 0); run(&a, 3, d[0]); up = a.ride; anim_to(&a, 5); run(&a, 3, d[0]); down = a.ride; ok("offroad stands high, dynamic low", up > .09f && down < -.05f);
      anim_to(&a, 3); anim_height(&a, 5, 3, 1); was = a.ride; good = 1; for (i = 0; i < 300; i++) { anim_step(&a, d[0]); good &= a.ride >= was - 1e-5f && a.ride < .17f; was = a.ride; } ok("the car is raised: the body goes up with it, never down on the way", good && fabsf(a.ride - .165f) < .01f);
      anim_height(&a, 1, 2, 1); run(&a, 6, d[0]); ok("and lowered: down to its lowest", fabsf(a.ride + .055f) < .01f);
      anim_height(&a, 4, 0, 0); run(&a, 3, d[0]); ok("another mode in front: the body shows that one's height", fabsf(a.ride) < .01f); anim_height(&a, 4, 0, 1); run(&a, 6, d[0]); ok("the one that is set: the car's own height", fabsf(a.ride - .11f) < .01f);
      good = 1; for (i = 0; i < 20000; i++) { if (i % 7 == 0) { anim_turn(&a, i % 5 - 2); anim_height(&a, i % 6, i % 4, i % 3 == 0); } anim_step(&a, d[i % 4]); good &= sane(&a) && a.ride > -.2f && a.ride < .3f && a.way >= 0 && a.way <= 1000; } ok("anything at any time: sane", good); }
    printf("failures %d\n", bad); return bad;
}
