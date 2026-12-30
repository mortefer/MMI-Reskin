/* The menu's scenes as large still pictures, each with its own colour and from its own side: what tools/skin_inner.py
 * makes the backgrounds of the inner screens from. Built and started by tests/stills.sh. */
#include "scene_open.c"         /* src/scene.c, only that the scenes' table may be changed */
#include "window.h"
#include <stdio.h>
#include <stdlib.h>
#define W 1600
#define H 960

static unsigned char dots[W * H * 4];

static int save(const char *folder, const char *name) {
    char path[300];
    FILE *f;
    int x, y;
    glFinish();
    glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, dots);
    snprintf(path, sizeof path, "%s/%s.ppm", folder, name);
    f = fopen(path, "wb");
    if (!f) return 0;
    fprintf(f, "P6 %d %d 255\n", W, H);
    for (y = H - 1; y >= 0; y--)
        for (x = 0; x < W; x++) fwrite(dots + (y * W + x) * 4, 1, 3, f);
    return fclose(f) == 0;
}

static void from(int k, const float *colour, const float *eye, const float *at, float fov) {
    int i;
    for (i = 0; i < 3; i++) { KIND[k].c[i] = colour[i]; KIND[k].eye[i] = eye[i]; KIND[k].at[i] = at[i]; }
    KIND[k].fov = fov;
}

#define V(...) (const float[]) { __VA_ARGS__ }

int main(int argc, char **argv) {
    static const int SCENES[] = { K_CAR, K_TEL, K_MEDIA, K_RADIO, K_SOUND, K_NAV, K_CONNECT, K_PHONE };
    static const char *const NAMES[] = { "car", "tel", "media", "radio", "sound", "nav", "connect", "phone", "smart" };
    static Car car;
    static Anim a;
    const Words words = { NULL, NULL, NULL, NULL, "V6 TDI" };
    char why[256], model[120], paint[160];
    int smooth, i, n;
    if (argc != 3 && argc != 5) { puts("stills <content.kzb> <folder> [car, such as AU573_A7_PA, and its picture, such as Atlas_A7_x1024]"); return 2; }
    snprintf(model, sizeof model, "/Scenes/%s_Geometry/", argc == 5 ? argv[3] : "AU572_Allroad_PA");
    snprintf(paint, sizeof paint, "/Resource Files/Images/Texture_Car/%s.%s", argc == 5 ? argv[4] : "Atlas_A6_PA_Allroad_1024", argc == 5 && strstr(argv[4], "S7") ? "jpg" : "png");
    if (!kzb_load(argv[1], model, paint, &car, why, sizeof why)
        || !window_open(W, H, 5, 1, &smooth, why, sizeof why) || !scene_init(&car, why, sizeof why)) { puts(why); return 1; }
    /* Sound and media in the orange of their screens, the phone in its green, from sides that leave room for buttons and text. */
    from(K_SOUND, V(1, .56f, .16f), V(-9.4f, 4.5f, -6.6f), V(-.1f, .55f, CZ), 31);
    from(K_TEL, V(.24f, .86f, .58f), V(-8.6f, 4.3f, 7.4f), V(-.1f, .75f, CZ), 31);
    from(K_MEDIA, V(1, .5f, .12f), V(2.6f, 4.6f, -13.2f), V(.165f, .55f, CZ), 25);
    /* Settings show the dashboard without colour. */
    from(K_PHONE, V(.62f, .66f, .72f), V(.36f, 1.66f, CZ), V(-1.08f, 1.36f, CZ), 37);
    scene_covers = COVERS(smooth);
    scene_parts &= ~PART_FRONT;
    anim_init(&a, SCENES, 8, 0);
    for (i = 0; i < 9; i++) {
        if (i == 8) from(K_PHONE, V(.24f, .86f, .58f), V(.36f, 1.66f, CZ), V(-1.08f, 1.36f, CZ), 37);  /* the smartphone's own: the same in green */
        else if (i) anim_to(&a, i);
        for (n = 0; n < 1300; n++) anim_step(&a, 1 / 240.f);
        scene_draw(W, H, &a, &words);
        if (!save(argv[2], NAMES[i])) { puts("could not write"); return 1; }
    }
    return 0;
}
