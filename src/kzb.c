#include "kzb.h"
#include <ctype.h>
#include <fcntl.h>
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

#define DIR_BYTES (512 * 1024)
#define MAX_BLOB  (6 * 1024 * 1024)
#define MAX_KEEP  64
#define AL(x) (((x) + 3) & ~3)

typedef struct { uint32_t off, size, type; } Ent;
typedef struct { char path[200]; int idx; float m[16]; } Node;
typedef struct {
    int fd; uint8_t *d; int dn; Ent *e; int ne, cap;
    const char *scene, *atlas; Node k[MAX_KEEP]; int nk; int atlasIdx;
    char *err; int errlen; int bad;
} Kz;

static int fail(Kz *z, const char *m) { if (!z->bad) snprintf(z->err, z->errlen, "%s", m); z->bad = 1; return 0; }
static uint32_t be32(const uint8_t *p) { return (uint32_t)p[0] << 24 | p[1] << 16 | p[2] << 8 | p[3]; }
static uint32_t le32(const uint8_t *p) { return (uint32_t)p[3] << 24 | p[2] << 16 | p[1] << 8 | p[0]; }

static void add(Kz *z, const char *path, uint32_t o, uint32_t s, uint32_t t) {
    if (z->ne == z->cap) {
        int c = z->cap ? z->cap * 2 : 4096;
        Ent *n = c > 65536 ? NULL : realloc(z->e, c * sizeof *n);
        if (!n) { fail(z, "out of memory (directory)"); return; }
        z->e = n; z->cap = c;
    }
    z->e[z->ne].off = o; z->e[z->ne].size = s; z->e[z->ne].type = t; z->ne++;
    if (!strcmp(path, z->atlas)) z->atlasIdx = z->ne;
    if (!strncmp(path, z->scene, strlen(z->scene)) && z->nk < MAX_KEEP && strlen(path) < sizeof z->k[0].path) {
        strcpy(z->k[z->nk].path, path); z->k[z->nk++].idx = z->ne;
    }
}
static int folder(Kz *z, int p, const char *up, int depth) {
    char path[512]; uint32_t c, i; int nl;
    if (z->bad || depth > 24 || p + 8 > z->dn) return fail(z, "directory is not as expected"), p;
    nl = z->d[p + 4] << 8 | z->d[p + 5];
    if (p + 6 + nl + 8 > z->dn) return fail(z, "directory is not as expected"), p;
    snprintf(path, sizeof path, "%s/%.*s", up, nl, (const char *)z->d + p + 6);
    p = AL(p + 6 + nl); c = be32(z->d + p); p += 4;
    for (i = 0; i < c && !z->bad; i++) p = folder(z, p, path, depth + 1);
    if (z->bad || p + 4 > z->dn) return fail(z, "directory is not as expected"), p;
    c = be32(z->d + p); p += 4;
    for (i = 0; i < c && !z->bad; i++) {
        char f[768];
        if (p + 18 > z->dn) return fail(z, "directory is not as expected"), p;
        nl = z->d[p + 16] << 8 | z->d[p + 17];
        if (p + 18 + nl > z->dn) return fail(z, "directory is not as expected"), p;
        snprintf(f, sizeof f, "%s/%.*s", path, nl, (const char *)z->d + p + 18);
        add(z, f, be32(z->d + p), be32(z->d + p + 4), be32(z->d + p + 8));
        p = AL(p + 18 + nl);
    }
    return p;
}
/* A blob: u32 n0, n0 bytes, then the payload. Nodes end with a reference. */
static uint8_t *blob(Kz *z, int idx, int *len, int *n0) {
    uint8_t h[4], *b; uint32_t n, l; Ent *e;
    if (idx < 1 || idx > z->ne) { fail(z, "bad reference"); return NULL; }
    e = &z->e[idx - 1];
    if (pread(z->fd, h, 4, e->off) != 4) { fail(z, "file is cut short"); return NULL; }
    n = le32(h); l = e->size + 4 + n;
    if (n > 4096 || l > MAX_BLOB) { fail(z, "a part is not as expected"); return NULL; }
    b = malloc(l);
    if (!b) { fail(z, "out of memory (part)"); return NULL; }
    if (pread(z->fd, b, l, e->off) != (ssize_t)l) { free(b); fail(z, "file is cut short"); return NULL; }
    *len = (int)l; *n0 = (int)n; return b;
}
static void matrix(Kz *z, Node *k) {
    static const uint8_t key[12] = { 0x50, 0, 0, 0, 0x0b, 0, 0, 0, 2, 0, 0, 0 };
    int l, n0, i, j; uint8_t *b = blob(z, k->idx, &l, &n0);
    for (i = 0; i < 16; i++) k->m[i] = i % 5 == 0;
    if (!b) return;
    for (i = 0; i + 80 <= l; i++) if (!memcmp(b + i, key, 12)) {
        for (j = 0; j < 16; j++) { uint32_t u = le32(b + i + 16 + 4 * j); memcpy(&k->m[j], &u, 4); }
        break;
    }
    free(b);
}
static float half(const uint8_t *p) {
    int h = p[0] | p[1] << 8, e = h >> 10 & 31, m = h & 1023; float f;
    if (e == 0) f = ldexpf((float)m, -24); else f = ldexpf((float)(m + 1024), e - 25);
    return h & 0x8000 ? -f : f;
}
static void get(const uint8_t *p, int ty, int dim, float *o, int want) {
    int i;
    for (i = 0; i < want; i++) {
        if (i >= dim) { o[i] = 0; continue; }
        if (ty == 6) o[i] = half(p + 2 * i); else { uint32_t u = le32(p + 4 * i); memcpy(&o[i], &u, 4); }
    }
}
static int8_t q8(float f) { f *= 127.f; if (f > 127) f = 127; if (f < -127) f = -127; return (int8_t)f; }
/* Audi named the parts of its nine cars in nine ways: here each gets the Allroad's name. NULL: a part we leave out, which
 * is the car upside down for the floor and the second interior, the same one seen from the other side. */
