/* The real car's lights and wheels, without graphics: tests/move.sh */
#include "../src/anim.h"
#include "../src/drive.h"
#include <math.h>
#include <stdio.h>
#include <string.h>
static int bad; static void ok(const char *w, int c) { printf("%s %s\n", c ? "ok  " : "FAIL", w); bad += !c; }
static int tell(Drive *d, int lights, int pace) { static int n; char b[48] = ""; n++; snprintf(b, sizeof b, "LR1 %d %d %d END %d\n", n, lights, pace, n); return drive_parse(b, sizeof b, d); }
static int lit(Drive *d, float s) { while (s > 0) { drive_step(d, 1 / 60.f); s -= 1 / 60.f; } return d->lit; }
/* how many flashes of the left side in so many seconds; the signal told steadily, or each flash by itself */
static int flashes(int steady, float s, float each) { Drive d; int n = 0, was = 0, i; float t; drive_init(&d); tell(&d, L_DAY, 0); for (i = 0; i < (int)(s * 60); i++) { t = i / 60.f; if (i % 60 == 0 || !steady) { int b = L_DAY | (steady || fmodf(t, each) < each / 2 ? L_LEFT : 0); if (b != d.bits) tell(&d, b, 0); } drive_step(&d, 1 / 60.f); { int on = (d.lit & L_LEFT) != 0; n += on && !was; was = on; } } return n; }
int main(void) {
    Drive d, k; Anim a, b; int i, n; float was; static const int r[] = { K_COMFORT, K_NAV, K_TEL }, p[] = { K_PLAIN };
    drive_init(&d); ok("nothing told: nothing known", lit(&d, 1) == -1 && !drive_known(&d) && drive_wheels(&d) == 0);
    ok("told as our Java writes it", tell(&d, L_DAY, 3) && d.bits == L_DAY && d.pace == 3); k = d;
    {   static const char *const B[] = { "", "LR1", "LR1 5 1 2 END 4\n", "LR1 5 1 2 END 5", "LR1 5 1 2\n", "MR2 5 1 2 END 5\n", "LR1 5 9999 2 END 5\n", "LR1 5 -2 2 END 5\n", "LR1 5 1 7 END 5\n", "LR1 5 1 -2 END 5\n", "LR1 x 1 2 END x\n" };
        for (n = 1, i = 0; i < (int)(sizeof B / sizeof *B); i++) n &= !drive_parse(B[i], (int)strlen(B[i]), &d); ok("torn or wrong: the one before stays", n && !drive_parse("LR1", -1, &d) && !drive_parse("LR1", 65, &d) && !memcmp(&d, &k, sizeof d)); }
    ok("low beam: the strip and the lights behind with it", (tell(&d, L_LOW, 0), lit(&d, .1f)) == (L_LOW | L_DAY | L_TAIL)); ok("rear fog light: the lights behind", (tell(&d, L_FOGBACK, 0), lit(&d, .1f)) == (L_FOGBACK | L_TAIL));
    ok("everything off is not the same as not known", (tell(&d, 0, 0), lit(&d, .1f)) == 0); ok("not known any more", (tell(&d, -1, -1), lit(&d, .1f)) == -1 && !drive_known(&d));
    ok("only the reverse gear told: that light, the others not known, and backwards", tell(&d, L_PART | L_BACK, 1) && lit(&d, 1) == (L_PART | L_BACK) && drive_wheels(&d) < 0);
    ok("only the low beam: all that is to be seen is known", tell(&d, L_PART | L_LOW | L_BACK, 0) && lit(&d, 1) == (L_LOW | L_DAY | L_TAIL | L_BACK)); ok("nothing else can be told so", !tell(&d, L_PART | L_HIGH, 0) && !tell(&d, 1024, 0) && !tell(&d, 9999, 0));
    i = flashes(1, 7, 0); ok("the signal told steadily: it flashes by itself, ten times in 7 s", i == 10); i = flashes(0, 7, .7f); ok("every flash told: as many", i == 10); i = flashes(0, 7, 1); ok("also slower ones", i == 7); i = flashes(0, 7, .5f); ok("and quick ones", i == 14);
    drive_init(&d); tell(&d, L_DAY, 0); lit(&d, 1); tell(&d, L_DAY | L_LEFT, 0); drive_step(&d, .01f); drive_step(&d, .05f); ok("it runs along the strip", d.lit & L_LEFT && d.sweep > 0 && d.sweep < .5f); lit(&d, .2f); ok("to its end", d.sweep == 1);
    lit(&d, .2f); ok("between two flashes the strip on that side stays off", !(d.lit & L_LEFT) && d.lit & L_NOLEFT && !(d.lit & L_NORIGHT)); tell(&d, L_DAY, 0); lit(&d, .8f); ok("and comes back after the last", d.lit == L_DAY);
    tell(&d, L_DAY | L_LEFT | L_RIGHT, 0); lit(&d, .1f); ok("hazards: both sides at once", (d.lit & (L_LEFT | L_RIGHT)) == (L_LEFT | L_RIGHT));
    for (n = 1, was = 0, i = 1; i <= PACES; i++) { tell(&d, 0, i); n &= drive_wheels(&d) > was; was = drive_wheels(&d); } ok("faster car, faster wheels, and never so fast that the spokes seem to run backwards", n && was <= 13); tell(&d, L_BACK, 1); ok("in reverse they turn back", drive_wheels(&d) < 0);
    /* the wheels themselves */
#define RUN(x, s) do { for (i = 0; i < (int)((s) * 60); i++) anim_step(&x, 1 / 60.f); } while (0)
    anim_init(&a, r, 3, 0); anim_drive(&a, 1, 0); RUN(a, 2); ok("the car stands: wheels and road stand", a.wheel == 0 && a.way == 0 && a.road == 0);
    anim_drive(&a, 1, 8.5f); RUN(a, .1f); was = a.pace; RUN(a, 3); ok("it drives off: softly, then as fast as told", was > 0 && was < 2 && fabsf(a.pace - 8.5f) < .05f && a.road > 0);
    anim_drive(&a, 1, 0); RUN(a, .1f); was = a.pace; RUN(a, 5); { float w = a.wheel, o = a.road; RUN(a, 2); ok("it stops: softly, and then altogether", was > 4 && a.wheel == w && a.road == o); }
    anim_drive(&a, 1, -4); for (n = 1, i = 0; i < 6000; i++) { anim_step(&a, 1 / 60.f); n &= a.wheel >= 0 && a.wheel < 6.2832f && a.way >= 0 && a.way <= 1000 && a.road >= 0 && a.road <= 48; } ok("a long way back: sane", n && a.pace < -3.9f);
    anim_init(&a, r, 3, 0); anim_init(&b, r, 3, 0); anim_drive(&b, 0, 0); RUN(a, 2); RUN(b, 2); ok("nothing told: as it always was", a.wheel == b.wheel && a.road == b.road && a.wheel > 0 && a.road > 0);
    for (n = 1, i = 0; i < 400; i++) { float w, step = i % 7 ? .07f : .35f; anim_init(&a, r, 3, 0); anim_drive(&a, 1, i & 1 ? 13 : -13); anim_step(&a, step); w = a.wheel; anim_step(&a, step); w = fabsf(a.wheel - w); if (w > 3.1416f) w = 6.2832f - w; n &= w > .1f && w < .25f; } ok("few pictures a second: never so far on that the spokes seem to run backwards", n);
    anim_init(&a, p, 1, 0); RUN(a, 2); ok("and the standing car stands", a.wheel == 0); anim_drive(&a, 1, 4); anim_step(&a, 1 / 60.f); ok("opened while it drives: it does already", a.pace > 3.9f);
    printf("failures %d\n", bad); return bad;
}
