#include "anim.h"
#include <string.h>
static int wrap(int i, int n) { i %= n; return i < 0 ? i + n : i; }
int anim_entry(const Anim *a) { return wrap(a->target, a->n); }
int anim_front(const Anim *a) { return wrap((int)(a->pos + 1000 * a->n + .5f), a->n); }
void anim_init(Anim *a, const int *kind, int n, int first) {
    int i; memset(a, 0, sizeof *a); if (n > MAXITEMS) n = MAXITEMS; if (n < 1) n = 1;
    a->n = n; for (i = 0; i < n; i++) a->kind[i] = kind[i] >= 0 && kind[i] < NKIND ? kind[i] : K_PLAIN;
    a->target = wrap(first, n); a->pos = a->car = a->plain = a->target; a->there = 1;
}
void anim_turn(Anim *a, int clicks) {
    a->target += clicks;
    while (a->target >= 4 * a->n) { a->target -= a->n; a->pos -= a->n; a->car -= a->n; a->plain -= a->n; }    /* the numbers stay small */
    while (a->target < -4 * a->n) { a->target += a->n; a->pos += a->n; a->car += a->n; a->plain += a->n; }
}
void anim_to(Anim *a, int entry) { int d = wrap(entry - a->target, a->n); if (2 * d > a->n) d -= a->n; anim_turn(a, d); }
static void spring(float *x, float *v, float goal, float w, float h) { *v += (w * w * (goal - *x) - 2 * w * *v) * h; *x += *v * h; }
static float unit(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
void anim_step(Anim *a, float s) {
    const float H = 1 / 240.f; int i, now = a->kind[anim_entry(a)]; if (!(s > 0)) return; if (s > .25f) s = .25f;    /* a long pause is no reason to jump */
    while (s > 0) {
        float h = s < H ? s : H; int inside = a->Z[K_PHONE] > .35f;     /* the car does not turn while the camera is in it */
        s -= h; a->t += h;
        spring(&a->pos, &a->posv, a->target, 17, h);
        spring(&a->car, &a->carv, inside && now != K_PHONE ? a->car : a->target, inside ? 6 : 13, h);
        if (a->there < 1) {             /* no scene before the car is there */
            memset(a->E, 0, sizeof a->E); memset(a->Ev, 0, sizeof a->Ev); memset(a->Z, 0, sizeof a->Z); memset(a->Zv, 0, sizeof a->Zv);
            if (a->coming) a->there = unit(a->there + h / 1.1f);
            continue; }
        if (now == K_PLAIN) { if (a->Z[K_PLAIN] < .01f) { a->plain = a->target; a->plainv = 0; } else spring(&a->plain, &a->plainv, a->target, 6, h); }
        for (i = 0; i < NKIND; i++) { int on = i == now;
            spring(&a->E[i], &a->Ev[i], on, on ? 17 : 11, h); spring(&a->Z[i], &a->Zv[i], on, on ? (i == K_PHONE ? 3.6f : 4.6f) : (i == K_PHONE ? 11 : 8), h);
            a->E[i] = unit(a->E[i]); a->Z[i] = unit(a->Z[i]); }
        a->wheel += h * 13 * a->E[K_NAV]; if (a->wheel > 6.2831853f) a->wheel -= 6.2831853f;
    }
}
