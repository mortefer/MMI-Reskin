/* Draws every scene as 0.5 did and as now, the same moment, and says how far apart they are. */
#include "scene.h"
#include "window.h"
#include <GLES2/gl2.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
static void save(const char *n, const unsigned char *b) { char p[80]; FILE *f; int y; snprintf(p, sizeof p, "/out/%s.ppm", n); if (!(f = fopen(p, "wb"))) return; fprintf(f, "P6 800 480 255\n"); for (y = 479; y >= 0; y--) for (int x = 0; x < 800; x++) fwrite(b + (y * 800 + x) * 4, 3, 1, f); fclose(f); }
int main(int c, char **v) {
    static Car car; static Anim a; static unsigned char p[3][800 * 480 * 4]; static const int R[] = { K_CAR, K_TEL, K_CONNECT, K_PHONE, K_NAV, K_MEDIA, K_RADIO, K_SOUND, K_OFFROAD, K_ALLROAD, K_ECO, K_COMFORT, K_AUTO, K_DYNAMIC, K_OWN }; char e[256], n[40]; int g, i, k, j, bad = 0; Words w = { "Navigation", "second line", NULL, NULL, "V6 TDI", 1, 0, 0, NULL, 0 }; (void)c;
    if (!kzb_load(v[1], "/Scenes/AU572_Allroad_PA_Geometry/", "/Resource Files/Images/Texture_Car/Atlas_A6_PA_Allroad_1024.png", &car, e, sizeof e) || !window_open(800, 480, 5, 0, &g, e, sizeof e) || !scene_init(&car, e, sizeof e)) { puts(e); return 1; }
    for (i = 0; i < 30; i++) { double sum = 0; int far = 0;
        anim_init(&a, R, 15, i / 2); for (k = 0; k < (i & 1 ? 900 : 60); k++) anim_step(&a, 1 / 240.f);       /* early, and settled */
        for (k = 0; k < 3; k++) { scene_parts = PART_ALL | (k == 2 ? PART_WHOLE : k ? 0 : PART_OLD); scene_draw(800, 480, &a, &w); glFinish(); glReadPixels(0, 0, 800, 480, GL_RGBA, GL_UNSIGNED_BYTE, p[k]); snprintf(n, sizeof n, "s%d%c_%s", i / 2, i & 1 ? 'b' : 'a', k == 2 ? "whole" : k ? "new" : "old"); save(n, p[k]); }
        if (memcmp(p[1], p[2], sizeof p[1])) { printf("FAIL: something on the screen was left out\n"); bad++; }
        /* the car before what is behind it (0.40) or after it, once it stands there: the same to the dot */
        a.there = 1; for (k = 0; k < 2; k++) { scene_parts = PART_ALL | (k ? 0 : PART_LATE); scene_draw(800, 480, &a, &w); glFinish(); glReadPixels(0, 0, 800, 480, GL_RGBA, GL_UNSIGNED_BYTE, p[k * 2]); }
        if (memcmp(p[0], p[2], sizeof p[0])) { printf("FAIL: the car drawn first looks different\n"); bad++; }
        scene_parts = PART_ALL | PART_OLD; scene_draw(800, 480, &a, &w); glReadPixels(0, 0, 800, 480, GL_RGBA, GL_UNSIGNED_BYTE, p[0]);
        for (j = 0; j < 800 * 480 * 4; j++) if ((j & 3) != 3) { int d = abs(p[0][j] - p[1][j]); sum += d; far += d > 40; }
        printf("scene %d %s: mean %.2f of 255, %.2f %% far off\n", i / 2, i & 1 ? "settled" : "early", sum / (800 * 480 * 3), far * 100. / (800 * 480 * 3)); if (sum / (800 * 480 * 3) > 6) bad++; }
    /* Turning through all of them: what is left out because it is off the screen must never show. */
    anim_init(&a, R, 15, 0); for (i = k = 0; i < 210; i++) { if (i % 14 == 0) anim_to(&a, i / 14 % 15); anim_step(&a, i % 14 < 5 ? .04f : .12f);
        for (j = 1; j < 3; j++) { scene_parts = PART_ALL | (j == 2 ? PART_WHOLE : 0); scene_draw(800, 480, &a, &w); glFinish(); glReadPixels(0, 0, 800, 480, GL_RGBA, GL_UNSIGNED_BYTE, p[j]); }
        k += memcmp(p[1], p[2], sizeof p[1]) != 0; }
    printf("%s  turning: %d of 210 pictures differ when what is off the screen is left out\n", k ? "FAIL" : "ok  ", k);
    return bad + k; }
