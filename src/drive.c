#include "drive.h"
#include <math.h>
#include <stdio.h>
#include <string.h>
#define FLASH .70f                  /* seconds from one flash to the next, .36 of it with light, .16 from the lamp's one end to the other */
void drive_init(Drive *d) { memset(d, 0, sizeof *d); d->bits = d->pace = d->lit = -1; d->sweep = 1; d->held[0] = d->held[1] = 9; }
/* LR1 number lights pace END number */
int drive_parse(const char *text, int len, Drive *d) {
    char b[65], tail = 0; int n, l, p, e; if (len < 0 || len > 64) return 0;
    memcpy(b, text, len); b[len] = 0;
    if (sscanf(b, "LR1 %9d %5d %3d END %9d%c", &n, &l, &p, &e, &tail) != 5 || tail != '\n' || n != e || l < -1 || (l > 1023 && l & ~(L_PART | L_LOW | L_BACK)) || p < -1 || p > PACES) return 0;
    if (l < 0 || d->bits < 0 || ((l ^ d->bits) & l & (L_LEFT | L_RIGHT))) d->on = 0;        /* a side came on: the flash begins now */
    d->number = n; d->bits = l; d->pace = p; return 1;
}
/* Whether the car tells every flash or only that the signal is on is not known: both come out right, for a flash begins when the
 * bit comes, and goes on by itself while it stays. */
void drive_step(Drive *d, float s) {
    int i, b = d->bits; float c; if (!(s >= 0)) s = 0;
    for (i = 0; i < 2; i++) d->held[i] = b >= 0 && b & (i ? L_RIGHT : L_LEFT) ? 0 : d->held[i] < 9 ? d->held[i] + s : 9;
    if (b < 0) { d->lit = -1; return; }
    c = fmodf(d->on, FLASH); d->sweep = c < .16f ? c / .16f : 1;
    if (b & (L_LEFT | L_RIGHT)) { d->on += s; if (d->on > 700) d->on -= 700; if (c >= .36f) b &= ~(L_LEFT | L_RIGHT); }
    if (b & L_LOW) b &= ~L_PART;                /* then all that is to be seen is known */
    if (b & L_LOW) b |= L_DAY | L_TAIL;         /* the strip stays on beside the low beam, and the lights behind come with it */
    if (b & L_FOGBACK) b |= L_TAIL;
    for (i = 0; i < 2; i++) if (d->held[i] < .6f) b |= i ? L_NORIGHT : L_NOLEFT;
    d->lit = b;
}
int drive_known(const Drive *d) { return d->pace >= 0; }
/* As in life up to walking pace; faster than that the spokes would seem to run backwards at 15 pictures a second. */
float drive_wheels(const Drive *d) {
    static const float W[PACES + 1] = { 0, 4, 6.5f, 8.5f, 10.5f, 12, 13 };
    return d->pace <= 0 ? 0 : d->bits >= 0 && d->bits & L_BACK ? -W[d->pace] : W[d->pace]; }
