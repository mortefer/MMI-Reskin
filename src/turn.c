#include "turn.h"
#include <math.h>
#include <stdio.h>
#include <string.h>
#define UNIT .0137f                 /* radians for one step of the pad: once across it, 255, is a good half turn */
#define WAIT 5                      /* seconds without a touch, then it goes back (the user, 2027-01-02) */
#define HELD 60                     /* the same with a finger resting on the pad: its release may have been lost */
#define FAR_ 2000                   /* steps at once: no finger does that, something started anew */
#define TURN_ 6.2831853f
void turn_init(Turn *t) { memset(t, 0, sizeof *t); t->home = 1; }
void turn_reset(Turn *t) { t->dx = t->dy = t->caught = t->told = 0; t->yaw = t->tilt = t->toyaw = t->totilt = t->idle = 0; t->home = 1; }
/* TR1 number x y down END number */
int turn_parse(const char *text, int len, Turn *t) {
    char b[65], tail = 0; int n, x, y, d, e, dx, dy; if (len < 0 || len > 64) return 0;
    memcpy(b, text, len); b[len] = 0;
    if (sscanf(b, "TR1 %9d %9d %9d %1d END %9d%c", &n, &x, &y, &d, &e, &tail) != 6 || tail != '\n' || n != e || n < 1 || d < 0 || d > 1) return 0;
    if (n == t->number) return 1;
    dx = x - t->x; dy = y - t->y;
    if (t->number && n > t->number && dx > -FAR_ && dx < FAR_ && dy > -FAR_ && dy < FAR_) { t->dx += dx; t->dy += dy; t->caught |= d && !t->down; }
    t->number = n; t->x = x; t->y = y; t->down = d; t->told = 1; return 1;
}
static void home(Turn *t) { if (t->home) return; t->home = 1; t->yaw -= TURN_ * floorf(t->yaw / TURN_ + .5f); t->toyaw = t->totilt = 0; }      /* the short way round */
int turn_step(Turn *t, int may, int knob, float least, float most, float s) {
    float k; if (!(s >= 0)) s = 0;
    if (!may || knob) home(t);
    else {
        if (t->dx || t->dy || t->caught) {
            if (t->home) { t->home = 0; t->toyaw = t->yaw; t->totilt = t->tilt; }       /* caught on its way back */
            t->toyaw += t->dx * UNIT; t->totilt += t->dy * UNIT; t->totilt = t->totilt < least ? least : t->totilt > most ? most : t->totilt; t->idle = 0; }
        else if ((t->idle = t->told ? 0 : t->idle + s) > (t->down ? HELD : WAIT)) home(t); }
    t->dx = t->dy = t->caught = t->told = 0;
    k = 1 - expf(-(t->home ? 3.2f : 16) * s); t->yaw += (t->toyaw - t->yaw) * k; t->tilt += (t->totilt - t->tilt) * k;
    if (fabsf(t->toyaw - t->yaw) > .002f || fabsf(t->totilt - t->tilt) > .002f) return 1;
    t->yaw = t->toyaw; t->tilt = t->totilt; return 0;
}