static const char *role(const char *path, const char *name) {
    char p[200], n[64]; int i; for (i = 0; path[i] && i < 199; i++) p[i] = (char)tolower((unsigned char)path[i]);
    p[i] = 0; for (i = 0; name[i] && i < 63; i++) n[i] = (char)tolower((unsigned char)name[i]);
    n[i] = 0;
#define HAS(s, w) (strstr(s, w) != NULL)
    if (HAS(p, "mirr") || HAS(p, "reflection")) return NULL;
    if (HAS(n, "interi")) return HAS(p, "right") || HAS(p, "recht") ? NULL : "Interieur";
    if (HAS(n, "wheel")) return "Wheel";
    if (HAS(n, "frontlight") || HAS(n, "headlight")) return "Frontlight";
    if (HAS(n, "rearlight")) return "Rearlight";
    if (HAS(n, "scheib") || HAS(n, "window") || HAS(n, "glass")) return "Scheiben";
    return HAS(n, "body") || HAS(n, "exteri") || HAS(n, "extereur") ? "Body" : name;
#undef HAS
}
/* Every car stands where the Allroad does, by its wheels: the scenes and their cameras are made for that place. */
static void stand(Car *c) {
    static const float WANT[3] = { -2.164f, .012f, -.347f }; float lo[3] = { 1e9f, 1e9f, 1e9f }, hi[3] = { -1e9f, -1e9f, -1e9f }, f0 = 1e9f, f1 = -1e9f, d[3]; int i, j, k;
    for (i = 0; i < c->nm; i++) if (!strcmp(c->m[i].sub[0].part, "Wheel")) for (j = 0; j < c->m[i].nv; j++) for (k = 0; k < 3; k++) { float v = c->m[i].v[j].p[k]; if (v < lo[k]) lo[k] = v; if (v > hi[k]) hi[k] = v; }
    if (lo[0] > hi[0]) return;
    for (i = 0; i < c->nm; i++) if (!strcmp(c->m[i].sub[0].part, "Wheel")) for (j = 0; j < c->m[i].nv; j++) { float v = c->m[i].v[j].p[0]; if (v < (lo[0] + hi[0]) / 2) { if (v < f0) f0 = v; if (v > f1) f1 = v; } }
    d[0] = WANT[0] - (f0 + f1) / 2; d[1] = WANT[1] - lo[1]; d[2] = WANT[2] - (lo[2] + hi[2]) / 2;
    for (k = 0; k < 3; k++) if (fabsf(d[k]) < .004f) d[k] = 0;
    for (i = 0; i < c->nm; i++) for (j = 0; j < c->m[i].nv; j++) for (k = 0; k < 3; k++) c->m[i].v[j].p[k] += d[k];
}
static const char *leaf(const char *p) { const char *s = strrchr(p, '/'); return s ? s + 1 : p; }

