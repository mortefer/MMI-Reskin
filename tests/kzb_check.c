/* Prints what kzb.c reads, and with a second argument writes it out for comparing. */
#include "../src/kzb.h"
#include <stdio.h>
int main(int c, char **v) { Car k; char e[128]; int i, j, t = 0; FILE *f = c > 2 ? fopen(v[2], "wb") : 0;
    if (!kzb_load(v[1], "/Scenes/AU572_Allroad_PA_Geometry/", "/Resource Files/Images/Texture_Car/Atlas_A6_PA_Allroad_1024.png", &k, e, sizeof e)) { printf("error: %s\n", e); return 1; }
    for (i = 0; i < k.nm; i++) for (j = 0; j < k.m[i].nsub; j++) { Sub *s = &k.m[i].sub[j]; t += s->count / 3; printf("%s | %s | %d\n", s->part, s->mat, s->count / 3);
        if (f) { int q; for (q = 0; q < s->count; q++) fwrite(&k.m[i].v[k.m[i].ix[s->first + q]], 24, 1, f); } }
    printf("triangles %d\n", t); if (f) fclose(f); kzb_free(&k); return 0; }
