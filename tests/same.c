/* Draws every scene as 0.5 did and as now, the same moment, and says how far apart they are. */
#include "scene.h"
#include "window.h"
#include <GLES2/gl2.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
static void save(const char *n, const unsigned char *b) { char p[80]; FILE *f; int y; snprintf(p, sizeof p, "/out/%s.ppm", n); if (!(f = fopen(p, "wb"))) return; fprintf(f, "P6 800 480 255\n"); for (y = 479; y >= 0; y--) for (int x = 0; x < 800; x++) fwrite(b + (y * 800 + x) * 4, 3, 1, f); fclose(f); }
int main(int c, char **v) {
    static Car car; static Anim a; static unsigned char p[2][800 * 480 * 4]; static const int R[] = { K_CAR, K_TEL, K_CONNECT, K_PHONE, K_NAV, K_MEDIA, K_RADIO, K_SOUND }; char e[256], n[40]; int g, i, k, j, bad = 0; Words w = { "Navigation", "second line", NULL, NULL, "V6 TDI" }; (void)c;
    if (!kzb_load(v[1], "/Scenes/AU572_Allroad_PA_Geometry/", "/Resource Files/Images/Texture_Car/Atlas_A6_PA_Allroad_1024.png", &car, e, sizeof e) || !window_open(800, 480, 5, 0, &g, e, sizeof e) || !scene_init(&car, e, sizeof e)) { puts(e); return 1; }
    for (i = 0; i < 16; i++) { double sum = 0; int far = 0;
        anim_init(&a, R, 8, i / 2); for (k = 0; k < (i & 1 ? 900 : 60); k++) anim_step(&a, 1 / 240.f);       /* early, and settled */
        for (k = 0; k < 2; k++) { scene_parts = PART_ALL | (k ? 0 : PART_OLD); scene_draw(800, 480, &a, &w); glFinish(); glReadPixels(0, 0, 800, 480, GL_RGBA, GL_UNSIGNED_BYTE, p[k]); snprintf(n, sizeof n, "s%d%c_%s", i / 2, i & 1 ? 'b' : 'a', k ? "new" : "old"); save(n, p[k]); }
        for (j = 0; j < 800 * 480 * 4; j++) if ((j & 3) != 3) { int d = abs(p[0][j] - p[1][j]); sum += d; far += d > 40; }
        printf("scene %d %s: mean %.2f of 255, %.2f %% far off\n", i / 2, i & 1 ? "settled" : "early", sum / (800 * 480 * 3), far * 100. / (800 * 480 * 3)); if (sum / (800 * 480 * 3) > 6) bad++; }
    return bad; }
