/* The real car's lights, as pictures (0.42):  lamps <content.kzb> <folder> <car> cam|menu ...
 *   cam  name  eye x y z  at x y z  angle  lights      the car from there
 *   menu name  entry of the ring  lights               the main menu; entry 100 + a drive mode's number: under "Car" */
#include "../src/scene.c"
#include "window.h"
static unsigned char p[800 * 480 * 4], q[2400];
static void save(const char *dir, const char *n) { char f[300]; int x, y; FILE *o; snprintf(f, sizeof f, "%s/%s.ppm", dir, n); if (!(o = fopen(f, "wb"))) return; fprintf(o, "P6 800 480 255\n"); glFinish(); glReadPixels(0, 0, 800, 480, GL_RGBA, GL_UNSIGNED_BYTE, p);
    for (y = 479; y >= 0; y--) { for (x = 0; x < 800; x++) memcpy(q + x * 3, p + (y * 800 + x) * 4, 3); fwrite(q, 2400, 1, o); } fclose(o); }
int main(int c, char **v) {
    static Car car_; static Anim a; Words t; char e[256]; int g, i, k; const Which *w; static const int R[] = { K_CAR, K_TEL, K_NAV, K_MEDIA, K_RADIO, K_SOUND, K_PHONE }; static const char *const N[] = { "Car", "Telephone", "Navigation", "Media", "Radio", "Tone", "Android Auto" };
    if (c < 5 || !(w = scene_named(v[3]))) return 2;
    memset(&t, 0, sizeof t); t.engine = w->engine;
    if (!kzb_load(v[1], w->scene, w->atlas, &car_, e, sizeof e) || !window_open(800, 480, 5, 1, &g, e, sizeof e) || !scene_init(&car_, e, sizeof e)) { puts(e); return 1; }
    scene_covers = COVERS(g); scene_shine(1); scene_paint(getenv("PAINT") ? getenv("PAINT") : "silver");
    printf("%s: lamps of %d %d %d %d triangles, %d of %d buffers, %d of %d blocks\n", v[3], lamp[0].count / 3, lamp[1].count / 3, lamp[2].count / 3, lamp[3].count / 3, nbuf, (int)(sizeof buf / sizeof *buf), nblock, (int)(sizeof block / sizeof *block));
    if (!strcmp(v[4], "menu")) for (i = 5; i + 2 < c; i += 3) { int m = atoi(v[i + 1]), kinds[7]; memcpy(kinds, R, sizeof R); if (m >= 100) { kinds[0] = m - 100; m = 0; }
        anim_init(&a, kinds, 7, m); scene_lamps(atoi(v[i + 2]), 1); for (k = 0; k < 900; k++) anim_step(&a, 1 / 240.f); t.title = N[m]; scene_draw(800, 480, &a, &t); save(v[2], v[i]); }
    else for (i = 5; i + 8 < c; i += 9) { static const int one[] = { K_PLAIN }; for (k = 0; k < 3; k++) { KIND[K_PLAIN].eye[k] = atof(v[i + 1 + k]); KIND[K_PLAIN].at[k] = atof(v[i + 4 + k]); } KIND[K_PLAIN].fov = atof(v[i + 7]);
        scene_lamps(atoi(v[i + 8]), 1); anim_init(&a, one, 1, 0); for (k = 0; k < 900; k++) anim_step(&a, 1 / 240.f); scene_parts = PART_ALL & ~PART_FRONT; scene_draw(800, 480, &a, &t); save(v[2], v[i]); }
    while ((k = glGetError())) printf("ERROR: graphics %x\n", k);
    return 0; }