static int parse(Kz *z, const uint8_t *d, int l, int n0, uint32_t abs, int mode, const float *M, const char *part, Mesh *o, int *mats) {
    int p = 4 + n0, na, i, k, off = 0, nv, ns, tot = 0; struct { int sem, ty, dim, off; } A[8]; float C[9];
#define NEED(n) do { if ((n) < 0 || p + (n) > l) return 0; } while (0)
#define PAD() (p = mode ? AL(p + (int)(abs & 3)) - (int)(abs & 3) : AL(p - 4 - n0) + 4 + n0)
    NEED(8); na = le32(d + p); p += 4;
    if (na == 0) { na = le32(d + p); p += 4; }
    if (na < 1 || na > 8) return 0;
    for (i = 0; i < na; i++) {
        NEED(2); k = d[p] | d[p + 1] << 8; if (k > 200) return 0;
        p += 2 + k; PAD(); NEED(12);
        A[i].sem = le32(d + p); A[i].ty = le32(d + p + 4); A[i].dim = le32(d + p + 8); p += 12;
        if ((A[i].ty != 6 && A[i].ty != 7) || A[i].dim < 1 || A[i].dim > 4 || A[i].sem < 0 || A[i].sem > 19) return 0;
        if (A[i].sem == 3) { for (k = 0; k < i; k++) if (A[k].sem == 3) A[i].sem = 19; }     /* a second set is for the shadows: some cars have it */
        A[i].off = off; off += (A[i].ty == 6 ? 2 : 4) * A[i].dim;
    }
    NEED(4); nv = le32(d + p); p += 4;
    if (nv < 3 || nv > 65536) return 0;
    NEED(nv * off);
    o->v = calloc(nv, sizeof(Vtx)); o->nv = nv;
    if (!o->v) { fail(z, "out of memory (points)"); return 0; }
    C[0] = M[5] * M[10] - M[6] * M[9]; C[1] = M[6] * M[8] - M[4] * M[10]; C[2] = M[4] * M[9] - M[5] * M[8];
    C[3] = M[2] * M[9] - M[1] * M[10]; C[4] = M[0] * M[10] - M[2] * M[8]; C[5] = M[1] * M[8] - M[0] * M[9];
    C[6] = M[1] * M[6] - M[2] * M[5]; C[7] = M[2] * M[4] - M[0] * M[6]; C[8] = M[0] * M[5] - M[1] * M[4];
    for (k = 0; k < nv; k++, p += off) for (i = 0; i < na; i++) {
        float f[3]; const uint8_t *s = d + p + A[i].off; Vtx *v = &o->v[k]; int j;
        if (A[i].sem == 0) { get(s, A[i].ty, A[i].dim, f, 3); for (j = 0; j < 3; j++) v->p[j] = f[0] * M[j] + f[1] * M[4 + j] + f[2] * M[8 + j] + M[12 + j]; }
        else if (A[i].sem == 1) {
            float n[3], q; get(s, A[i].ty, A[i].dim, f, 3);
            for (j = 0; j < 3; j++) n[j] = f[0] * C[j] + f[1] * C[3 + j] + f[2] * C[6 + j];
            q = sqrtf(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]); if (q < 1e-9f) q = 1e-9f;
            for (j = 0; j < 3; j++) v->n[j] = q8(n[j] / q);
        } else if (A[i].sem == 3) get(s, A[i].ty, A[i].dim, v->u, 2);
    }
    NEED(4); ns = le32(d + p); p += 4;
    if (ns < 1 || ns > 12) return 0;
    o->ix = malloc((l - p) + 2);
    if (!o->ix) { fail(z, "out of memory (triangles)"); return 0; }
    for (i = 0; i < ns; i++) {
        int c, s;
        NEED(12); mats[i] = le32(d + p); c = le32(d + p + 4); s = le32(d + p + 8); p += 12;
        if (s != 2 || c < 0 || c > 400000 || c % 3) return 0;
        NEED(2 * c);
        for (k = 0; k < c; k++) { int x = d[p + 2 * k] | d[p + 2 * k + 1] << 8; if (x >= nv) return 0; o->ix[tot + k] = (uint16_t)x; }
        o->sub[i].first = tot; o->sub[i].count = c; snprintf(o->sub[i].part, sizeof o->sub[i].part, "%s", part);
        tot += c; p += 2 * c; PAD();
    }
    o->nsub = ns; o->ni = tot; return 1;
#undef NEED
#undef PAD
}
static void drop(Mesh *m) { free(m->v); free(m->ix); memset(m, 0, sizeof *m); }

/* The names of the materials: one more walk, now that their numbers are known. */
typedef struct { int idx; char *out; } Want;
static int names(const uint8_t *d, int dn, int p, int *n, Want *w, int nw) {
    uint32_t c, i; int nl = d[p + 4] << 8 | d[p + 5], j;
    p = AL(p + 6 + nl); c = be32(d + p); p += 4;
    for (i = 0; i < c; i++) p = names(d, dn, p, n, w, nw);
    c = be32(d + p); p += 4;
    for (i = 0; i < c; i++) {
        nl = d[p + 16] << 8 | d[p + 17]; ++*n;
        for (j = 0; j < nw; j++) if (w[j].idx == *n) snprintf(w[j].out, 48, "%.*s", nl > 47 ? 47 : nl, (const char *)d + p + 18);
        p = AL(p + 18 + nl);
    }
    return p;
}

