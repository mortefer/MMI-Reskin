#include "anim.h"
#include <math.h>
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
/* The drive modes: how high the body stands (more than in life, to be seen) and how fast the wheels turn. */
static const struct { float high, roll; } MODE[] = { { .10f, 3 }, { .055f, 8 }, { -.015f, 8 }, { 0, 6 }, { 0, 8 }, { -.06f, 24 }, { 0, 0 } };
void anim_height(Anim *a, int level, int arrows, int set) {
    a->held = arrows || (level && set);         /* while another mode is only looked at, the body shows that one's */
    a->height = level ? (level - 2) * .055f : arrows == 2 ? 0 : .13f; }
void anim_drive(Anim *a, int known, float want) { if (known && !a->driven) { a->pace = want; a->pacev = 0; } a->driven = known; a->want = want; }
/* The wheels have ten spokes or so: more than half the way from one to the next between two pictures, and they seem to run backwards (seen in the
 * car with 0.43, 11 to 14 pictures a second). So they turn slower than in life, and never more than this from one picture to the next. */
#define SPOKE .24f
void anim_step(Anim *a, float s) {
    float left = SPOKE; const float H = 1 / 240.f; int i, now = a->kind[anim_entry(a)]; if (!(s > 0)) return; if (s > .25f) s = .25f;    /* a long pause is no reason to jump */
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
        {   float turn = 13 * a->E[K_NAV], high = 0;
            for (i = K_OFFROAD; i < K_PLAIN; i++) { turn += MODE[i - K_OFFROAD].roll * a->E[i]; if (i == now) high = MODE[i - K_OFFROAD].high; }
            spring(&a->ride, &a->ridev, a->held ? a->height : high, a->held ? 1.8f : 5, h);      /* the real one takes its time */
            if (a->driven) { spring(&a->pace, &a->pacev, a->want, 3, h); turn = a->pace; if (a->want == 0 && fabsf(turn) < .01f) turn = 0; }
            a->way += h * turn * .5f; if (a->way > 1000) a->way -= 1000; else if (a->way < 0) a->way += 1000;
            a->road += h * (a->driven ? turn * .7f : 9.1f); if (a->road >= 48) a->road -= 48; else if (a->road < 0) a->road += 48;
            { float w = h * turn * (a->driven ? .24f : 1); if (fabsf(w) > left) w = w < 0 ? -left : left; left -= fabsf(w); a->wheel += w; }
            if (a->wheel > 6.2831853f) a->wheel -= 6.2831853f; else if (a->wheel < 0) a->wheel += 6.2831853f; }
    }
}
/* What moves behind a list must not draw the eye from it, nor from the road (the user, 2026-12-30, after a look in the car). */
void anim_behind(Anim *a, float s) { float t = a->t, r = a->road, d; anim_step(a, s); a->t = t + (a->t - t) / 3; d = a->road - r; if (d > 24) d -= 48; if (d < -24) d += 48; a->road = r + d / 3; if (a->road >= 48) a->road -= 48; else if (a->road < 0) a->road += 48; }
