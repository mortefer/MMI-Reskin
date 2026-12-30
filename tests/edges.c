/* Smooth edges on and off while it runs must give what a fresh start gives: edges <content.kzb> <0|1: how it starts> */
#include "scene.h"
#include "live.h"
#include "window.h"
#include <GLES2/gl2.h>
#include <stdio.h>
#include <string.h>
#define SIZE (800 * 480 * 4)
static unsigned char p[3][3][SIZE], q[SIZE];
static void shot(unsigned char *to) { glFinish(); glReadPixels(0, 0, 800, 480, GL_RGBA, GL_UNSIGNED_BYTE, to); }
/* the menu, our page and the car behind a list */
static void all(unsigned char to[3][SIZE]) {
    static const int R[] = { K_CAR, K_TEL, K_NAV, K_MEDIA, K_RADIO }, L[] = { K_PLAIN, K_PLAIN, K_PLAIN, K_PLAIN, K_PLAIN, K_PLAIN }; static const Button b[6] = { { "a", NULL, NULL }, { "u", NULL, NULL }, { "v", NULL, NULL }, { "y", NULL, NULL }, { "w", NULL, NULL }, { "x", NULL, NULL } };
    static Anim a, c, r, s; Words w = { "Navigation", NULL, NULL, NULL, "V6 TDI", 0, 0, 0, NULL }; Page g = { "My car", "Smooth edges", "On", "Back", 0 }; int k = scene_behind_kind(10007);
    anim_init(&a, R, 5, 2); for (int i = 0; i < 900; i++) anim_step(&a, 1 / 240.f); scene_draw(800, 480, &a, &w); shot(to[0]);
    anim_init(&c, L, 1, 0); anim_init(&r, L, 6, 3); scene_page(800, 480, &c, &r, b, &g); shot(to[1]);
    anim_init(&s, &k, 1, 0); s.E[k] = s.Z[k] = 1; scene_behind(800, 480, 10007, &s); shot(to[2]); }
static void save(const char *n, const unsigned char *b) { char f[64]; FILE *o; snprintf(f, sizeof f, "/out/%s.ppm", n); if (!(o = fopen(f, "wb"))) return; fprintf(o, "P6 800 480 255\n"); for (int y = 479; y >= 0; y--) for (int x = 0; x < 800; x++) fwrite(b + (y * 800 + x) * 4, 3, 1, o); fclose(o); }
int main(int c, char **v) {
    static Car car; char e[256], n[40]; int g, i, bad = 0, on = c > 2 && v[2][0] == '1'; FILE *f;
    if (!kzb_load(v[1], "/Scenes/AU572_Allroad_PA_Geometry/", "/Resource Files/Images/Texture_Car/Atlas_A6_PA_Allroad_1024.png", &car, e, sizeof e) || !window_open(800, 480, 5, on, &g, e, sizeof e) || !scene_init(&car, e, sizeof e)) { puts(e); return 1; }
    all(p[0]);
    if (on) { f = fopen("/tmp/fresh", "wb"); fwrite(p[0], 1, sizeof p[0], f); fclose(f); return 0; }
    for (i = 1; i < 3; i++) { if (window_smooth(i & 1, &g) != 1) { puts("FAIL  not changed"); return 1; } scene_context(); all(p[i]); }
    f = fopen("/tmp/fresh", "rb");
    for (i = 0; i < 3; i++) { static const char *N[] = { "the menu", "our page", "behind a list" }; int same = fread(q, 1, SIZE, f) == SIZE && !memcmp(q, p[1][i], SIZE), back = !memcmp(p[0][i], p[2][i], SIZE), differs = memcmp(p[0][i], p[1][i], SIZE) != 0;
        printf("%s  %s: smooth as after a start %d, plain again as before %d, and there is a difference %d\n", same && back && differs ? "ok  " : "FAIL", N[i], same, back, differs); bad += !(same && back && differs); snprintf(n, sizeof n, "edges%d_plain", i); save(n, p[0][i]); snprintf(n, sizeof n, "edges%d_smooth", i); save(n, p[1][i]); }
    if (glGetError()) { puts("FAIL  graphics error"); bad++; }
    return bad; }
