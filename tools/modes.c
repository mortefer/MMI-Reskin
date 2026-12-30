/* Audi drive select to look at:  modes <content.kzb> <type> <line> <folder> [film]
 * Stills m0..m6 (each mode), m7 (going down), m8 (going up); film: raw RGB, 800x480, 25 pictures a second, 34 s. */
#include "scene.h"
#include "window.h"
#include <GLES2/gl2.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
static const int R[] = { K_OFFROAD, K_ALLROAD, K_ECO, K_COMFORT, K_AUTO, K_DYNAMIC, K_OWN };
static const char *N[] = { "Offroad", "Allroad", "Efficiency", "Comfort", "Auto", "Dynamic", "Individual" };
static unsigned char p[800 * 480 * 4], q[800 * 3];
static void put(FILE *f) {
    int x, y; glFinish(); glReadPixels(0, 0, 800, 480, GL_RGBA, GL_UNSIGNED_BYTE, p);
    for (y = 479; y >= 0; y--) { for (x = 0; x < 800; x++) memcpy(q + x * 3, p + (y * 800 + x) * 4, 3); fwrite(q, sizeof q, 1, f); } }
static void still(const char *dir, int i) {
    char n[512]; FILE *f; snprintf(n, sizeof n, "%s/m%d.ppm", dir, i); f = fopen(n, "wb"); if (!f) exit(1); fprintf(f, "P6 800 480 255\n"); put(f); fclose(f); }
/* second, mode in front, mode that is set, level, arrows */
static const float T[][5] = { {0,4,4,3,0}, {2.2f,5,4,3,0}, {4.4f,6,4,3,0}, {6.6f,0,4,3,0}, {9,1,4,3,0}, {11,2,4,3,0}, {13,3,4,3,0}, {15,4,4,3,0}, {16,5,4,3,0},
    {17,5,5,2,2}, {18.5f,5,5,1,2}, {20.5f,5,5,1,0}, {21.5f,4,5,1,0}, {22,4,4,2,3}, {23.5f,4,4,3,3}, {25,4,4,4,3}, {26.5f,4,4,5,3}, {28,4,4,5,0}, {30,4,4,4,2}, {31.5f,4,4,3,2}, {33,4,4,3,0}, {99,0,0,0,0} };
int main(int c, char **v) {
    static Car car; static Anim a; Words t; char e[256]; int g, i, k, s = 0; const Which *w;
    if (c < 5) { puts("modes <content.kzb> <type> <line> <folder> [film]"); return 2; }
    memset(&t, 0, sizeof t); w = scene_which(atoi(v[2]), atoi(v[3])); t.engine = w->engine;
    if (!kzb_load(v[1], w->scene, w->atlas, &car, e, sizeof e) || !window_open(800, 480, 5, 1, &g, e, sizeof e) || !scene_init(&car, e, sizeof e)) { puts(e); return 1; }
    scene_covers = COVERS(g);
    if (c > 5) {
        char n[512]; FILE *o; snprintf(n, sizeof n, "%s/film.rgb", v[4]); o = fopen(n, "wb"); if (!o) return 1;
        anim_init(&a, R, 7, 4);
        for (i = 0; i < 34 * 25; i++) {
            while (i / 25.f >= T[s + 1][0]) s++;
            anim_to(&a, (int)T[s][1]); t.active = (int)T[s][2] + 1; t.arrows = (int)T[s][4]; anim_height(&a, (int)T[s][3], t.arrows, T[s][1] == T[s][2]);
            anim_step(&a, .04f); t.title = N[anim_front(&a)]; scene_draw(800, 480, &a, &t); put(o); }
        fclose(o); return 0; }
    t.active = 5;
    for (i = 0; i < 7; i++) { anim_init(&a, R, 7, i); for (k = 0; k < 1000; k++) anim_step(&a, 1 / 240.f); t.title = N[i]; scene_draw(800, 480, &a, &t); still(v[4], i); }
    for (i = 0; i < 2; i++) { anim_init(&a, R, 7, 4); anim_height(&a, i ? 5 : 1, i ? 3 : 2, 1); for (k = 0; k < 2000; k++) anim_step(&a, 1 / 240.f);
        t.title = N[4]; t.arrows = i ? 3 : 2; a.t = 8; scene_draw(800, 480, &a, &t); still(v[4], 7 + i); }
    for (i = 0; (k = glGetError()) && i < 9; i++) printf("GL %x\n", k);
    return i != 0; }
