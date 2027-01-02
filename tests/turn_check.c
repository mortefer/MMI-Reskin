/* The car turned by the touch pad, without graphics: tests/move.sh */
#include "../src/turn.h"
#include <math.h>
#include <stdio.h>
#include <string.h>
#define PI 3.14159265f
static int bad, n, X, Y; static void ok(const char *w, int c) { printf("%s %s\n", c ? "ok  " : "FAIL", w); bad += !c; }
static int tell(Turn *t, int dx, int dy, int down) { char b[65]; X += dx; Y += dy; n++; snprintf(b, sizeof b, "TR1 %d %d %d %d END %d\n", n, X, Y, down, n); return turn_parse(b, (int)strlen(b), t); }
static int run(Turn *t, float s, int may) { int m = 0; for (; s > 0; s -= 1 / 12.f) m = turn_step(t, may, 0, -.2f, .7f, 1 / 12.f); return m; }
int main(void) {
    static const char *const B[] = { "", "TR1", "TR1 5 1 2 0 END 4\n", "TR1 5 1 2 0 END 5", "TR1 5 1 2 END 5\n", "TR1 5 1 2 3 END 5\n", "LR1 5 1 2 0 END 5\n", "TR1 x 1 2 0 END x\n" }; Turn t, k; int i, c = 1; float was;
    turn_init(&t); ok("nothing told: as the scene is made", !run(&t, 1, 1) && t.yaw == 0 && t.tilt == 0);
    X = 700; Y = -90; tell(&t, 0, 0, 0); run(&t, 1, 1); ok("the first word only says where the count stands", t.yaw == 0 && t.tilt == 0);
    k = t; for (i = 0; i < (int)(sizeof B / sizeof *B); i++) c &= !turn_parse(B[i], (int)strlen(B[i]), &t); ok("torn or wrong: the one before stays", c && !turn_parse("TR1", -1, &t) && !turn_parse("TR1", 65, &t) && !memcmp(&t, &k, sizeof t));
    tell(&t, 0, 0, 1); tell(&t, 60, 0, 1); i = turn_step(&t, 1, 0, -.2f, .7f, 1 / 12.f); ok("it follows the finger at once, softly", i && t.yaw > .4f && t.yaw < .9f); run(&t, 1, 1); ok("to where it is", fabsf(t.yaw - .822f) < .01f && t.tilt == 0);
    for (i = 0; i < 12; i++) { tell(&t, 60, 0, 1); run(&t, .2f, 1); } ok("all the way round, and on", t.yaw > 2 * PI);
    tell(&t, 0, 500, 1); run(&t, 1, 1); ok("up only so far", t.tilt == .7f); tell(&t, 0, -900, 1); run(&t, 1, 1); ok("and down", t.tilt == -.2f); tell(&t, 0, 20, 1); run(&t, 1, 1); ok("no dead way at the end", t.tilt > 0);
    was = t.yaw; run(&t, 20, 1); ok("a finger resting there: it stays", t.yaw == was); tell(&t, 0, 0, 0); run(&t, 4.5f, 1); ok("let go: it stays as it was left", t.yaw == was);
    for (c = i = 0; i < 12; i++) { turn_step(&t, 1, 0, -.2f, .7f, 1 / 12.f); c |= fabsf(t.yaw) > PI && t.home; } ok("after five seconds it goes back, the short way", t.home && !c); run(&t, 4, 1); ok("and is there", t.yaw == 0 && t.tilt == 0 && !run(&t, 1, 1));
    tell(&t, 90, 0, 1); run(&t, 1, 1); tell(&t, 0, 0, 0); run(&t, 5.5f, 1); was = t.yaw; tell(&t, 0, 0, 1); run(&t, 2, 1); ok("caught on its way back: it stops", was > 0 && was < 1.2f && fabsf(t.yaw - was) < .01f);
    turn_step(&t, 1, 1, -.2f, .7f, 1 / 12.f); ok("the knob turned: it goes back", t.home); run(&t, 4, 1); tell(&t, 90, 30, 1); run(&t, 1, 0); ok("where it cannot be turned nothing happens", t.yaw == 0); run(&t, 1, 1); ok("not afterwards either", t.yaw == 0);
    tell(&t, 90, 30, 1); run(&t, 1, 1); turn_reset(&t); ok("another picture: at once as it is made", t.yaw == 0 && t.tilt == 0 && !run(&t, 1, 1));
    X += 90000; tell(&t, 0, 0, 1); run(&t, 1, 1); ok("a count that jumps is not followed", t.yaw == 0); n = 0; X = Y = 0; tell(&t, 400, 0, 1); run(&t, 1, 1); ok("nor one that started anew", t.yaw == 0);
    tell(&t, 30, 0, 1); turn_step(&t, 1, 0, -.2f, .7f, 30); ok("a long stall: no harm", fabsf(t.yaw - .411f) < .01f);
    printf(bad ? "%d FAILED\n" : "failures %d\n", bad); return bad != 0; }
