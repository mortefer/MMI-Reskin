/* What is behind the unit's own screens: the cheap picture (a copy with lights over it) has to look like the whole one.
 *   station <content.kzb> <folder for pictures>          Built and started by tests/station.sh. */
#include "../src/scene.c"
#include "window.h"
#define W 800
#define H 480
static unsigned char one[W * H * 4], two[W * H * 4]; static int bad;
static void save(const char *folder, const char *name, int n, const unsigned char *d) {
    char path[300]; int x, y; FILE *f; snprintf(path, sizeof path, "%s/%s-%d.ppm", folder, name, n); f = fopen(path, "wb"); if (!f) return;
    fprintf(f, "P6 %d %d 255\n", W, H); for (y = H - 1; y >= 0; y--) for (x = 0; x < W; x++) fwrite(d + (y * W + x) * 4, 1, 3, f); fclose(f);
}
static void ok(int good, const char *what, int n, long v) { printf("%s  %d: %s (%ld)\n", good ? "ok  " : "FAIL", n, what, v); bad += !good; }
int main(int argc, char **argv) {
    static Car car; static Anim a; char why[256]; int smooth, i, k, n; static float before[NKIND * 10];
    if (argc != 3) return 2;
    if (!kzb_load(argv[1], "/Scenes/AU572_Allroad_PA_Geometry/", "/Resource Files/Images/Texture_Car/Atlas_A6_PA_Allroad_1024.png", &car, why, sizeof why) || !window_open(W, H, 5, 0, &smooth, why, sizeof why) || !scene_init(&car, why, sizeof why)) { puts(why); return 1; }
    scene_shine(1); for (i = 0; i < NKIND; i++) { memcpy(before + i * 10, KIND[i].c, 12); memcpy(before + i * 10 + 3, KIND[i].eye, 12); memcpy(before + i * 10 + 6, KIND[i].at, 12); before[i * 10 + 9] = KIND[i].fov; }
    { static const int radio[] = { K_RADIO }; anim_init(&a, radio, 1, 0); anim_step(&a, .2f); ok(!scene_behind(W, H, SCENE_STATION, &a), "on the way the whole car is drawn", SCENE_STATION, 0);
        for (i = 0; i < 40 && !scene_behind(W, H, SCENE_STATION, &a); i++) anim_step(&a, .1f);
        ok(i < 40, "then only the waves are", SCENE_STATION, i); }
    for (n = 0; n < (int)(sizeof BEHIND / sizeof *BEHIND); n++) {
        int N = BEHIND[n].number, moved = 0; long far = 0, holes = 0; k = BEHIND[n].kind; anim_init(&a, &k, 1, 0); a.E[k] = a.Z[k] = 1;
        for (i = 0; i < 4; i++) { int j; long now = 0;
            anim_step(&a, .13f); memcpy(two, one, sizeof two); if (!scene_behind(W, H, N, &a)) ok(0, "only the lights are drawn", N, i);
            glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, one); if (i && memcmp(one, two, sizeof one)) moved++;
            for (j = 3; j < W * H * 4; j += 4) holes += one[j] != 255;
            still_ = -1; scene_behind(W, H, N, &a); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, two); still_ = 1;
            for (j = 0; j < W * H * 4; j++) now += abs(one[j] - two[j]) > 16;
            if (now > far) far = now; }
        save(argv[2], "cheap", N, one); save(argv[2], "whole", N, two);
        ok(far < W * H * 4 / 50, "both look the same: of a million and a half values so many differ by more than 16", N, far); ok(moved == 3, "it moves", N, moved); ok(!holes, "nothing is see-through", N, holes); }
    /* The dark over it: as the formula says, against the same picture without it; and there from the very first picture on. */
    for (n = 0; n < (int)(sizeof BEHIND / sizeof *BEHIND); n++) { int N = BEHIND[n].number, x, y, wrong = 0; static const float BG[3] = { 5, 6, 9 }; k = BEHIND[n].kind; anim_init(&a, &k, 1, 0); a.E[k] = a.Z[k] = 1; anim_step(&a, .13f);
        unshaded = 1; scene_behind(W, H, N, &a); scene_behind(W, H, N, &a); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, two); unshaded = 0; scene_behind(W, H, N, &a); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, one); save(argv[2], "bare", N, two); save(argv[2], "dark", N, one);
        for (y = 1; y < 430; y += 3) for (x = 1; x < W; x += 3) { int j, at = ((H - 1 - y) * W + x) * 4; float d = dark_at(n, x + .5f, y + .5f); for (j = 0; j < 3; j++) wrong += fabsf(one[at + j] - (two[at + j] * (1 - d) + BG[j] * d)) > 3.5f; }
        ok(wrong < 300, "the dark over it is as drawn", N, wrong); }
    for (i = k = 0; i < NKIND; i++) k += memcmp(before + i * 10, KIND[i].c, 12) || memcmp(before + i * 10 + 3, KIND[i].eye, 12) || memcmp(before + i * 10 + 6, KIND[i].at, 12) || before[i * 10 + 9] != KIND[i].fov;
    ok(!k, "the menu's own scenes are as before", 0, k); i = glGetError(); ok(!i, "no graphics error", 0, i);
    scene_free(); kzb_free(&car); window_close(); return bad != 0;
}
