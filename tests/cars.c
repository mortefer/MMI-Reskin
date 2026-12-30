/* The file is drawn 1.5 times as large as life.
 * Every car in the unit's 3D file, as the menu reads it: tests/cars.sh. Is each whole, by itself, on its wheels, with its
 * picture, and do the radio's waves start at its own aerial? */
#include "../src/scene.c"
static int bad;
static void ok(const char *car, const char *what, int is) { if (!is) { printf("FAIL  %s: %s\n", car, what); bad++; } }
static int part(const Car *k, const char *p) { int i, j, t = 0; for (i = 0; i < k->nm; i++) for (j = 0; j < k->m[i].nsub; j++) if (!strcmp(k->m[i].sub[j].part, p)) t += k->m[i].sub[j].count / 3; return t; }
/* The flight to the car's screen, from every scene before it: the nearest it comes to any point of the car but its glass, which it goes through. */
static int near_[2]; static char where[200];
static float flight(const Car *k) {
    static const int r[] = { K_CAR, K_PHONE, K_TEL, K_CONNECT, K_NAV, K_MEDIA, K_RADIO, K_SOUND }; int from, q, i, j; float least = 9;
    for (from = 0; from < 8; from++) { Anim a; if (from == 1) continue; anim_init(&a, r, 8, from); for (i = 0; i < 200; i++) anim_step(&a, 1 / 60.f); anim_to(&a, 1);
        for (q = 0; q < 200; q++) { V3 e, l, b; float th, f; if (q == 110) anim_to(&a, from); anim_step(&a, 1 / 60.f); th = angle(&a, a.car); camera(&a, th, &e, &l, &f);
            b = v3(e.x * cosf(th) - e.z * sinf(th) + .165f, e.y, e.x * sinf(th) + e.z * cosf(th) + CZ); if (a.Z[K_PHONE] < .02f) continue;
            for (i = 0; i < k->nm; i++) if (strcmp(k->m[i].sub[0].part, "Scheiben")) for (j = 0; j < k->m[i].nv; j++) { const float *p = k->m[i].v[j].p; float x = p[0] - b.x, y = p[1] - b.y, z = p[2] - b.z, d = x * x + y * y + z * z; if (d < least * least) { least = sqrtf(d); near_[0] = from; near_[1] = q; snprintf(where, sizeof where, "%s/%s, camera at %.2f %.2f %.2f, way %.2f", k->m[i].sub[0].part, k->m[i].sub[0].mat, b.x, b.y, b.z - CZ, a.Z[K_PHONE]); } } } }
    return least; }
int main(int c, char **v) { float d;
    static const int T[9][2] = { { 571, 0 }, { 571, 5 }, { 572, 0 }, { 572, 4 }, { 572, 5 }, { 572, 6 }, { 573, 0 }, { 573, 5 }, { 573, 6 } };
    static const char *P[] = { "Body", "Wheel", "Frontlight", "Rearlight", "Scheiben", "Interieur" }; int n, i, j, q; char e[128], who[24];
    (void)c;
    for (n = 0; n < 9; n++) { Car k; const Which *w = scene_which(T[n][0], T[n][1]); float lo[3] = { 9, 9, 9 }, hi[3] = { -9, -9, -9 }, wl = 9, near = 9; V3 a;
        sprintf(who, "%d %d", T[n][0], T[n][1]); ok(who, "is in the table", w->type == T[n][0] && w->line == T[n][1]);
        memset(&k, 0, sizeof k); if (!kzb_load(v[1], w->scene, w->atlas, &k, e, sizeof e)) { ok(who, e, 0); continue; }
        for (i = 0; i < 6; i++) ok(who, P[i], part(&k, P[i]) > 0);
        for (i = 0; i < k.nm; i++) { int wheel = !strcmp(k.m[i].sub[0].part, "Wheel"); for (j = 0; j < k.m[i].nv; j++) { const float *p = k.m[i].v[j].p; for (q = 0; q < 3; q++) { if (p[q] < lo[q]) lo[q] = p[q]; if (p[q] > hi[q]) hi[q] = p[q]; } if (wheel && p[1] < wl) wl = p[1]; } }
        ok(who, "stands on the floor", fabsf(wl - .012f) < .006f);
        ok(who, "nothing upside down below it", lo[1] > -.05f);
        ok(who, "as long as such a car is", hi[0] - lo[0] > 7.1f && hi[0] - lo[0] < 7.7f); ok(who, "as wide", hi[2] - lo[2] > 2.9f && hi[2] - lo[2] < 3.4f); ok(who, "as high", hi[1] > 2.f && hi[1] < 2.35f);
        ok(who, "in the middle", fabsf((lo[2] + hi[2]) / 2 + .347f) < .06f);
        ok(who, "is prepared", prepare(&k, e, sizeof e)); a = found;
        for (i = 0; i < k.nm; i++) for (j = 0; j < k.m[i].nv; j++) { const float *p = k.m[i].v[j].p; float d = sqrtf((p[0] - a.x) * (p[0] - a.x) + (p[1] - a.y) * (p[1] - a.y) + (p[2] - a.z) * (p[2] - a.z)); if (d < near) near = d; }
        ok(who, "the waves start at the roof's aerial", near < .2f && a.y > hi[1] - .2f);
        d = flight(&k); ok(who, "the camera touches nothing on its way to the screen", d > .08f); if (d <= .08f) printf("        scene %d, picture %d: %s\n", near_[0], near_[1], where);
        printf("      %s: %.2f x %.2f x %.2f m, aerial %.3f %.3f, nearest point of the car %.3f, the camera comes as near as %.2f\n", who, hi[0] - lo[0], hi[2] - lo[2], hi[1] - lo[1], a.x, a.y, near, d);
        kzb_free(&k); scene_free(); }
    ok("a line we do not know", "gets the plain car", scene_which(573, 9)->type == 573 && !scene_which(573, 9)->line);
    ok("a car we do not know", "gets the Allroad", scene_which(480, 0)->type == 572 && scene_which(0, 0)->line == 4);
    if (!bad) printf("ok    all nine cars\n");
    return bad != 0; }