int kzb_load(const char *file, const char *scene, const char *atlas, Car *c, char *err, int errlen) { return kzb_load_only(file, scene, atlas, NULL, c, err, errlen); }
int kzb_load_only(const char *file, const char *scene, const char *atlas, const char *part, Car *c, char *err, int errlen) {
    Kz *z = calloc(1, sizeof *z); Want w[100]; int nw = 0, i, j, p, r, n; uint32_t top;
    memset(c, 0, sizeof *c);
    if (!z) { snprintf(err, errlen, "out of memory"); return 0; }
    z->scene = scene; z->atlas = atlas; z->err = err; z->errlen = errlen;
    z->fd = open(file, O_RDONLY);
    if (z->fd < 0) { snprintf(err, errlen, "cannot open %s", file); free(z); return 0; }
    z->d = malloc(DIR_BYTES);
    if (!z->d) { fail(z, "out of memory (directory)"); goto out; }
    z->dn = (int)pread(z->fd, z->d, DIR_BYTES, 0);
    if (z->dn < 1024) { fail(z, "file is cut short"); goto out; }
    top = be32(z->d + 0x3c); p = 0x40;
    if (top > 64) { fail(z, "not the expected 3D file"); goto out; }
    for (i = 0; i < (int)top && !z->bad; i++) p = folder(z, p, "", 0);
    if (z->bad) goto out;
    if (!z->nk) { fail(z, "this car is not in the unit's 3D file"); goto out; }
    for (i = 0; i < z->nk && !z->bad; i++) matrix(z, &z->k[i]);
    for (i = 0; i < z->nk && !z->bad; i++) {
        Node *k = &z->k[i]; const char *nm = leaf(k->path); float M[16]; uint8_t *b; int l, n0, ref, mats[12]; Mesh *m = &c->m[c->nm];
        if (z->e[k->idx - 1].type != 120 || !(nm = role(k->path, nm)) || (part && strcmp(nm, part))) continue;
        if (c->nm == 16) { fail(z, "more parts than expected"); break; }
        memcpy(M, k->m, sizeof M);
        {   /* the folders it is in are nodes too: the nearest one first */
            char cur[200]; char *s; snprintf(cur, sizeof cur, "%s", k->path);
            while ((s = strrchr(cur, '/')) && s != cur) {
                *s = 0;
                for (j = 0; j < z->nk; j++) if (!strcmp(z->k[j].path, cur)) {
                    float R[16]; int a, t; const float *B = z->k[j].m;
                    for (a = 0; a < 4; a++) for (t = 0; t < 4; t++) R[a * 4 + t] = M[a * 4] * B[t] + M[a * 4 + 1] * B[4 + t] + M[a * 4 + 2] * B[8 + t] + M[a * 4 + 3] * B[12 + t];
                    memcpy(M, R, sizeof M);
                }
            }
        }
        b = blob(z, k->idx, &l, &n0); if (!b) break;
        ref = (int)le32(b + l - 4); free(b);
        b = blob(z, ref, &l, &n0); if (!b) break;
        r = parse(z, b, l, n0, z->e[ref - 1].off, 0, M, nm, m, mats);
        if (!r) { drop(m); r = z->bad ? 0 : parse(z, b, l, n0, z->e[ref - 1].off, 1, M, nm, m, mats); }
        free(b);
        if (!r) { drop(m); fail(z, "a part's shape is not as expected"); break; }
        for (j = 0; j < m->nsub && nw < 100; j++, nw++) { w[nw].idx = mats[j]; w[nw].out = m->sub[j].mat; }
        c->nm++;
    }
    if (z->bad) goto out;
    if (!c->nm) { fail(z, "the car has no parts"); goto out; }
    stand(c);
    for (i = 0, n = 0, p = 0x40; i < (int)top; i++) p = names(z->d, z->dn, p, &n, w, nw);
    free(z->d); z->d = NULL;
    if (z->atlasIdx) {
        int l, n0; uint8_t *b = blob(z, z->atlasIdx, &l, &n0);
        if (b) {
            if (l - 4 - n0 - 12 >= 524288) {
                c->tw = c->th = 1024; c->tbytes = 524288; memmove(b, b + 4 + n0 + 12, 524288);
                c->etc1 = b;
            } else { free(b); fail(z, "the car's picture is not as expected"); }
        }
    } else fail(z, "the car's picture is missing");
out:
    r = !z->bad; close(z->fd); free(z->d); free(z->e); free(z);
    if (!r) kzb_free(c);
    return r;
}
void kzb_free(Car *c) {
    int i; for (i = 0; i < 16; i++) drop(&c->m[i]);
    free(c->etc1); memset(c, 0, sizeof *c);
}
