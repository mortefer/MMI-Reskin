/* Reads one car out of the unit's own 3D file (/eso/content.kzb).
 * Only the file's directory and the parts asked for are read, never the whole
 * 50 MB. Every length is checked: a file that is not as expected gives an error. */
#ifndef KZB_H
#define KZB_H
#include <stdint.h>
typedef struct { float p[3]; int8_t n[4]; float u[2]; } Vtx;       /* 24 bytes */
typedef struct { char part[48], mat[48]; int first, count; } Sub;  /* in its mesh's indices */
typedef struct { Vtx *v; int nv; uint16_t *ix; int ni; Sub sub[12]; int nsub; } Mesh;
typedef struct { Mesh m[16]; int nm; uint8_t *etc1; int tw, th, tbytes; } Car;
int  kzb_load(const char *file, const char *scene, const char *atlas, Car *c, char *err, int errlen);
int  kzb_load_only(const char *file, const char *scene, const char *atlas, const char *part, Car *c, char *err, int errlen);     /* of the car this part alone, "Wheel" */
void kzb_free(Car *c);
#endif
