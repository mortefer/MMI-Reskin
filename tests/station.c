/* The radio's scene behind the station: the cheap picture (a copy with waves over it) has to look like the whole one.
 *   station <content.kzb> <folder for pictures>          Built and started by tests/station.sh. */
#include "../src/scene.c"
#include "window.h"
#define W 800
#define H 480
static unsigned char one[W * H * 4], two[W * H * 4];
static void save(const char *folder, const char *name, const unsigned char *d) {
    char path[300]; int x, y; FILE *f; snprintf(path, sizeof path, "%s/%s.ppm", folder, name); f = fopen(path, "wb"); if (!f) return;
    fprintf(f, "P6 %d %d 255\n", W, H); for (y = H - 1; y >= 0; y--) for (x = 0; x < W; x++) fwrite(d + (y * W + x) * 4, 1, 3, f); fclose(f);
}
int main(int argc, char **argv) {
    static Car car; static Anim a; static const int radio[] = { K_RADIO }; char why[256]; int smooth, i, k, bad = 0, moved = 0; long far = 0, most = 0, holes = 0;
    if (argc != 3) return 2;
    if (!kzb_load(argv[1], "/Scenes/AU572_Allroad_PA_Geometry/", "/Resource Files/Images/Texture_Car/Atlas_A6_PA_Allroad_1024.png", &car, why, sizeof why) || !window_open(W, H, 5, 0, &smooth, why, sizeof why) || !scene_init(&car, why, sizeof why)) { puts(why); return 1; }
    anim_init(&a, radio, 1, 0); scene_station_new(); anim_step(&a, .2f); i = scene_station(W, H, &a); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, one); save(argv[2], "coming", one);
    printf("%s  on the way the whole car is drawn\n", i ? "FAIL" : "ok  "); bad += i;
    for (i = 0; i < 40 && !scene_station(W, H, &a); i++) anim_step(&a, .1f);
    printf("%s  after %.1f s only the waves are\n", i < 40 ? "ok  " : "FAIL", i * .1f); bad += i == 40;
    for (k = 0; k < 4; k++) {
        anim_step(&a, .13f); memcpy(two, one, sizeof two); if (!scene_station(W, H, &a)) bad++;
        glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, one); if (k && memcmp(one, two, sizeof one)) moved++;
        for (i = 3; i < W * H * 4; i += 4) holes += one[i] != 255;
        still_ = -1; scene_station(W, H, &a); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, two); still_ = 1;
        for (i = 0; i < W * H * 4; i++) { int d = abs(one[i] - two[i]); if (d > most) most = d; if (d > 12) far++; }
    }
    save(argv[2], "cheap", one); save(argv[2], "whole", two);
    printf("%s  both look the same: %ld of %d (1 %% is allowed) differ by more than 12, the most is %ld\n", far < 61440 ? "ok  " : "FAIL", far, W * H * 16, most); bad += far >= 61440;
    printf("%s  the waves move\n", moved == 3 ? "ok  " : "FAIL"); bad += moved != 3;
    printf("%s  and nothing is see-through\n", holes ? "FAIL" : "ok  "); bad += holes != 0;
    i = glGetError(); printf("%s  no graphics error (0x%x)\n", i ? "FAIL" : "ok  ", i); bad += i != 0;
    scene_free(); kzb_free(&car); window_close(); return bad != 0;
}
