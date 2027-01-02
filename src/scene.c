#include "scene.h"
#include "drive.h"
#include "font.h"
#include "qr.h"
#include <GLES2/gl2.h>
#include <GLES2/gl2ext.h>
#include <math.h>
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>
#ifndef GL_ETC1_RGB8_OES
#define GL_ETC1_RGB8_OES 0x8D64
#endif
#define CZ (-.335f)
#define AERIAL v3(2.3f, 2.25f, -.34f)       /* the Allroad's */
#define PI 3.14159265f
long scene_gpu_bytes;
int scene_parts = PART_ALL, scene_covers, scene_corners;

/* ---------- small maths, column-major as OpenGL wants it ---------- */
typedef struct { float m[16]; } M4;
typedef struct { float x, y, z; } V3;
static V3 aerial = { 2.3f, 2.25f, -.34f }, found = { 2.3f, 2.25f, -.34f };
static V3 v3(float x, float y, float z) { V3 r = { x, y, z }; return r; }
static M4 mul(M4 a, M4 b) { M4 r; int i, j; for (i = 0; i < 4; i++) for (j = 0; j < 4; j++) r.m[i * 4 + j] = a.m[j] * b.m[i * 4] + a.m[4 + j] * b.m[i * 4 + 1] + a.m[8 + j] * b.m[i * 4 + 2] + a.m[12 + j] * b.m[i * 4 + 3]; return r; }
static M4 ident(void) { M4 r; int i; for (i = 0; i < 16; i++) r.m[i] = i % 5 == 0; return r; }
static M4 move(float x, float y, float z) { M4 r = ident(); r.m[12] = x; r.m[13] = y; r.m[14] = z; return r; }
static M4 rotY(float a) { M4 r = ident(); r.m[0] = r.m[10] = cosf(a); r.m[2] = -sinf(a); r.m[8] = sinf(a); return r; }
static M4 rotZ(float a) { M4 r = ident(); r.m[0] = r.m[5] = cosf(a); r.m[1] = sinf(a); r.m[4] = -sinf(a); return r; }
static M4 rotX(float a) { M4 r = ident(); r.m[5] = r.m[10] = cosf(a); r.m[6] = sinf(a); r.m[9] = -sinf(a); return r; }
static M4 scale(float x, float y, float z) { M4 r = ident(); r.m[0] = x; r.m[5] = y; r.m[10] = z; return r; }
static V3 at(const M4 *m, V3 p) { return v3(m->m[0] * p.x + m->m[4] * p.y + m->m[8] * p.z + m->m[12], m->m[1] * p.x + m->m[5] * p.y + m->m[9] * p.z + m->m[13], m->m[2] * p.x + m->m[6] * p.y + m->m[10] * p.z + m->m[14]); }
static M4 persp(float fov, float asp, float n, float f) { M4 r; float t = 1.f / tanf(fov * PI / 360.f); memset(&r, 0, sizeof r); r.m[0] = t / asp; r.m[5] = t; r.m[10] = (f + n) / (n - f); r.m[11] = -1; r.m[14] = 2 * f * n / (n - f); return r; }
static float len(V3 a) { return sqrtf(a.x * a.x + a.y * a.y + a.z * a.z); }
static V3 norm(V3 a) { float l = len(a); if (l < 1e-6f) l = 1e-6f; return v3(a.x / l, a.y / l, a.z / l); }
static V3 cross(V3 a, V3 b) { return v3(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x); }
static float dot(V3 a, V3 b) { return a.x * b.x + a.y * b.y + a.z * b.z; }
static V3 sub(V3 a, V3 b) { return v3(a.x - b.x, a.y - b.y, a.z - b.z); }
static M4 look(V3 e, V3 c, V3 *rx, V3 *uy) {
    V3 f = norm(sub(c, e)), s = norm(cross(f, v3(0, 1, 0))), u = cross(s, f); M4 r = ident();
    r.m[0] = s.x; r.m[4] = s.y; r.m[8] = s.z; r.m[1] = u.x; r.m[5] = u.y; r.m[9] = u.z; r.m[2] = -f.x; r.m[6] = -f.y; r.m[10] = -f.z;
    r.m[12] = -dot(s, e); r.m[13] = -dot(u, e); r.m[14] = dot(f, e); *rx = s; *uy = u; return r;
}
static float cl(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
static float ease(float v, float a, float b) { v = cl((v - a) / (b - a)); return v * v * (3 - 2 * v); }

/* ---------- growing lists of triangles, only while loading ---------- */
typedef struct { Vtx *v; int n, cap; } List;
static int oom;
static void push(List *l, V3 p, V3 n, float u, float w) {
    Vtx *q;
    if (l->n == l->cap) { int c = l->cap ? l->cap * 2 : 1024; Vtx *r = realloc(l->v, c * sizeof *r); if (!r) { oom = 1; return; } l->v = r; l->cap = c; }
    q = &l->v[l->n++]; q->p[0] = p.x; q->p[1] = p.y; q->p[2] = p.z; q->n[0] = (int8_t)(n.x * 127); q->n[1] = (int8_t)(n.y * 127); q->n[2] = (int8_t)(n.z * 127); q->n[3] = 0; q->u[0] = u; q->u[1] = w;
}
static void pushv(List *l, const Vtx *a) { push(l, v3(a->p[0], a->p[1], a->p[2]), v3(a->n[0] / 127.f, a->n[1] / 127.f, a->n[2] / 127.f), a->u[0], a->u[1]); }
static void quad(List *l, V3 a, V3 b, V3 c, V3 d, V3 na, V3 nb, V3 nc, V3 nd) { push(l, a, na, 0, 0); push(l, b, nb, 0, 0); push(l, c, nc, 0, 0); push(l, a, na, 0, 0); push(l, c, nc, 0, 0); push(l, d, nd, 0, 0); }

/* ---------- the bonnet: cut out of the body along its real edges ---------- */
static float seam(float X) {
    static const float s[8][2] = { { -3.405f, 1.09f }, { -3.045f, 1.151f }, { -2.79f, 1.25f }, { -2.55f, 1.304f }, { -2.25f, 1.349f }, { -1.95f, 1.373f }, { -1.53f, 1.409f }, { -1.335f, 1.469f } };
    int i = 0; while (i < 6 && X > s[i + 1][0]) i++;
    return s[i][1] + (s[i + 1][1] - s[i][1]) * (X - s[i][0]) / (s[i + 1][0] - s[i][0]);
}
static float inBon(const Vtx *v) { float a = v->p[1] - seam(v->p[0]), b = -1.37f - v->p[0], c = v->p[0] + 3.46f; if (b < a) a = b; return c < a ? c : a; }
static Vtx edge(const Vtx *a, const Vtx *b) {   /* where the line from a (inside) to b (outside) crosses */
    float lo = 0, hi = 1, t = 0; int i, j; Vtx r = *a;
    for (i = 0; i < 14; i++) { t = (lo + hi) / 2; for (j = 0; j < 3; j++) r.p[j] = a->p[j] + (b->p[j] - a->p[j]) * t; if (inBon(&r) > 0) lo = t; else hi = t; }
    for (j = 0; j < 3; j++) r.n[j] = (int8_t)(a->n[j] + (b->n[j] - a->n[j]) * t);
    for (j = 0; j < 2; j++) r.u[j] = a->u[j] + (b->u[j] - a->u[j]) * t;
    return r;
}
static void cut(const Vtx *t[3], List *body, List *bon) {
    int in[3], k = 0, i; for (i = 0; i < 3; i++) k += in[i] = inBon(t[i]) > 0;
    if (k == 0 || k == 3) { List *l = k ? bon : body; for (i = 0; i < 3; i++) pushv(l, t[i]); return; }
    i = 0; while (i < 2 && in[i] != (k == 1)) i++;
    { const Vtx *a = t[i], *b = t[(i + 1) % 3], *c = t[(i + 2) % 3]; List *one = k == 1 ? bon : body, *two = k == 1 ? body : bon; Vtx x, y;
      if (k == 1) { x = edge(a, b); y = edge(a, c); } else { x = edge(b, a); y = edge(c, a); }
      pushv(one, a); pushv(one, &x); pushv(one, &y);
      pushv(two, &x); pushv(two, b); pushv(two, c); pushv(two, &x); pushv(two, c); pushv(two, &y); }
}

/* ---------- the engine: ours, the car's model has none ---------- */
enum { BLK, DRK, MET, RED, CRM, NENG };
static void box(List *l, float w, float h, float d, float X, float Y, float Z) {
    static const signed char f[6][3] = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } }; int i;
    for (i = 0; i < 6; i++) { V3 n = v3(f[i][0], f[i][1], f[i][2]), a = v3(n.y, n.z, n.x), b = cross(n, a), p[4]; int k;
        for (k = 0; k < 4; k++) { float s = k == 0 || k == 3 ? -1 : 1, t = k < 2 ? -1 : 1; p[k] = v3(X + (n.x + a.x * s + b.x * t) * w / 2, Y + (n.y + a.y * s + b.y * t) * h / 2, Z + CZ + (n.z + a.z * s + b.z * t) * d / 2); }
        quad(l, p[0], p[1], p[2], p[3], n, n, n, n); }
}
static void rbox(List *l, float w, float d, float h, float R, float X, float Y, float Z) {   /* rounded, with a bevel */
    enum { N = 24 }; float ox[N], oz[N], nx[N], nz[N]; int i, j; float lv[4][2] = { { -.025f, 0 }, { 0, .02f }, { h, .02f }, { h + .025f, 0 } };
    for (i = 0; i < N; i++) { int q = i / 6; float a = (q + (i % 6) / 5.f) * PI / 2, sx = q == 0 || q == 3 ? 1 : -1, sz = q < 2 ? 1 : -1; nx[i] = cosf(a); nz[i] = sinf(a); ox[i] = sx * (w / 2 - R) + R * nx[i]; oz[i] = sz * (d / 2 - R) + R * nz[i]; }
#define P(k, i) v3(X + ox[i] + nx[i] * lv[k][1], Y + lv[k][0], Z + CZ + oz[i] + nz[i] * lv[k][1])
    for (j = 0; j < 3; j++) for (i = 0; i < N; i++) { int e = (i + 1) % N; float up = j == 0 ? -.7f : j == 2 ? .7f : 0, s = j == 1 ? 1 : .7f; V3 a = v3(nx[i] * s, up, nz[i] * s), b = v3(nx[e] * s, up, nz[e] * s); quad(l, P(j, i), P(j, e), P(j + 1, e), P(j + 1, i), a, b, b, a); }
    for (i = 1; i < N - 1; i++) { V3 u = v3(0, 1, 0); push(l, P(3, 0), u, 0, 0); push(l, P(3, i), u, 0, 0); push(l, P(3, i + 1), u, 0, 0); }
#undef P
}
static void cyl(List *l, float r1, float r2, float h, float X, float Y, float Z) {
    int i, n = 20; for (i = 0; i < n; i++) { float a = i * 2 * PI / n, b = (i + 1) * 2 * PI / n; V3 na = v3(cosf(a), 0, sinf(a)), nb = v3(cosf(b), 0, sinf(b)), u = v3(0, 1, 0);
#define Q(m, r, y) v3(X + m.x * (r), Y + (y), Z + CZ + m.z * (r))
        quad(l, Q(na, r2, -h / 2), Q(nb, r2, -h / 2), Q(nb, r1, h / 2), Q(na, r1, h / 2), na, nb, nb, na); push(l, v3(X, Y + h / 2, Z + CZ), u, 0, 0); push(l, Q(na, r1, h / 2), u, 0, 0); push(l, Q(nb, r1, h / 2), u, 0, 0); }
#undef Q
}
static V3 hose(int side, float t) {     /* a smooth line through five points */
    static const float c[5][3] = { { -3.12f, 1.02f, .5f }, { -2.95f, 1.12f, .52f }, { -2.6f, 1.1f, .47f }, { -2.2f, 1.12f, .48f }, { -1.85f, 1.05f, .4f } };
    float u = cl(t) * 4, o[3]; int i = (int)u, k; if (i > 3) i = 3; u -= i;
    for (k = 0; k < 3; k++) { float a = c[i ? i - 1 : 0][k], b = c[i][k], d = c[i + 1][k], e = c[i < 3 ? i + 2 : 4][k]; o[k] = .5f * (2 * b + (d - a) * u + (2 * a - 5 * b + 4 * d - e) * u * u + (3 * b - a - 3 * d + e) * u * u * u); }
    return v3(o[0], o[1], o[2] * side + CZ);
}
static void tube(List *l, int side, float r) {
    int i, j; V3 a[11], b[11], na[11], nb[11];
    for (i = 0; i <= 30; i++) { V3 c = hose(side, i / 30.f), d = norm(sub(hose(side, (i + 1) / 30.f), hose(side, (i - 1) / 30.f))), s = norm(cross(d, v3(0, 1, 0))), u = cross(s, d);
        for (j = 0; j <= 10; j++) { float g = j * PI / 5; nb[j] = v3(s.x * cosf(g) + u.x * sinf(g), s.y * cosf(g) + u.y * sinf(g), s.z * cosf(g) + u.z * sinf(g)); b[j] = v3(c.x + nb[j].x * r, c.y + nb[j].y * r, c.z + nb[j].z * r); }
        if (i) for (j = 0; j < 10; j++) quad(l, a[j], a[j + 1], b[j + 1], b[j], na[j], na[j + 1], nb[j + 1], nb[j]);
        memcpy(a, b, sizeof a); memcpy(na, nb, sizeof na); }
}
static void engine(List *e) {
    int s, k;
    box(&e[DRK], 1.72f, .02f, 1.55f, -2.42f, .72f, 0); box(&e[DRK], .04f, .5f, 1.5f, -1.6f, 1.f, 0); box(&e[BLK], .16f, .1f, 1.2f, -3.22f, 1.f, 0);
    rbox(&e[BLK], 1.02f, .74f, .16f, .09f, -2.42f, .93f, 0); rbox(&e[BLK], .86f, .26f, .05f, .05f, -2.42f, 1.11f, 0);
    for (s = -1; s <= 1; s += 2) for (k = 0; k < 3; k++) rbox(&e[MET], .2f, .1f, .03f, .03f, -2.72f + k * .3f, 1.1f, s * .27f);
    rbox(&e[BLK], .42f, .3f, .2f, .05f, -2.75f, .86f, .58f); rbox(&e[BLK], .36f, .26f, .22f, .04f, -2.f, .86f, -.58f);
    cyl(&e[CRM], .07f, .08f, .12f, -1.95f, 1.1f, .56f); cyl(&e[DRK], .05f, .05f, .05f, -1.95f, 1.18f, .56f); cyl(&e[RED], .035f, .035f, .04f, -2.95f, 1.12f, -.3f);
    cyl(&e[MET], .13f, .15f, .1f, -1.98f, 1.08f, .7f); cyl(&e[MET], .13f, .15f, .1f, -2.2f, 1.05f, -.6f); tube(&e[BLK], 1, .036f); tube(&e[MET], -1, .036f);
}

/* ---------- programs ---------- */
#define PREC "#ifdef GL_ES\nprecision mediump float;\n#endif\n"
static const char *VS_CAR = "attribute highp vec3 p;attribute vec3 n;attribute vec2 u;uniform highp mat4 m,vp;uniform highp vec3 eye,lp;uniform vec3 lc;varying vec3 N,V,L;varying vec2 T;"
    "void main(){highp vec4 w=m*vec4(p,1.);N=(m*vec4(n,0.)).xyz;V=normalize(eye-w.xyz);highp vec3 d=lp-w.xyz;highp float q=dot(d,d)+.0001;"
    "L=lc*((.25+.75*abs(dot(N,d*inversesqrt(q))))/(1.+2.2*q));T=u;gl_Position=vp*w;}";
/* One material for everything: colour (or picture), how metallic, how glossy. The
 * studio's lamps are worked out, not looked up: a long one above, one at each side. */
static const char *FS_CAR = PREC "varying vec3 N,V,L;varying vec2 T;uniform sampler2D tex;uniform vec4 col;uniform vec4 k;uniform vec3 rim;"
    "void main(){vec3 v=normalize(V),n=normalize(N);float a=dot(n,v);if(a<0.){n=-n;a=-a;}vec3 r=reflect(-v,n);"
    "vec3 b=col.rgb;if(k.z>.5)b*=texture2D(tex,T).rgb;"
    "float top=smoothstep(.55,.90,r.y);float side=smoothstep(.26,0.,abs(r.y-.30))*smoothstep(.25,.85,abs(r.x));"
    "float env=.07+1.35*top+1.05*side+.34*smoothstep(-.05,.55,r.y);"
    "float d=.26+.12*n.y+.85*max(dot(n,vec3(-.352,.704,-.616)),0.);vec3 dd=vec3(d)+rim*(.30*max(dot(n,vec3(.291,.388,.874)),0.));"
    "float f=1.-a;f=f*f;f=.05+.6*f*f;"
    "vec3 c=b*dd*(1.-.55*k.x)+env*k.y*mix(vec3(f),b*.62+f*.5,k.x)+b*(k.w+L);gl_FragColor=vec4(c,col.a);}";
/* The same with less work for each point of the screen: the light at the corners, the lamps from a small ready picture. */
#define LIGHT "highp vec4 w=m*vec4(p,1.);vec3 N=(m*vec4(n,0.)).xyz,V=normalize(eye-w.xyz);float a=dot(N,V);if(a<0.){N=-N;a=-a;}vec3 r=reflect(-V,N);" \
    "float d=.26+.12*N.y+.85*max(dot(N,vec3(-.352,.704,-.616)),0.);D=(vec3(d)+rim*(.30*max(dot(N,vec3(.291,.388,.874)),0.)))*(1.-.55*k.x)+vec3(k.w);float f=1.-a;f=f*f;f=.05+.6*f*f;"
static const char *VS_FAST = "attribute highp vec3 p;attribute vec3 n;attribute vec2 u;uniform highp mat4 m,vp;uniform highp vec3 eye,lp;uniform vec3 lc,rim;uniform vec4 k;varying vec3 D;varying vec4 R;varying vec2 T;"
    "void main(){" LIGHT "highp vec3 q=lp-w.xyz;highp float z=dot(q,q)+.0001;D+=lc*((.25+.75*abs(dot(N,q*inversesqrt(z))))/(1.+2.2*z));"
    "R=vec4(r.x*.5+.5,r.y*.5+.5,k.y*f*(1.-.5*k.x),k.y*.62*k.x);T=u;gl_Position=vp*w;}";
/* the same while no scene has its lamp on */
static const char *VS_DAY = "attribute highp vec3 p;attribute vec3 n;attribute vec2 u;uniform highp mat4 m,vp;uniform highp vec3 eye;uniform vec3 rim;uniform vec4 k;varying vec3 D;varying vec4 R;varying vec2 T;"
    "void main(){" LIGHT ""
    "R=vec4(r.x*.5+.5,r.y*.5+.5,k.y*f*(1.-.5*k.x),k.y*.62*k.x);T=u;gl_Position=vp*w;}";
/* the same, and the lamps of a hall over the car in it: where the mirrored look meets its ceiling. s: how far they have moved, how much of them */
#define HALL "float o=max(r.y,.07);G=vec2(w.x+r.x*(5.2-w.y)/o+s.x,w.z+r.z*(5.2-w.y)/o)*vec2(.36,.17);H=s.y*smoothstep(.10,.42,r.y)*(.26+1.3*f);"
static const char *VS_HALL = "attribute highp vec3 p;attribute vec3 n;attribute vec2 u;uniform highp mat4 m,vp;uniform highp vec3 eye,lp;uniform vec3 lc,rim;uniform vec4 k;uniform highp vec2 s;varying vec3 D;varying vec4 R;varying vec2 T;varying highp vec2 G;varying float H;"
    "void main(){" LIGHT "highp vec3 q=lp-w.xyz;highp float z=dot(q,q)+.0001;D+=lc*((.25+.75*abs(dot(N,q*inversesqrt(z))))/(1.+2.2*z));" HALL
    "R=vec4(r.x*.5+.5,r.y*.5+.5,k.y*f*(1.-.5*k.x),k.y*.62*k.x);T=u;gl_Position=vp*w;}";
static const char *FS_HALL = PREC "#ifdef GL_FRAGMENT_PRECISION_HIGH\nvarying highp vec2 G;\n#else\nvarying vec2 G;\n#endif\nvarying vec3 D;varying vec4 R;varying vec2 T;varying float H;uniform sampler2D tex,lamps,hall;uniform vec4 col;"
    "void main(){vec3 b=col.rgb*texture2D(tex,T).rgb;float e=texture2D(lamps,R.xy).r;gl_FragColor=vec4(b*D+e*e*2.9*(vec3(R.z)+b*R.w)+texture2D(hall,G).r*H*(vec3(.92,.96,1.)-b*.45),col.a);}";
static const char *FS_FAST = PREC "varying vec3 D;varying vec4 R;varying vec2 T;uniform sampler2D tex,lamps;uniform vec4 col;"
    "void main(){vec3 b=col.rgb*texture2D(tex,T).rgb;float e=texture2D(lamps,R.xy).r;gl_FragColor=vec4(b*D+e*e*2.9*(vec3(R.z)+b*R.w),col.a);}";
/* the car in the floor: everything at the corners, there are few of them */
static const char *VS_LOW = "attribute highp vec3 p;attribute vec3 n;attribute vec2 u;uniform highp mat4 m,vp;uniform highp vec3 eye;uniform vec3 rim;uniform vec4 k;varying vec3 D;varying vec2 S;varying vec2 T;"
    "void main(){" LIGHT "float e=.07+1.35*smoothstep(.55,.90,r.y)+1.05*(1.-smoothstep(0.,.26,abs(r.y-.30)))*smoothstep(.25,.85,abs(r.x))+.34*smoothstep(-.05,.55,r.y);"
    "S=vec2(e*k.y*f*(1.-.5*k.x),e*k.y*.62*k.x);T=u;gl_Position=vp*w;}";
static const char *FS_LOW = PREC "varying vec3 D;varying vec2 S;varying vec2 T;uniform sampler2D tex;uniform vec4 col;void main(){gl_FragColor=vec4(col.rgb*texture2D(tex,T).rgb*(D+vec3(S.y))+vec3(S.x),1.);}";
static const char *VS_FLAT = "attribute highp vec3 p;attribute vec3 n;attribute vec2 u;uniform highp mat4 m;varying vec2 T;varying vec3 A;void main(){T=u;A=n;gl_Position=m*vec4(p,1.);}";
static const char *FS_BEAM = PREC "varying vec2 T;varying vec3 A;uniform vec4 col;void main(){float g=T.y<.25?mix(1.,.27,1.-T.y*4.):1.-(T.y-.25)/.75;gl_FragColor=vec4(col.rgb*(A.x*g*col.a),0.);}";
static const char *FS_GLOW = PREC "varying vec2 T;varying vec3 A;uniform vec4 col;void main(){float g=1.-min(1.,length(T));gl_FragColor=vec4(A*(g*g*col.a),0.);}";
static const char *FS_BACK = PREC "varying vec2 T;uniform vec4 col;void main(){float g=1.-min(1.,length(T));gl_FragColor=vec4(vec3(.018,.022,.032)+col.rgb*(g*.26),1.);}";
/* the floor: how light it is and how much it covers, from a small ready picture */
static const char *FS_FLOOR = PREC "varying vec2 T;uniform vec4 col;uniform sampler2D tex;void main(){vec4 q=texture2D(tex,T*.5+.5);gl_FragColor=vec4(col.rgb*(q.r*.18),q.a);}";
static const char *FS_TEXT = PREC "varying vec2 T;uniform vec4 col;uniform sampler2D tex;void main(){gl_FragColor=vec4(col.rgb,col.a*texture2D(tex,T).r);}";
static const char *FS_COL = PREC "varying vec2 T;varying vec3 A;uniform vec4 col;void main(){gl_FragColor=vec4(col.rgb,col.a*A.x);}";
static const char *FS_TINT = PREC "varying vec3 A;uniform vec4 col;void main(){gl_FragColor=vec4(A*col.rgb,col.a);}";
/* a round button with its rim: k the rim's colour, rim.x the radius, rim.y the rim's width, in points of the screen */
static const char *FS_DISC = PREC "varying vec2 T;uniform vec4 col,k;uniform vec3 rim;void main(){float r=length(T)*(rim.x+1.);float o=clamp(rim.x+.5-r,0.,1.),i=clamp(rim.x-rim.y+.5-r,0.,1.);"
    "vec4 c=mix(vec4(k.rgb,k.a),vec4(col.rgb,1.),i);gl_FragColor=vec4(c.rgb,c.a*o*col.a);}";
/* the route on the ground: T.x along, from the car to the pin, T.y across, k.x the arrows: they run and point to the pin */
static const char *FS_ROUTE = PREC "varying vec2 T;uniform vec4 col,k;void main(){float e=smoothstep(0.,.16,T.y)*smoothstep(1.,.84,T.y);float c=smoothstep(.35,.5,fract(T.x*26.+abs(T.y-.5)*1.2-k.x))*.55;"
    "gl_FragColor=vec4(mix(vec3(.10,.38,1.),vec3(.75,.9,1.),c),col.a*e*(1.-smoothstep(.86,1.,T.x)));}";
/* the map on the car's own screen, worked out: k = own place on the way, own place across */
static const char *FS_MAP = PREC "varying vec2 T;uniform vec4 col,k;float R(float y){return sin(y*6.2832)*.1214+sin(y*12.5664+1.)*.05;}"
    "void main(){float X=(T.x-.5)*.714+k.y,Y=(.70-T.y)*.4+k.x,f=fract(Y);vec3 c=vec3(.09,.13,.185);"
    "if(X>.164&&X<.378&&f>.27&&f<.443)c=vec3(.106,.227,.204);vec2 w=vec2(X+.3,(f-.3)*1.6);if(dot(w,w)<.0225)c=vec3(.086,.22,.353);"
    "vec4 h=abs(vec4(f)-vec4(.064,.257,.457,.664)-vec4(.044,-.067,.033,-.033)*X);vec4 v=abs(vec4(X)-vec4(-.40,-.18,.236,.436));"
    "float s=min(min(min(h.x,h.y),min(h.z,h.w)),min(min(v.x,v.y),min(v.z,v.w)));c=mix(vec3(.227,.286,.36),c,smoothstep(.0035,.0055,s));"
    "float g=(R(Y+.01)-R(Y-.01))*50.,d=abs(X-R(Y))/sqrt(1.+g*g);c=mix(vec3(.043,.31,.816),c,smoothstep(.0125,.0145,d));c=mix(vec3(.30,.61,1.),c,smoothstep(.008,.010,d));"
    "if(T.y>.88)c=vec3(.05,.067,.09);gl_FragColor=vec4(c*col.a,1.);}";
typedef struct { GLuint p; GLint m, vp, eye, col, k, rim, tex, lp, lc, lamps, hall, s; } Prog;
static Prog pCar, pFast, pDay, pLow, pBeam, pGlow, pBack, pFloor, pText, pCol, pTint, pDisc, pRoute, pMap, pStill, pBake, pLay, pHall, pLamp;
/* The car's lamps, drawn over the ones of the file (0.42): T.x along the lamp from the middle of the car outwards, T.y up. col: front daytime strip, low
 * beam, high beam, turn signal; behind red outline, brake, reverse, turn signal. k: how far the signal has come, 0 front 1 behind, rear fog, how much. */
static const char *FS_LAMP = PREC "varying vec2 T;uniform vec4 col,k;"
 "float line(float d,float w){return 1.-smoothstep(w*.5,w,abs(d));}"
 "float block(vec2 a,vec2 b,float e){vec2 q=smoothstep(a-e,a+e,T)*(1.-smoothstep(b-e,b+e,T));return q.x*q.y;}"
 "float lens(float x){vec2 d=(T-vec2(x,.58))*vec2(.92,.17);float r=length(d);return 1.-smoothstep(.030,.052,r);}"
 "void main(){vec3 c=vec3(0.);float a=0.,f;const vec3 W=vec3(.90,.95,1.),A=vec3(1.,.50,.02),R=vec3(1.,.05,.03);"
 "if(k.y<.5){float s=smoothstep(.03,.06,T.x)*(1.-smoothstep(.95,.98,T.x));float l=max(line(T.y-.17,.15)*s,line(T.x-.94,.035)*smoothstep(.1,.2,T.y)*(1.-smoothstep(.72,.85,T.y)));"
 "float h=max(0.,1.-abs(T.y-.17)*2.2)*.30*s;f=(l+h)*col.x;c+=W*f;a=max(a,l*col.x);"
 "float g=step(T.x,k.x);f=(l+h)*col.w*g;c=mix(c,A*1.05,l*col.w*g);c+=A*h*col.w*g;a=max(a,l*col.w*g);"
 "f=max(lens(.66),lens(.50))*col.y;c+=W*f*1.1;a=max(a,f);f=max(lens(.34),lens(.20))*col.z;c+=W*f*1.2;a=max(a,f);c+=W*.16*max(col.y,col.z);}"
 "else{float s=smoothstep(.03,.06,T.x)*(1.-smoothstep(.95,.98,T.x));float l=max(max(line(T.y-.80,.11),line(T.y-.24,.11))*s,line(T.x-.94,.04)*smoothstep(.2,.28,T.y)*(1.-smoothstep(.76,.84,T.y)));"
 "c=R*(l+.14)*col.x;a=l*col.x;f=block(vec2(.34,.36),vec2(.88,.68),.03)*col.y;c=mix(c,vec3(1.,.16,.10),f);c+=R*.35*col.y;a=max(a,f);"
 "f=block(vec2(.07,.38),vec2(.28,.66),.03);c=mix(c,vec3(.95,.97,1.),f*col.z);a=max(a,f*col.z);f=block(vec2(.36,.36),vec2(.62,.68),.03)*k.z;c=mix(c,vec3(1.,.2,.12),f);a=max(a,f);"
 "f=line(T.y-.24,.17)*s*step(T.x,k.x)*col.w;c=mix(c,A*1.05,f);a=max(a,f);c+=A*.10*col.w;}"
 "gl_FragColor=vec4(c,a)*k.w;}";
static const char *FS_STILL = PREC "varying vec2 T;uniform vec4 col;uniform sampler2D tex;void main(){gl_FragColor=vec4(texture2D(tex,T*.5+.5).rgb*col.a,1.);}";
/* The scene behind a list, darkened, made once: tex the car as it was drawn, lamps how dark it is where, hall white where the
 * lights are seen. Its alpha says how much of the lights it takes away, so all of it is laid over them in one go. */
static const char *FS_BAKE = PREC "varying vec2 T;uniform vec4 col;uniform sampler2D tex,lamps,hall;void main(){vec2 u=T*.5+.5;float d=texture2D(lamps,vec2(u.x,(1.-u.y)*1.11111)).a;gl_FragColor=vec4(mix(texture2D(tex,u).rgb,col.rgb,d),1.-texture2D(hall,u).r*(1.-d));}";
static const char *FS_LAY = PREC "varying vec2 T;uniform vec4 col;uniform sampler2D tex;void main(){gl_FragColor=texture2D(tex,T*.5+.5);}";
static const char *FS_NONE = PREC "void main(){gl_FragColor=vec4(0.);}";
static GLuint shader(GLenum t, const char *s, char *err, int n) { GLuint o = glCreateShader(t); GLint ok = 0; glShaderSource(o, 1, &s, NULL); glCompileShader(o); glGetShaderiv(o, GL_COMPILE_STATUS, &ok); if (!ok) { char l[200] = ""; glGetShaderInfoLog(o, sizeof l, NULL, l); snprintf(err, n, "%s shader: %.150s", t == GL_VERTEX_SHADER ? "vertex" : "fragment", l); glDeleteShader(o); return 0; } return o; }
static int prog(Prog *g, const char *v, const char *f, char *err, int n) {
    GLuint a = shader(GL_VERTEX_SHADER, v, err, n), b = a ? shader(GL_FRAGMENT_SHADER, f, err, n) : 0; GLint ok = 0;
    if (!b) { if (a) glDeleteShader(a); return 0; }
    g->p = glCreateProgram(); glAttachShader(g->p, a); glAttachShader(g->p, b); glBindAttribLocation(g->p, 0, "p"); glBindAttribLocation(g->p, 1, "n"); glBindAttribLocation(g->p, 2, "u"); glLinkProgram(g->p); glDeleteShader(a); glDeleteShader(b);
    glGetProgramiv(g->p, GL_LINK_STATUS, &ok); if (!ok) { char l[200] = ""; glGetProgramInfoLog(g->p, sizeof l, NULL, l); snprintf(err, n, "does not link: %.150s", l); glDeleteProgram(g->p); g->p = 0; return 0; }
#define L(x) g->x = glGetUniformLocation(g->p, #x)
    L(m); L(vp); L(eye); L(col); L(k); L(rim); L(tex); L(lp); L(lc); L(lamps); L(hall); L(s); return 1;
#undef L
}

/* ---------- what is on the graphics chip ---------- */
typedef struct { GLuint vb, ib; int first, count, glass, fade, wheel, axle, paint; float col[4], k[4]; } Item;   /* fade: see-through for the sound; axle: does not turn, but stays with the wheels when the body moves */
static Item it[40]; static int nit; static GLuint buf[160]; static int nbuf;
static V3 lampat[4]; static int lampn[4];   /* the middle of the headlights and of the lights behind, right and left */
static Item lamp[4]; static V3 lampm[4], mirr[2], third;       /* the lamps in fine pieces, left and right, front first; their middles, the mirrors, the top of the rear window */
static int lamps_ = -1; static float sweep_ = 1;       /* which are on, -1 not known; and how far the turn signal has come */
#define GLINT (lamps_ < 0 || lamps_ & L_PART)      /* not all are known: they glint as they always did */
static float hubz[8], far_ = 1;     /* on which side each wheel is; how much of the driver's side is to be seen */
static V3 hub[8]; static int nhub;          /* the middle of each wheel */
enum { BEAM, RING, SHADE, HOOP, DISC, GLOBE, ARCS, ROUTE, PIN, DOT, BEZEL, CHROME, CARD, INCARD, NSHAPE };
static Item seat;                       /* the inside, simpler, for when it is only seen through the windows */
static Item low[16]; static int nlow;       /* the car in the floor: fade is 2 for the bonnet */
static GLuint tCar, tFont, tWhite, tFloor, tLamps, tHall, tQr, tShade, vBon, iBon, vEng[NENG], vUnit, vS[NSHAPE]; static int cBon, cEng[NENG], cS[NSHAPE], shaded_;
/* The stage's own shapes go to the chip at once. The car's are made by a second thread, which must not talk to the chip:
 * they get their number and wait here for scene_more(). */
/* What one thread has finished before TELL, the other sees after ASK. */
#define TELL(x, v) __atomic_store_n(&(x), (v), __ATOMIC_RELEASE)
#define ASK(x) __atomic_load_n(&(x), __ATOMIC_ACQUIRE)
static struct { GLenum t; GLuint b; void *d; long n; } parcel[sizeof buf / sizeof *buf]; static int nparcel; static int nsent, later;
/* Wheels of another car (0.40): a set of its own, with its own picture, for the car's are taken by the body. Made by the second thread too. */
enum { NRIM = 4, RIMS = 14 };
typedef struct {
    int state, n, nlow, nhub, nbuf, sent, tw, th, tbytes; Item it[RIMS], low[RIMS]; V3 hub[8]; float lo[8][3], hi[8][3];      /* state: 0 not read, 1 read, 2 on the chip, -1 could not be read */
    GLuint tex, buf[RIMS * 4]; struct { GLenum t; void *d; long n; } part[RIMS * 4]; uint8_t *px; double took; char why[80]; } Rims;
static Rims rims[NRIM]; static const Rims *worn_; static Rims *into;    /* worn_: instead of the car's own; into: the second thread's, what it makes is for this set */
static int rim_ = -1, own_ = -1;            /* the design that is wanted, -1 the car's own; and which that is, -1 not known */
static GLuint tMini[NRIM];                  /* a picture of each, for the buttons */
static GLuint vbo(GLenum t, const void *d, long n) {
    if (into) { int i = into->nbuf; if (i >= RIMS * 4 || !(into->part[i].d = malloc(n + 1))) { oom = 1; return 0; } into->part[i].t = t; into->part[i].n = n; memcpy(into->part[i].d, d, n); into->nbuf++; return into->buf[i]; }
    GLuint b; if (nbuf >= (int)(sizeof buf / sizeof *buf)) { oom = 1; return 0; }
    b = buf[nbuf++]; scene_gpu_bytes += n;
    if (!later) { glBindBuffer(t, b); glBufferData(t, n, d, GL_STATIC_DRAW); return b; }
    parcel[nparcel].t = t; parcel[nparcel].b = b; parcel[nparcel].n = n; if (!(parcel[nparcel].d = malloc(n + 1))) { oom = 1; return 0; }
    memcpy(parcel[nparcel].d, d, n); TELL(nparcel, nparcel + 1); return b;
}
static GLuint list(List *l, int *n) { GLuint b = l->n ? vbo(GL_ARRAY_BUFFER, l->v, (long)l->n * sizeof(Vtx)) : 0; *n = l->n; free(l->v); memset(l, 0, sizeof *l); return b; }
/* Puts the triangles in an order in which the chip can use a corner again that it has just worked out (it keeps about
 * 16): always one that shares a corner with those before. Sander, Nehab and Barczak's way, 2007. */
static void order(uint16_t *ix, int n, int nv) {
    enum { KEEP = 14 }; int nt = n / 3, i, j, k, f = 0, next_ = 0, now_ = KEEP + 1, nd_ = 0, no = 0;
    int *at = calloc(nv + 2, sizeof(int)), *adj = malloc((n + 1) * sizeof(int)), *live = calloc(nv + 1, sizeof(int)), *when = calloc(nv + 1, sizeof(int)), *dead = malloc((n + 1) * sizeof(int)); char *done = calloc(nt + 1, 1); uint16_t *out = malloc((n + 1) * sizeof *out);
    if (at && adj && live && when && dead && done && out && n) {
        for (i = 0; i < n; i++) live[ix[i]]++;
        for (i = 0; i < nv; i++) at[i + 1] = at[i] + live[i];
        for (i = 0; i < n; i++) adj[at[ix[i]] + when[ix[i]]++] = i / 3;
        memset(when, 0, (nv + 1) * sizeof(int)); f = ix[0];
        while (f >= 0) { int first = nd_, best = -1, bp = -1;
            for (i = at[f]; i < at[f + 1]; i++) { int t = adj[i]; if (done[t]) continue; done[t] = 1;
                for (j = 0; j < 3; j++) { k = ix[t * 3 + j]; out[no++] = (uint16_t)k; dead[nd_++] = k; live[k]--; if (now_ - when[k] > KEEP) when[k] = now_++; } }
            for (i = first; i < nd_; i++) { int p = 0; k = dead[i]; if (live[k] <= 0) continue; if (now_ - when[k] + 2 * live[k] <= KEEP) p = now_ - when[k]; if (p > bp) { bp = p; best = k; } }
            while (best < 0 && nd_ > 0) { k = dead[--nd_]; if (live[k] > 0) best = k; }
            while (best < 0 && next_ < nv) { if (live[next_] > 0) best = next_; next_++; }
            f = best; }
        if (no == n) memcpy(ix, out, n * sizeof *ix);
    }                                   /* without memory for it they stay as they were */
    free(at); free(adj); free(live); free(when); free(dead); free(done); free(out);
}
/* Joins corners: those that are the same (cell 0), or all within one cell that face the same way, which makes a
 * simpler shape. Triangles that lose their area go. Adds the shape to the chip, gives how many indices. */
/* A shape is drawn in blocks of about 80 cm: those off the screen are left out. In the close-ups that is up to two
 * thirds of the car. */
typedef struct { GLuint ib; int first, count; float lo[3], hi[3]; } Block;
static Block block[1200]; static int nblock; static M4 view_;
static int stage_buf, stage_block; static long stage_bytes; static int stage_corners;    /* so much of it is the stage's own; the rest is the car */
static void blocks(uint16_t *ix, int n, const Vtx *v, int nv) {
    enum { SIDE = 64 }; int at[SIDE + 1] = { 0 }, i, j, k; uint16_t *t = malloc((n + 1) * sizeof *t); uint8_t *b = malloc(n / 3 + 1);
    if (into || !t || !b || nblock + SIDE > (int)(sizeof block / sizeof *block)) { free(t); free(b); order(ix, n, nv); return; }   /* then it is drawn whole */
    for (i = 0; i < n / 3; i++) { float m[3]; const uint16_t *q = ix + i * 3; for (j = 0; j < 3; j++) m[j] = (v[q[0]].p[j] + v[q[1]].p[j] + v[q[2]].p[j]) / 3; b[i] = (uint8_t)(((int)floorf((m[0] + 4) / .8f) & 15) * 4 + (m[1] > .8f) * 2 + (m[2] > 0)); at[b[i] + 1]++; }
    for (i = 0; i < SIDE; i++) at[i + 1] += at[i];
    { int to[SIDE]; memcpy(to, at, sizeof to); for (i = 0; i < n / 3; i++) memcpy(t + to[b[i]]++ * 3, ix + i * 3, 3 * sizeof *t); }
    memcpy(ix, t, n / 3 * 3 * sizeof *ix); free(t); free(b);
    for (i = 0; i < SIDE; i++) if (at[i + 1] > at[i]) { Block *o = &block[nblock++]; o->ib = 0; o->first = at[i] * 3; o->count = (at[i + 1] - at[i]) * 3; order(ix + o->first, o->count, nv);
        for (k = 0; k < 3; k++) { o->lo[k] = 1e9f; o->hi[k] = -1e9f; for (j = 0; j < o->count; j++) { float x = v[ix[o->first + j]].p[k]; if (x < o->lo[k]) o->lo[k] = x; if (x > o->hi[k]) o->hi[k] = x; } } }
}
/* Is the box beyond one side of the picture with all its corners? */
static int outside(const M4 *m, const Block *b) {
    int c, k, o[6] = { 0 };
    for (c = 0; c < 8; c++) { float x = c & 1 ? b->hi[0] : b->lo[0], y = c & 2 ? b->hi[1] : b->lo[1], z = c & 4 ? b->hi[2] : b->lo[2], q[4];
        for (k = 0; k < 4; k++) q[k] = m->m[k] * x + m->m[4 + k] * y + m->m[8 + k] * z + m->m[12 + k];
        for (k = 0; k < 3; k++) { o[k * 2] += q[k] < -q[3]; o[k * 2 + 1] += q[k] > q[3]; } }
    for (k = 0; k < 6; k++) if (o[k] == 8) return 1;
    return 0;
}
static void solid(GLuint ib, int count, M4 h) {
    int i = 0, a = 0, n = 0; M4 m; glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ib);
    if (!(scene_parts & (PART_OLD | PART_WHOLE))) while (i < nblock && block[i].ib != ib) i++; else i = nblock;
    if (i == nblock) { glDrawElements(GL_TRIANGLES, count, GL_UNSIGNED_SHORT, (void *)0); return; }
    m = mul(view_, h);
    for (;; i++) {                      /* neighbours go in one call */
        int more = i < nblock && block[i].ib == ib, in = more && !outside(&m, &block[i]);
        if (in) { if (!n) a = block[i].first; n += block[i].count; }
        else if (n) { glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_SHORT, (void *)(long)(a * 2)); n = 0; }
        if (!more) break; }
}
static int weld(const Vtx *v, const uint16_t *ix, int n, float cell, GLuint *vb, GLuint *ib) {
    typedef struct { int c[4]; int used; float p[3], m[3], u[2]; int k; } Cell;
    int cap = 1024, i, j, nc = 0, no = 0, b0; int *tab; Cell *c; uint16_t *out; Vtx *o;
    while (cap < n * 2) cap *= 2;
    tab = malloc(cap * sizeof *tab); c = malloc((n + 1) * sizeof *c); out = malloc((n + 1) * sizeof *out); if (!tab || !c || !out) { free(tab); free(c); free(out); oom = 1; return 0; }
    memset(tab, -1, cap * sizeof *tab);
    for (i = 0; i + 2 < n; i += 3) { int t[3];
        for (j = 0; j < 3; j++) { const Vtx *q = &v[ix ? ix[i + j] : i + j]; int key[4], x; unsigned h;
            if (cell > 0) { int a = abs(q->n[0]) > abs(q->n[1]) ? 0 : 1; if (abs(q->n[2]) > abs(q->n[a])) a = 2; for (x = 0; x < 3; x++) key[x] = (int)floorf(q->p[x] / cell); key[3] = a * 2 + (q->n[a] < 0); }
            else { memcpy(key, q->p, 12); key[3] = (int)((unsigned)(uint8_t)q->n[0] | (unsigned)(uint8_t)q->n[1] << 8 | (unsigned)(uint8_t)q->n[2] << 16); }
            h = (unsigned)key[0] * 73856093u ^ (unsigned)key[1] * 19349663u ^ (unsigned)key[2] * 83492791u ^ (unsigned)key[3] * 2654435761u; h ^= h >> 15; h &= cap - 1;
            while ((x = tab[h]) >= 0 && (memcmp(c[x].c, key, sizeof key) || (cell <= 0 && memcmp(c[x].u, q->u, 8)))) h = (h + 1) & (cap - 1);
            if (x < 0) { x = tab[h] = nc++; memset(&c[x], 0, sizeof *c); memcpy(c[x].c, key, sizeof key); c[x].u[0] = q->u[0]; c[x].u[1] = q->u[1]; }
            if (cell > 0 || !c[x].k) { for (int y = 0; y < 3; y++) { c[x].p[y] += q->p[y]; c[x].m[y] += q->n[y]; } c[x].k++; } t[j] = x; }
        if (t[0] != t[1] && t[1] != t[2] && t[0] != t[2] && nc < 65536) for (j = 0; j < 3; j++) out[no++] = (uint16_t)t[j]; }
    if (nc >= 65536) nc = no = 0;
    if (!into) scene_corners += nc;
    b0 = nblock;
    if ((o = calloc(nc + 1, sizeof *o))) {
        for (i = 0; i < nc; i++) { V3 q = norm(v3(c[i].m[0], c[i].m[1], c[i].m[2])); for (j = 0; j < 3; j++) o[i].p[j] = c[i].p[j] / c[i].k; o[i].n[0] = (int8_t)(q.x * 127); o[i].n[1] = (int8_t)(q.y * 127); o[i].n[2] = (int8_t)(q.z * 127); o[i].u[0] = c[i].u[0]; o[i].u[1] = c[i].u[1]; }
        blocks(out, no, o, nc);
        *vb = vbo(GL_ARRAY_BUFFER, o, (long)nc * sizeof *o); *ib = vbo(GL_ELEMENT_ARRAY_BUFFER, out, (long)no * 2);
        while (b0 < nblock) block[b0++].ib = *ib;
    } else oom = 1;
    free(tab); free(c); free(out); free(o); return no;
}
static void lower(const Item *like, const Vtx *v, const uint16_t *ix, int n, float cell, int bonnet) { Item *l; if (nlow >= 16) return; l = &low[nlow++]; *l = *like; l->first = 0; l->fade = bonnet ? 2 : 0; l->count = weld(v, ix, n, cell, &l->vb, &l->ib); }
static GLuint picture(int w, int h, GLenum f, const void *px) {
    GLuint t; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t); glTexImage2D(GL_TEXTURE_2D, 0, f, w, h, 0, f, GL_UNSIGNED_BYTE, px); scene_gpu_bytes += (long)w * h * (f == GL_LUMINANCE_ALPHA ? 2 : 1);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); return t;
}
static float ease(float x, float a, float b);
static int pictures(void) {             /* the floor (light, cover) and the studio's lamps by direction */
    enum { N = 256 }; unsigned char *b = malloc(N * N * 2), w = 255; int x, y; if (!b) return 0;
    for (y = 0; y < N; y++) for (x = 0; x < N; x++) { float X = (x + .5f) / N * 2 - 1, Y = (y + .5f) / N * 2 - 1, q = (X * X + Y * Y) * 576, r = sqrtf(q), sh = 1 - ease(r, 1.2f, 3.9f), l = (.035f + .13f * expf(-q * .0143f)) * (1 - .6f * sh), a = (.88f - .12f * expf(-q * .0714f)) * (1 - ease(r, 15, 23));
        b[(y * N + x) * 2] = (unsigned char)(l / .18f * 255 + .5f); b[(y * N + x) * 2 + 1] = (unsigned char)(a * 255 + .5f); }
    tFloor = picture(N, N, GL_LUMINANCE_ALPHA, b);
    for (y = 0; y < 128; y++) for (x = 0; x < 64; x++) { float X = fabsf((x + .5f) / 32 - 1), Y = (y + .5f) / 64 - 1, e = .07f + 1.35f * ease(Y, .55f, .90f) + 1.05f * (1 - ease(fabsf(Y - .30f), 0, .26f)) * ease(X, .25f, .85f) + .34f * ease(Y, -.05f, .55f);
        b[y * 64 + x] = (unsigned char)(sqrtf(e / 2.9f) * 255 + .5f); }
    tLamps = picture(64, 128, GL_LUMINANCE, b); tWhite = picture(1, 1, GL_LUMINANCE, &w);
    /* one lamp of the hall, a long tube with soft ends; the picture repeats */
    for (y = 0; y < 64; y++) for (x = 0; x < 64; x++) { float X = fabsf((x + .5f) / 32 - 1), Y = fabsf((y + .5f) / 32 - 1); b[y * 64 + x] = (unsigned char)(255 * ((1 - ease(X, .10f, .22f)) * (1 - ease(Y, .55f, .80f)) * .88f + .12f * (1 - ease(X, .1f, .8f)) * (1 - ease(Y, .4f, 1))) + .5f); }
    tHall = picture(64, 64, GL_LUMINANCE, b); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
    glGenerateMipmap(GL_TEXTURE_2D); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); free(b); return 1;
}
static void set4(float *d, float a, float b, float c, float e) { d[0] = a; d[1] = b; d[2] = c; d[3] = e; }
/* The paint: colour, how metallic, how glossy. The first is what the still pictures were made with. */
static const struct { const char *name; float c[4], k[4]; } PAINTS[] = {
    { "silver", { .80f, .82f, .84f, 1 }, { .55f, 1.f, 1, 0 } },
    { "white",  { 1.f, 1.01f, 1.03f, 1 }, { .10f, .8f, 1, 0 } },
    { "black",  { .022f, .024f, .030f, 1 }, { .30f, 2.1f, 1, 0 } },
    { "grey",   { .21f, .225f, .25f, 1 }, { .60f, 1.7f, 1, 0 } },
    { "blue",   { .035f, .13f, .40f, 1 }, { .55f, 1.7f, 1, 0 } },
    { "red",    { .56f, .030f, .040f, 1 }, { .40f, 1.6f, 1, 0 } },
    { "brown",  { .24f, .165f, .12f, 1 }, { .60f, 1.6f, 1, 0 } },
    { "green",  { .055f, .20f, .13f, 1 }, { .55f, 1.7f, 1, 0 } } };
static int paint_, shine_;
int scene_paint(const char *name) { int i; for (i = 0; i < (int)(sizeof PAINTS / sizeof *PAINTS); i++) if (!strcmp(name, PAINTS[i].name)) { paint_ = i; return 1; } return 0; }
const float *scene_colour(int silver) { return PAINTS[silver ? 0 : paint_].c; }
void scene_shine(int on) { shine_ = on; }
static float yaw_, tilt_, least_, most_;
void scene_tilts(float *least, float *most) { *least = least_; *most = most_; }
void scene_orbit(float yaw, float tilt) { yaw_ = yaw; tilt_ = tilt; }
void scene_lamps(int lit, float sweep) { lamps_ = lit; sweep_ = sweep; }
/* k: metallic, glossy, has the picture, own light */
static void material(Item *i, const char *part, const char *m) {
    set4(i->col, 1, 1, 1, 1); set4(i->k, .05f, .25f, 1, 0);
    if (strstr(m, "Paint")) i->paint = 1;      /* its colour is looked up when it is drawn: it may change */
    else if (strstr(m, "Windows") || strstr(m, "HeadlightCover")) { set4(i->col, .03f, .035f, .045f, strcmp(part, "Frontlight") ? .72f : .14f); set4(i->k, .1f, 1.3f, 0, 0); i->glass = 1; }
    else if (strstr(m, "Alloy") || strstr(m, "Rims")) set4(i->k, .7f, .9f, 1, 0);
    else if (strstr(m, "Brake")) set4(i->k, .5f, .6f, 1, 0);
    else if (strstr(m, "Tyre") || strstr(m, "Tire")) set4(i->k, 0, .12f, 1, 0);
    else if (strstr(m, "Exhaust") || strstr(m, "Chrome") || strstr(m, "Reiling")) { set4(i->col, .8f, .83f, .85f, 1); set4(i->k, 1, 1.2f, 0, 0); }
    else if (strstr(m, "Grill") && !strstr(m, "Grillback")) { set4(i->col, .58f, .61f, .64f, 1); set4(i->k, 1, .9f, 0, 0); }
    else if (strstr(m, "Rear_L")) set4(i->k, 0, .9f, 1, .55f);
}
/* The rings at the nose and the tail have the paint's material, but are pieces of their own: the only ones there that are so
 * wide, touch nothing else and have so many triangles (the bonnet's edge has a few). Behind some is a block that holds them,
 * a piece of its own or not; one would see it as a lump, so it is black. is[], for each triangle of a painted part:
 * 1 the rings, 2 the block, 0 neither. */
static int rings(const Mesh *m, const Sub *u, unsigned char *is) {
    enum { MOST = 1500 }; int *t = malloc(MOST * sizeof *t), *up = malloc(MOST * sizeof *up), n = 0, i, j, k, c, any = 0; memset(is, 0, u->count / 3); if (!t || !up) { free(t); free(up); oom = 1; return 0; }
    for (i = 0; i + 2 < u->count && n < MOST; i += 3) { int nose = 1, tail = 1; for (k = 0; k < 3; k++) { const float *p = m->v[m->ix[u->first + i + k]].p; float z = fabsf(p[2] - CZ); nose &= p[0] < -3.38f && p[1] > .82f && p[1] < 1.1f && z < .25f; tail &= p[0] > 3.66f && p[1] > 1.2f && p[1] < 1.5f && z < .2f; } if (nose || tail) { up[n] = n; t[n++] = i; } }
#define ROOT(a) while (up[a] != a) a = up[a] = up[up[a]]
    for (i = 0; i < n; i++) for (j = 0; j < i; j++) { int a = i, b = j, hit = 0; ROOT(a); ROOT(b); if (a == b) continue;
        for (k = 0; k < 9 && !hit; k++) hit = !memcmp(m->v[m->ix[u->first + t[i] + k / 3]].p, m->v[m->ix[u->first + t[j] + k % 3]].p, 12);
        if (hit) up[a] = b; }
    for (c = 0; c < n; c++) if (up[c] == c) { float lo = 9, hi = -9, x = 9; int many = 0; for (i = 0; i < n; i++) { j = i; ROOT(j); if (j == c) for (many++, k = 0; k < 3; k++) { const float *p = m->v[m->ix[u->first + t[i] + k]].p; if (p[2] < lo) lo = p[2]; if (p[2] > hi) hi = p[2]; if (p[0] < x) x = p[0]; } }
        if (hi - lo > .27f && many > 80) for (i = 0; i < n; i++) { j = i; ROOT(j); if (j == c) { int block = many < 200; for (k = 0; k < 3; k++) block |= x < 0 && m->v[m->ix[u->first + t[i] + k]].p[0] > x + .07f; is[t[i] / 3] = 1 + block; any++; } } }
#undef ROOT
    free(t); free(up); return any; }
static void ball(List *l, float r, float X, float Y, float Z) {
    int i, j; for (i = 0; i < 10; i++) for (j = 0; j < 16; j++) { V3 n[4]; int k; for (k = 0; k < 4; k++) { float a = (i + (k > 1)) * PI / 10, b = (j + (k == 1 || k == 2)) * PI / 8; n[k] = v3(sinf(a) * cosf(b), cosf(a), sinf(a) * sinf(b)); }
#define B(k) v3(X + n[k].x * r, Y + n[k].y * r, Z + n[k].z * r)
        quad(l, B(0), B(1), B(2), B(3), n[0], n[1], n[2], n[3]); }
#undef B
}
static V3 arc(int k, float u); static void arcs(List *l) { int i, k; const V3 w = v3(1, 0, 0); for (i = 0; i < 5; i++) for (k = 0; k < 20; k++) { push(l, arc(i, k / 20.f), w, 0, 0); push(l, arc(i, (k + 1) / 20.f), w, 0, 0); } }
static V3 arc(int k, float u) {      /* from the antenna up to the globe */
    float a = k * 2 * PI / 5, p = (1 - u) * (1 - u), q = 2 * u * (1 - u), r = u * u;
    return v3(aerial.x * p + (aerial.x + cosf(a) * .9f) * q + (1.1f + cosf(a) * .5f) * r, aerial.y * p + 3.1f * q + 3.5f * r, CZ + (sinf(a) * .9f) * q + (sinf(a) * .5f) * r);
}
static V3 way(float u) {              /* the route on the ground */
    static const float c[6][2] = { { 4, 0 }, { 0, 0 }, { -5, 0 }, { -9, -.4f }, { -12, -2.6f }, { -15, -3.2f } }; float o[2]; int i, k; u = cl(u) * 5; i = (int)u; if (i > 4) i = 4; u -= i;
    for (k = 0; k < 2; k++) { float a = c[i ? i - 1 : 0][k], b = c[i][k], d = c[i + 1][k], e = c[i < 4 ? i + 2 : 5][k]; o[k] = .5f * (2 * b + (d - a) * u + (2 * a - 5 * b + 4 * d - e) * u * u + (3 * b - a - 3 * d + e) * u * u * u); }
    return v3(o[0], .03f, o[1] + CZ);
}
#define RINGY 259                   /* the menu's clock bar covers 431 and below: the name and the second line end above it */
static void band(List *l, float x0, float x1, float y0, float y1, float a0, float a1) { V3 p = v3(a0, 0, 0), q = v3(a1, 0, 0); quad(l, v3(x0, y0, 0), v3(x1, y0, 0), v3(x1, y1, 0), v3(x0, y1, 0), p, p, q, q); }
/* A card with round corners, soft at its edge by one point. */
#define CARD_X0 582
#define CARD_X1 793
#define CARD_Y0 338
#define CARD_Y1 386
static V3 rim(float x0, float y0, float x1, float y1, float r, int i, float out) {  /* 28 places round it, seven at each corner */
    float a = (i / 7 % 4 * 6 + i % 7) * PI / 12; int c = i / 7 % 4;
    return v3((c == 0 || c == 3 ? x1 - r : x0 + r) + (r + out) * cosf(a), (c < 2 ? y1 - r : y0 + r) + (r + out) * sinf(a), 0); }
static void plate(List *l, float x0, float y0, float x1, float y1, float r) {
    const V3 on = v3(1, 0, 0), off = v3(0, 0, 0); int i;
    for (i = 0; i < 28; i++) { V3 a = rim(x0, y0, x1, y1, r, i, -.5f), b = rim(x0, y0, x1, y1, r, i + 1, -.5f);
        push(l, v3((x0 + x1) / 2, (y0 + y1) / 2, 0), on, 0, 0); push(l, a, on, 0, 0); push(l, b, on, 0, 0);
        quad(l, a, b, rim(x0, y0, x1, y1, r, i + 1, .5f), rim(x0, y0, x1, y1, r, i, .5f), on, on, off, off); } }
static void shapes(List *s) {         /* everything that is ours besides the engine */
    int i, k; V3 u = v3(0, 1, 0), w = v3(1, 0, 0), o = v3(0, 0, 0);
    for (i = 0; i < 150; i++) {         /* the light beams behind */
        float a = i * 2.399963f, R = 20 + (i * 37 % 30) / 10.f, h = (.05f + (i * 31 % 4) * .035f) / 2; V3 c = v3(R * cosf(a), 0, R * sinf(a)), d = v3(-sinf(a) * h, 0, cosf(a) * h), n = v3((.05f + (i * 73 % 50) / 260.f) * 3, 0, 0); if (n.x > 1) n.x = 1;
        for (k = 0; k < 6; k++) { static const int g[6] = { 0, 1, 2, 1, 3, 2 }; int x = g[k] & 1, y = g[k] >> 1; push(&s[BEAM], v3(c.x + d.x * (x ? 1 : -1), y ? 8.9f : -.1f, c.z + d.z * (x ? 1 : -1)), n, (float)x, (float)y); }
    }
    for (i = 0; i < 128; i++) for (k = 0; k < 4; k++) {     /* the ring: a soft line with a halo. The front half comes first */
        static const float r[5] = { -4, -1.3f, 0, 1.3f, 4 }, al[5] = { 0, .22f, 1, .22f, 0 }; float a = i * PI / 64, b = (i + 1) * PI / 64;
#define E(a, r) v3(400 + (348 + (r)) * cosf(a), RINGY + (74 + (r)) * sinf(a), 0)
        quad(&s[RING], E(a, r[k]), E(b, r[k]), E(b, r[k + 1]), E(a, r[k + 1]), v3(al[k], 0, 0), v3(al[k], 0, 0), v3(al[k + 1], 0, 0), v3(al[k + 1], 0, 0)); }
#undef E
    plate(&s[CARD], CARD_X0, CARD_Y0, CARD_X1, CARD_Y1, 12); plate(&s[INCARD], CARD_X0 + 1, CARD_Y0 + 1, CARD_X1 - 1, CARD_Y1 - 1, 11);
    push(&s[CARD], v3(743, CARD_Y1, 0), v3(1, 0, 0), 0, 0); push(&s[CARD], v3(757, CARD_Y1, 0), v3(1, 0, 0), 0, 0); push(&s[CARD], v3(750, CARD_Y1 + 7, 0), v3(1, 0, 0), 0, 0);      /* points at the key's name */
    band(&s[SHADE], 0, 800, 300, 399, 0, .82f); band(&s[SHADE], 0, 800, 399, 480, .82f, .96f); band(&s[SHADE], 0, 800, 0, 60, .6f, 0);
    for (i = 0; i < 64; i++) { float a = i * PI / 32, b = (i + 1) * PI / 32; V3 p = v3(cosf(a), sinf(a), 0), q = v3(cosf(b), sinf(b), 0);
        quad(&s[HOOP], v3(p.x * .93f, p.y * .93f, 0), v3(q.x * .93f, q.y * .93f, 0), v3(q.x * .965f, q.y * .965f, 0), v3(p.x * .965f, p.y * .965f, 0), o, o, w, w); quad(&s[HOOP], v3(p.x * .965f, p.y * .965f, 0), v3(q.x * .965f, q.y * .965f, 0), q, p, w, w, o, o);
        push(&s[DISC], o, w, 0, 0); push(&s[DISC], p, w, 0, 0); push(&s[DISC], q, w, 0, 0); }
#define G(i, j) v3(.78f * sinf((i) * PI / 12) * cosf((j) * PI / 10), .78f * cosf((i) * PI / 12), .78f * sinf((i) * PI / 12) * sinf((j) * PI / 10))
    for (i = 0; i < 12; i++) for (k = 0; k < 20; k++) { push(&s[GLOBE], G(i, k), w, 0, 0); push(&s[GLOBE], G(i + 1, k), w, 0, 0); if (i) { push(&s[GLOBE], G(i, k), w, 0, 0); push(&s[GLOBE], G(i, k + 1), w, 0, 0); } }
#undef G
    arcs(&s[ARCS]);
    for (i = 0; i < 80; i++) { V3 a = way(i / 80.f), b = way((i + 1) / 80.f), d = norm(sub(way((i + 1) / 80.f), way((i - 1) / 80.f))), e = norm(sub(way((i + 2) / 80.f), way(i / 80.f))), p[4]; float t[6][2] = { { 0, 0 }, { 0, 1 }, { 1, 1 }, { 0, 0 }, { 1, 1 }, { 1, 0 } }; static const int g[6] = { 0, 1, 2, 0, 2, 3 };
        p[0] = v3(a.x - d.z * .36f, a.y, a.z + d.x * .36f); p[1] = v3(a.x + d.z * .36f, a.y, a.z - d.x * .36f); p[2] = v3(b.x + e.z * .36f, b.y, b.z - e.x * .36f); p[3] = v3(b.x - e.z * .36f, b.y, b.z + e.x * .36f);
        for (k = 0; k < 6; k++) push(&s[ROUTE], p[g[k]], u, (i + t[k][0]) / 80.f, t[k][1]); }
    ball(&s[PIN], .42f, 0, 1.35f, 0); cyl(&s[PIN], .37f, .01f, .95f, 0, .72f, -CZ); ball(&s[DOT], .17f, .32f, 1.42f, .1f);
    box(&s[BEZEL], .45f, .262f, .014f, 0, .14f, -CZ); box(&s[CHROME], .45f, .004f, .016f, 0, .273f, -CZ);
}
/* Without the car there is nothing to see. Any other effect that is refused is left out and named in the result.
 * The first STAGE are needed for the empty stage, the others wait until it is on the screen. */
static const struct { Prog *g; const char **v, **f, *name; } P[] = {
    { &pBack, &VS_FLAT, &FS_BACK, "background" }, { &pBeam, &VS_FLAT, &FS_BEAM, "beam" }, { &pFloor, &VS_FLAT, &FS_FLOOR, "floor" }, { &pGlow, &VS_FLAT, &FS_GLOW, "glow" }, { &pCol, &VS_FLAT, &FS_COL, "colour" }, { &pDisc, &VS_FLAT, &FS_DISC, "disc" }, { &pText, &VS_FLAT, &FS_TEXT, "text" },
    { &pCar, &VS_CAR, &FS_CAR, "car" }, { &pFast, &VS_FAST, &FS_FAST, "fast car" }, { &pDay, &VS_DAY, &FS_FAST, "car without lamp" }, { &pLow, &VS_LOW, &FS_LOW, "car in the floor" }, { &pTint, &VS_FLAT, &FS_TINT, "tint" }, { &pRoute, &VS_FLAT, &FS_ROUTE, "route" }, { &pMap, &VS_FLAT, &FS_MAP, "map" }, { &pStill, &VS_FLAT, &FS_STILL, "still" }, { &pBake, &VS_FLAT, &FS_BAKE, "still and dark" }, { &pLay, &VS_FLAT, &FS_LAY, "both laid over" }, { &pHall, &VS_HALL, &FS_HALL, "car in a hall" }, { &pLamp, &VS_FLAT, &FS_LAMP, "lamps" } };
enum { STAGE = 7, NPROG = sizeof P / sizeof *P };
static int nprog, goodprogs;
static void program(void) {
    char e[200]; int i = nprog++;
    if (prog(P[i].g, *P[i].v, *P[i].f, e, sizeof e)) goodprogs++;
    else { printf("ERROR: %s: %s\n", P[i].name, e); if (P[i].g != &pCar && !prog(P[i].g, VS_FLAT, FS_NONE, e, sizeof e)) printf("ERROR: %s: its stand-in too: %s\n", P[i].name, e); }
    if (nprog == NPROG) printf("shaders: %d of %d\n", goodprogs, NPROG);
}

/* ---------- loading: the stage first, the car while one looks at it ---------- */
static Car load_car; static const Which *load_which; static int loaded_, load_rc, threaded; static int load_done, stage_up, quit_; static pthread_t load_th; static char load_err[256]; static double load_t0, load_t1, load_t2; static time_t load_from;
static double clock_(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return t.tv_sec + t.tv_nsec / 1e9; }
/* where the free original is, as a square code for a phone, with the white edge it needs */
#define QRS 36
static void qr_picture(void) {
    static unsigned char d[QRS * QRS]; int x, y, e = (QRS - QR) / 2; memset(d, 255, sizeof d);
    for (y = 0; y < QR; y++) for (x = 0; x < QR; x++) if (QR_ROW[y][x] == '#') d[(y + e) * QRS + x + e] = 0;
    glGenTextures(1, &tQr); glBindTexture(GL_TEXTURE_2D, tQr); glTexImage2D(GL_TEXTURE_2D, 0, GL_LUMINANCE, QRS, QRS, 0, GL_LUMINANCE, GL_UNSIGNED_BYTE, d); scene_gpu_bytes += sizeof d;
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); }
int scene_stage(char *err, int errlen) {
    int i; List s[NSHAPE]; Vtx q[4]; static const float un[4][2] = { { -1, -1 }, { 1, -1 }, { -1, 1 }, { 1, 1 } };
    memset(s, 0, sizeof s); oom = 0; nit = nlow = nbuf = nhub = nblock = nprog = goodprogs = later = nparcel = nsent = loaded_ = 0; aerial = AERIAL; scene_gpu_bytes = 0; scene_corners = 0;
    while (nprog < STAGE) program();
    for (i = 0; i < NRIM; i++) glGenBuffers(RIMS * 4, rims[i].buf);
    glGenBuffers(sizeof buf / sizeof *buf, buf); glPixelStorei(GL_UNPACK_ALIGNMENT, 1); scene_behind_new();
    shapes(s); if (!pictures()) oom = 1;
    if (oom) { for (i = 0; i < NSHAPE; i++) free(s[i].v); snprintf(err, errlen, "out of memory (shapes)"); return 0; }
    for (i = 0; i < NSHAPE; i++) vS[i] = list(&s[i], &cS[i]);
    memset(q, 0, sizeof q); for (i = 0; i < 4; i++) { q[i].p[0] = q[i].u[0] = un[i][0]; q[i].p[1] = q[i].u[1] = un[i][1]; } vUnit = vbo(GL_ARRAY_BUFFER, q, 4 * sizeof(Vtx));
    while (glGetError()) ;
    glGenTextures(1, &tFont); glBindTexture(GL_TEXTURE_2D, tFont); glTexImage2D(GL_TEXTURE_2D, 0, GL_LUMINANCE, FONT_W, FONT_H, 0, GL_LUMINANCE, GL_UNSIGNED_BYTE, font_px); scene_gpu_bytes += FONT_W * FONT_H;
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    qr_picture();
    if ((i = glGetError())) { snprintf(err, errlen, "the graphics chip is out of memory (0x%x)", i); return 0; }
    stage_buf = nbuf; stage_block = nblock; stage_bytes = scene_gpu_bytes; stage_corners = scene_corners;
    later = 1; TELL(stage_up, 1); return 1;
}
/* The fin on the roof: where the middle of the car is higher than what is beside it. The body has no name for it. */
static V3 fin(const Mesh *m) {
    float top[56], side[56], best = .02f, x[56]; int i, k; V3 r = AERIAL;
    for (i = 0; i < 56; i++) top[i] = side[i] = -9;
    for (i = 0; i < m->nv; i++) { const float *p = m->v[i].p; float z = fabsf(p[2] + .347f); k = (int)floorf((p[0] - .6f) / .04f); if (k < 0 || k > 55 || p[1] < 1.8f) continue;
        if (z < .05f && p[1] > top[k]) { top[k] = p[1]; x[k] = p[0]; }
        if (z > .12f && z < .45f && p[1] > side[k]) side[k] = p[1]; }
    for (k = 0; k < 56; k++) { float s = side[k]; for (i = 1; s < 0 && i < 8; i++) { if (k >= i) s = side[k - i]; if (s < 0 && k + i < 56) s = side[k + i]; }
        if (s > 0 && top[k] - s > best) { best = top[k] - s; r.x = x[k] - .085f; r.y = top[k] + .016f; } }
    return r;
}
/* The lamps in pieces small enough for a picture along them: how far each point is from the lamp's inner end and its lower edge, 0 to 1. */
enum { STEPS = 48 };
static int lamp_piece(const Sub *u) { return strstr(u->part, "Frontl") ? 0 : strstr(u->part, "Rearl") ? 2 : -1; }
static void lampgeo(const Car *c) {
    int i, j, k, g, q, x, side, pass; memset(lamp, 0, sizeof lamp);
    for (i = 0; i < c->nm; i++) for (j = 0; j < c->m[i].nsub; j++) { const Mesh *m = &c->m[i]; const Sub *u = &m->sub[j]; int kind = lamp_piece(u); if (kind < 0) continue;
        for (side = 0; side < 2; side++) { float in[3] = { 0, 0, 9 }, out[3] = { 0, 0, -9 }, lo[STEPS + 1], hi[STEPS + 1], dx, dz, l, ma = -9, mi = 9, s1 = side ? -1 : 1; List o = { 0 }; V3 mid = v3(0, 0, 0); g = kind + side; if (lamp[g].count) continue;
#define P(e) (m->v[m->ix[e]].p)
#define Z(p) (((p)[2] - CZ) * s1)
            for (k = 0; k <= STEPS; k++) { lo[k] = 9; hi[k] = -9; }
            for (k = u->first; k < u->first + u->count; k++) { const float *p = P(k); float z = Z(p); if (z < 0) continue; if (z < in[2]) { in[0] = p[0]; in[2] = z; } if (z > out[2]) { out[0] = p[0]; out[2] = z; } }
            dx = out[0] - in[0]; dz = out[2] - in[2]; l = sqrtf(dx * dx + dz * dz); if (!(l > .05f)) continue;
            dx /= l; dz /= l;
            for (k = u->first; k < u->first + u->count; k++) { const float *p = P(k); float z = Z(p), s; if (z < 0) continue; s = (p[0] - in[0]) * dx + (z - in[2]) * dz; ma = fmaxf(ma, s); mi = fminf(mi, s); }
            in[0] += dx * mi; in[2] += dz * mi; l = ma - mi;
            for (pass = 0; pass < 2; pass++) for (k = u->first; k + 2 < u->first + u->count; k += 3) { const float *A = P(k), *B = P(k + 1), *C = P(k + 2); float longest = 0; int n = 8, a, b, t;
                if (Z(A) + Z(B) + Z(C) < 0) continue;
                for (x = 0; x < 3; x++) { const float *p = P(k + x), *r = P(k + (x + 1) % 3); longest = fmaxf(longest, sqrtf((p[0] - r[0]) * (p[0] - r[0]) + (p[1] - r[1]) * (p[1] - r[1]) + (p[2] - r[2]) * (p[2] - r[2]))); }
                if (pass) { n = (int)ceilf(longest / .05f); n = n < 1 ? 1 : n > 4 ? 4 : n; }      /* the first time round only the edges are looked for */
                for (a = 0; a < n; a++) for (b = 0; b < n - a; b++) for (t = 0; t < (b < n - 1 - a ? 2 : 1); t++) for (q = 0; q < 3; q++) {
                    static const int X[2][3] = { { 0, 1, 0 }, { 1, 1, 0 } }, Y[2][3] = { { 0, 0, 1 }, { 0, 1, 1 } }; float e[3], s, f, y0, y1; int h, w; Vtx v;
                    for (x = 0; x < 3; x++) e[x] = A[x] + (B[x] - A[x]) * (a + X[t][q]) / n + (C[x] - A[x]) * (b + Y[t][q]) / n;
                    s = cl(((e[0] - in[0]) * dx + (Z(e) - in[2]) * dz) / l); h = (int)(s * STEPS);
                    if (!pass) { for (x = h - 1; x <= h + 1; x++) if (x >= 0 && x <= STEPS) { lo[x] = fminf(lo[x], e[1]); hi[x] = fmaxf(hi[x], e[1]); } continue; }
                    f = s * STEPS - h; w = h < STEPS ? h + 1 : h; y0 = lo[h] + (lo[w] - lo[h]) * f; y1 = hi[h] + (hi[w] - hi[h]) * f;
                    memset(&v, 0, sizeof v); memcpy(v.p, e, 12); v.n[1] = 127; v.u[0] = s; v.u[1] = (e[1] - y0) / (y1 - y0 + 1e-4f); pushv(&o, &v); mid.x += e[0]; mid.y += e[1]; mid.z += e[2]; } }
            if (o.n) { lampm[g] = v3(mid.x / o.n, mid.y / o.n, mid.z / o.n); lamp[g].count = weld(o.v, NULL, o.n, 0, &lamp[g].vb, &lamp[g].ib); }
            free(o.v); } }
#undef Z
    /* The third brake light: at the upper edge of the rear window, in the middle. */
    third = v3(0, -9, CZ);
    for (i = 0; i < c->nm; i++) for (j = 0; j < c->m[i].nsub; j++) { const Mesh *m = &c->m[i]; const Sub *u = &m->sub[j]; if (!strstr(u->part, "Scheib")) continue;
        for (k = u->first; k + 2 < u->first + u->count; k += 3) { V3 A[3], n; for (x = 0; x < 3; x++) A[x] = v3(P(k + x)[0], P(k + x)[1], P(k + x)[2]);
            n = norm(cross(sub(A[1], A[0]), sub(A[2], A[0]))); if (fabsf(n.x) < .2f || fabsf(n.z) > .6f) continue;
            for (x = 0; x < 3; x++) if (A[x].x > 1.2f && fabsf(A[x].z - CZ) < .35f && A[x].y > third.y + .001f) third = A[x]; } }
    /* The mirrors: what stands out farthest beside the front windows. */
    for (g = 0; g < 2; g++) { float far = 0; V3 a = v3(0, 0, 0); int n = 0; for (q = 0; q < 2; q++) for (i = 0; i < c->nm; i++) for (j = 0; j < c->m[i].nsub; j++) { const Mesh *m = &c->m[i]; const Sub *u = &m->sub[j]; if (strcmp(u->part, "Body")) continue;
            for (k = u->first; k < u->first + u->count; k++) { const float *p = P(k); float z = (p[2] - CZ) * (g ? -1 : 1); if (p[1] < 1.2f || p[1] > 1.75f || p[0] < -1.7f || p[0] > -.2f) continue; if (!q) far = fmaxf(far, z); else if (z > far - .10f) { if (!n || p[0] < a.x) a.x = p[0]; a.y += p[1]; n++; } } }
        mirr[g] = v3(a.x, n ? a.y / n : 0, CZ + (g ? -1 : 1) * (far - .05f)); }
#undef P
}
/* The car's shapes, ready for the chip. No graphics call in here: it runs in the second thread. */
static int prepare(const Car *c, char *err, int errlen) {
    int i, j, k, bi = -1, bj = 0, inside = 0; memset(lampat, 0, sizeof lampat); memset(lampn, 0, sizeof lampn); List body = { 0 }, bon = { 0 }, badge = { 0 }, block = { 0 }, e[NENG]; unsigned char *is; uint16_t *rest; memset(e, 0, sizeof e);
    for (i = 0; i < c->nm; i++) for (j = 0; j < c->m[i].nsub; j++) { const Sub *u = &c->m[i].sub[j]; if (!strcmp(u->part, "Body") && strstr(u->mat, "Paint") && (bi < 0 || u->count > c->m[bi].sub[bj].count)) { bi = i; bj = j; } }
    for (i = 0; i < c->nm && !ASK(quit_); i++) {
        const Mesh *m = &c->m[i]; int wheel = 0;
        if (m->nsub && strstr(m->sub[0].part, "Wheel") && nhub < 7) { V3 lo = v3(1e9f, 1e9f, 1e9f), hi = v3(-1e9f, -1e9f, -1e9f);
            for (k = 0; k < m->nv; k++) { const float *p = m->v[k].p; if (p[0] < lo.x) lo.x = p[0]; if (p[0] > hi.x) hi.x = p[0]; if (p[1] < lo.y) lo.y = p[1]; if (p[1] > hi.y) hi.y = p[1]; }
            hub[++nhub] = v3((lo.x + hi.x) / 2, (lo.y + hi.y) / 2, 0); wheel = nhub; hubz[nhub] = m->v[0].p[2]; }
        for (j = 0; j < m->nsub && nit < 38; j++) {
            const Sub *u = &m->sub[j]; Item *o = &it[nit];
            memset(o, 0, sizeof *o); material(o, u->part, u->mat); o->wheel = wheel; o->axle = !wheel && strstr(u->mat, "Brake"); o->fade = strstr(u->part, "Body") || strstr(u->part, "Rearl") || strstr(u->part, "Frontl") || strstr(u->part, "Scheib"); nit++;
            k = strstr(u->part, "Frontl") ? 0 : strstr(u->part, "Rearl") ? 2 : -1;
            if (k >= 0 && !o->paint) { int e_, g = k; for (e_ = u->first; e_ < u->first + u->count; e_++) { const float *p = m->v[m->ix[e_]].p; k = g + (p[2] < CZ); lampat[k].x += p[0]; lampat[k].y += p[1]; lampat[k].z += p[2]; lampn[k]++; } }
            is = NULL; rest = NULL;
            if (o->paint && (!(is = malloc(u->count / 3 + 1)) || !rings(m, u, is))) { free(is); is = NULL; }
            if (is) for (k = 0; k + 2 < u->count; k += 3) if (is[k / 3]) { int q; for (q = 0; q < 3; q++) pushv(is[k / 3] == 1 ? &badge : &block, &m->v[m->ix[u->first + k + q]]); }
            if (i == bi && j == bj) {   /* the painted body: split in body and bonnet */
                for (k = u->first; k + 2 < u->first + u->count; k += 3) if (!is || !is[(k - u->first) / 3]) { const Vtx *t[3]; t[0] = &m->v[m->ix[k]]; t[1] = &m->v[m->ix[k + 1]]; t[2] = &m->v[m->ix[k + 2]]; cut(t, &body, &bon); }
                o->count = -1; free(is); continue;
            }
            if (is) {                   /* a painted part with the rings in it: what is left of it */
                int n = 0; if ((rest = malloc(u->count * sizeof *rest))) for (k = 0; k + 2 < u->count; k += 3) if (!is[k / 3]) { memcpy(rest + n, m->ix + u->first + k, 3 * sizeof *rest); n += 3; }
                free(is); if (!rest) { oom = 1; continue; }
                if (!n) { free(rest); nit--; continue; }
                o->count = weld(m->v, rest, n, 0, &o->vb, &o->ib); lower(o, m->v, rest, n, .05f, 0); free(rest); continue; }
            /* The file has most corners two or three times. */
            o->count = weld(m->v, m->ix + u->first, u->count, 0, &o->vb, &o->ib);
            /* In the floor: no inside, brakes, grille or pipes, nobody can tell. */
            if (!strstr(u->part, "Interieur") && !strstr(u->mat, "Brake") && !strstr(u->mat, "Grill") && !strstr(u->mat, "Exhaust")) { lower(o, m->v, m->ix + u->first, u->count, .05f, 0); }
            if (strstr(u->part, "Interieur") && u->count > inside) { inside = u->count; seat = *o; seat.first = 0; seat.count = weld(m->v, m->ix + u->first, u->count, .03f, &seat.vb, &seat.ib); }
            if (strstr(u->part, "Interieur")) o->fade = 3;
        }
    }
    if (bi >= 0) found = fin(&c->m[bi]);
    if (badge.n && !oom) { Item *o = &it[nit++]; memset(o, 0, sizeof *o); material(o, "Body", "Chrome"); o->fade = 1; o->count = weld(badge.v, NULL, badge.n, 0, &o->vb, &o->ib); lower(o, badge.v, NULL, badge.n, .05f, 0); }
    if (block.n && !oom) { Item *o = &it[nit++]; memset(o, 0, sizeof *o); material(o, "Body", "Chrome"); o->col[0] = .02f; o->col[1] = .021f; o->col[2] = .023f; o->k[1] = .15f; o->fade = 1; o->count = weld(block.v, NULL, block.n, 0, &o->vb, &o->ib); }
    free(badge.v); free(block.v);
    if (!oom && !ASK(quit_)) lampgeo(c);
    if (!ASK(quit_)) engine(e);
    if (oom || ASK(quit_)) { free(body.v); free(bon.v); for (i = 0; i < NENG; i++) free(e[i].v); snprintf(err, errlen, "out of memory (shapes)"); return 0; }
    for (i = 0; i < nit; i++) if (it[i].count == -1) { it[i].count = body.n; lower(&it[i], body.v, NULL, body.n, .05f, 0); it[i].count = weld(body.v, NULL, body.n, 0, &it[i].vb, &it[i].ib); lower(&it[i], bon.v, NULL, bon.n, .05f, 1); }
    cBon = weld(bon.v, NULL, bon.n, 0, &vBon, &iBon); free(body.v); free(bon.v); memset(&body, 0, sizeof body); memset(&bon, 0, sizeof bon);
    if (oom) { for (i = 0; i < NENG; i++) free(e[i].v); snprintf(err, errlen, "out of memory (shapes)"); return 0; }
    for (i = 0; i < NENG; i++) vEng[i] = list(&e[i], &cEng[i]);
    if (oom) { snprintf(err, errlen, "out of memory (shapes)"); return 0; }
    return 1;
}
static void send(long most) {
    while (nsent < ASK(nparcel) && most > 0) { int i = nsent++; glBindBuffer(parcel[i].t, parcel[i].b); glBufferData(parcel[i].t, parcel[i].n, parcel[i].d, GL_STATIC_DRAW); most -= parcel[i].n; free(parcel[i].d); parcel[i].d = NULL; }
}
/* all shapes are there: the car's picture is the last */
static int finish(const Car *c, char *err, int errlen) {
    int i; if (!pCar.p) { snprintf(err, errlen, "the car's shader was refused"); return 0; }
    while (glGetError()) ;
    glGenTextures(1, &tCar); glBindTexture(GL_TEXTURE_2D, tCar); glCompressedTexImage2D(GL_TEXTURE_2D, 0, GL_ETC1_RGB8_OES, c->tw, c->th, 0, c->tbytes, c->etc1); scene_gpu_bytes += c->tbytes;
    if ((i = glGetError())) { snprintf(err, errlen, "the car's picture was refused (0x%x)", i); return 0; }
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    if (fabsf(found.x - aerial.x) > .03f || fabsf(found.y - aerial.y) > .03f) {     /* not the Allroad's: the lines to the globe start there too */
        List l = { 0 }; aerial = found; arcs(&l); if (l.n == cS[ARCS]) { glBindBuffer(GL_ARRAY_BUFFER, vS[ARCS]); glBufferData(GL_ARRAY_BUFFER, (long)l.n * sizeof(Vtx), l.v, GL_STATIC_DRAW); } free(l.v); }
    loaded_ = 1; return 1;
}
int scene_init(Car *c, char *err, int errlen) {
    if (!scene_stage(err, errlen)) return 0;
    while (nprog < NPROG) program();
    if (!prepare(c, err, errlen)) return 0;
    send(1L << 30); return finish(c, err, errlen);
}
/* The unit's coding names its car with two numbers: 571 sedan, 572 Avant, 573 A7; and 0 plain, 4 allroad, 5 S, 6 RS. */
#define GEO(n) "/Scenes/" n "_Geometry/"
#define PIC(n) "/Resource Files/Images/Texture_Car/Atlas_" n
static const Which W[] = {
        { 572, 4, GEO("AU572_Allroad_PA"),   PIC("A6_PA_Allroad_1024.png"),       "V6 TDI", "a6allroad" },
        { 571, 0, GEO("AU571_A6_PA"),        PIC("A6_PA_x1024.png"),              "", "a6" },
        { 571, 5, GEO("AU571_S_PA"),         PIC("S6_PA_x1024.png"),              "V8 TFSI", "s6" },
        { 572, 0, GEO("AU572_Avant_PA"),     PIC("A6_PA_Avant_x1024.png"),        "", "a6avant" },
        { 572, 5, GEO("AU572_S_PA"),         PIC("S6_PA_Avant_x1024.png"),        "V8 TFSI", "s6avant" },
        { 572, 6, GEO("AU572_RS6_Avant_PA"), PIC("RS6_PA_Avant_16bit_1K.png"),    "V8 TFSI", "rs6avant" },
        { 573, 0, GEO("AU573_A7_PA"),        PIC("A7_x1024.png"),                 "", "a7" },
        { 573, 5, GEO("AU573_S7_PA"),        PIC("S7_x1024.jpg"),                 "V8 TFSI", "s7" },
        { 573, 6, GEO("AU573_RS7_PA"),       PIC("RS7_x1024.jpg"),                "V8 TFSI", "rs7" } };
enum { NWHICH = sizeof W / sizeof *W };
const Which *scene_which(int type, int line) {
    int i, n = NWHICH;
    for (i = 0; i < n; i++) if (W[i].type == type && W[i].line == line) return &W[i];
    for (i = 0; i < n; i++) if (W[i].type == type && !W[i].line) return &W[i];      /* a line we do not know */
    return W;
}
const Which *scene_named(const char *name) { int i; for (i = 0; i < NWHICH; i++) if (!strcmp(name, W[i].name)) return &W[i]; return NULL; }
/* The four designs, each from one of the cars that have it. */
static const struct { const char *name, *from; } RIM[NRIM] = { { "a6", "a6allroad" }, { "s6", "s6" }, { "rs6", "rs6avant" }, { "rs7", "rs7" } };
static int rim_named(const char *name) { int i; for (i = 0; i < NRIM; i++) if (!strcmp(name, RIM[i].name)) return i; return -1; }
static int rim_of(const Which *w) { return w->line == 6 ? w->type == 573 ? 3 : 2 : w->line == 5 || w->type == 573; }
/* In the second thread: one set, ready for the chip. */
static void rims_read(const char *file, int d) {
    Rims *r = &rims[d]; const Which *w = scene_named(RIM[d].from); Car c; int i, j, k, x; double t = clock_();
    if (!kzb_load_only(file, w->scene, w->atlas, "Wheel", &c, r->why, sizeof r->why)) { TELL(r->state, -1); return; }
    oom = 0; into = r; r->nhub = r->n = r->nlow = r->nbuf = 0;
    for (i = 0; i < c.nm && r->nhub < 7 && !ASK(quit_); i++) { const Mesh *m = &c.m[i]; float *lo = r->lo[++r->nhub], *hi = r->hi[r->nhub];
        for (x = 0; x < 3; x++) { lo[x] = 1e9f; hi[x] = -1e9f; for (k = 0; k < m->nv; k++) { if (m->v[k].p[x] < lo[x]) lo[x] = m->v[k].p[x]; if (m->v[k].p[x] > hi[x]) hi[x] = m->v[k].p[x]; } }
        r->hub[r->nhub] = v3((lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2, 0);
        for (j = 0; j < m->nsub; j++) { const Sub *u = &m->sub[j]; Item *o = &r->it[r->n], *l = &r->low[r->nlow]; if (r->n >= RIMS) { oom = 1; break; }
            memset(o, 0, sizeof *o); material(o, u->part, u->mat); o->wheel = r->nhub; o->count = weld(m->v, m->ix + u->first, u->count, 0, &o->vb, &o->ib); r->n++;
            if (!strstr(u->mat, "Brake")) { *l = *o; l->count = weld(m->v, m->ix + u->first, u->count, .05f, &l->vb, &l->ib); r->nlow++; } } }
    into = NULL; r->px = c.etc1; r->tw = c.tw; r->th = c.th; r->tbytes = c.tbytes; c.etc1 = NULL; kzb_free(&c); r->took = clock_() - t;
    if (oom || !r->n) { for (i = 0; i < r->nbuf; i++) { free(r->part[i].d); r->part[i].d = NULL; } free(r->px); r->px = NULL; r->nbuf = 0; oom = 0; snprintf(r->why, sizeof r->why, "out of memory"); TELL(r->state, -1); return; }
    TELL(r->state, 1); }
static int load_rim, load_rims;             /* a set that comes with the car; and those that are read by themselves, a bit for each */
static void *reader(void *file) {
    load_rc = 5;
    if (kzb_load(file, load_which->scene, load_which->atlas, &load_car, load_err, sizeof load_err)) {
        load_t1 = clock_(); load_rc = 7; while (!ASK(stage_up) && !ASK(quit_)) usleep(3000);
        if (!ASK(quit_) && prepare(&load_car, load_err, sizeof load_err)) load_rc = 0;
        load_t2 = clock_(); if (!load_rc && load_rim >= 0 && !ASK(quit_)) rims_read(file, load_rim); }
    TELL(load_done, 1); return NULL;
}
static void *rims_reader(void *file) {
    int i; for (i = 0; i < NRIM && !ASK(quit_); i++) if (load_rims >> i & 1) rims_read(file, i);
    TELL(load_done, 1); return NULL; }
static int thread(void *(*what)(void *), const char *file) {
    int ok; pthread_attr_t a; pthread_attr_init(&a); pthread_attr_setstacksize(&a, 512 * 1024);      /* the unit gives a thread little */
    ok = !pthread_create(&load_th, &a, what, (void *)file); pthread_attr_destroy(&a); return ok; }
int scene_read(const char *file, const Which *which) {
    load_which = which; own_ = rim_of(which); load_rim = rim_ >= 0 && rim_ != own_ && !rims[rim_].state ? rim_ : -1;
    memset(&load_car, 0, sizeof load_car); load_done = stage_up = quit_ = 0; load_t0 = clock_(); load_from = time(NULL);
    return threaded = thread(reader, file);
}
void scene_behind_new(void);
/* Another car in the place of one that is there. The stage stays, above all the shaders, which take the unit seconds. */
int scene_next(const char *file, const Which *which) {
    int n = (int)(sizeof buf / sizeof *buf) - stage_buf; if (!loaded_ || threaded) return 0;
    loaded_ = 0; nit = nlow = nhub = nparcel = nsent = cBon = 0; memset(cEng, 0, sizeof cEng); memset(&seat, 0, sizeof seat); memset(lampn, 0, sizeof lampn); memset(lamp, 0, sizeof lamp);
    glDeleteBuffers(n, buf + stage_buf); glGenBuffers(n, buf + stage_buf); glDeleteTextures(1, &tCar); tCar = 0; scene_behind_new();
    nbuf = stage_buf; nblock = stage_block; scene_gpu_bytes = stage_bytes; scene_corners = stage_corners;
    if (!scene_read(file, which)) return 0;
    TELL(stage_up, 1); return 1;
}
/* The wheels that are to be seen: until those that are wanted are there, the ones before. */
static void wear(void) {
    const Rims *r = NULL; int s = rim_ < 0 || rim_ == own_ ? -1 : ASK(rims[rim_].state); if (!s || s == 1) return;
    if (s == 2) r = &rims[rim_];
    if (r != worn_) { worn_ = r; scene_behind_new(); } }
/* What the second thread has made of them goes to the chip, a little at a time. 1: there was something. */
static int rims_send(void) {
    int d; for (d = 0; d < NRIM; d++) if (ASK(rims[d].state) == 1) { Rims *r = &rims[d]; long most = 150000, all = r->tbytes; int i;
        if (r->sent < r->nbuf) { while (r->sent < r->nbuf && most > 0) { i = r->sent++; glBindBuffer(r->part[i].t, r->buf[i]); glBufferData(r->part[i].t, r->part[i].n, r->part[i].d, GL_STATIC_DRAW); most -= r->part[i].n; free(r->part[i].d); r->part[i].d = NULL; } return 1; }
        while (glGetError()) ;
        glGenTextures(1, &r->tex); glBindTexture(GL_TEXTURE_2D, r->tex); glCompressedTexImage2D(GL_TEXTURE_2D, 0, GL_ETC1_RGB8_OES, r->tw, r->th, 0, r->tbytes, r->px); free(r->px); r->px = NULL;
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        if (glGetError()) { r->state = -1; printf("the wheels %s: the graphics chip has no room for them\n", RIM[d].name); return 1; }
        for (i = 0; i < r->nbuf; i++) all += r->part[i].n;
        r->state = 2; printf("the wheels %s: read in %.2f s, %.1f MB\n", RIM[d].name, r->took, all / 1048576.); fflush(stdout); return 1; }
    return 0; }
int scene_wheels(const char *name) { int d = rim_named(name), ok = d >= 0 || !strcmp(name, "auto"); rim_ = d; wear(); return ok; }
int scene_wheels_there(const char *name) { int d = rim_named(name), s = d < 0 || d == own_ ? 2 : ASK(rims[d].state); return s == 2 ? 1 : s < 0 ? -1 : 0; }
int scene_busy(void) { return threaded != 0; }
static void mini(int d);
int scene_wheels_more(const char *file, int page) {
    int i; if (!loaded_ || threaded == 1) return 0;
    if (threaded && ASK(load_done)) { pthread_join(load_th, NULL); threaded = 0; for (i = 0; i < NRIM; i++) if (load_rims >> i & 1 && ASK(rims[i].state) < 0) printf("the wheels %s could not be read: %s\n", RIM[i].name, rims[i].why); }
    if (rims_send()) return 0;
    wear(); if (threaded) return 0;
    for (load_rims = i = 0; i < NRIM; i++) if (!rims[i].state && i != own_ && (page > 1 || i == rim_)) load_rims |= 1 << i;
    if (load_rims) {
        load_done = quit_ = 0; if (thread(rims_reader, file)) threaded = 2; else for (i = 0; i < NRIM; i++) if (load_rims >> i & 1) rims[i].state = -1;
        return 0; }
    if (page) for (i = 0; i < NRIM; i++) if (!tMini[i] && (i == own_ || rims[i].state == 2)) { mini(i); return 0; }
    return 1; }
int scene_more(char *err, int errlen) {
    int done = ASK(load_done);
    if (nsent < ASK(nparcel)) { send(150000); return 0; }
    if (nprog < NPROG) { program(); return 0; }
    if (!done) { if (time(NULL) - load_from < 40) return 0; snprintf(err, errlen, "reading the car takes too long"); return -5; }
    if (!load_rc && rims_send()) return 0;
    pthread_join(load_th, NULL); threaded = 0; wear(); if (load_rim >= 0 && rims[load_rim].state < 0) printf("the wheels %s could not be read: %s\n", RIM[load_rim].name, rims[load_rim].why);
    if (load_rc) { snprintf(err, errlen, "%s", load_err); if (load_rc != 5) kzb_free(&load_car); return -load_rc; }
    done = finish(&load_car, err, errlen); kzb_free(&load_car); if (!done) return -7;
    printf("car read in %.2f s, prepared in %.2f s, all there after %.2f s\n%.1f MB on the graphics chip, %d corners\n", load_t1 - load_t0, load_t2 - load_t1, clock_() - load_t0, scene_gpu_bytes / 1048576., scene_corners); return 1;
}
static void station_free(void);
void scene_free(void) {
#define DROP(x) do { if (x.p) glDeleteProgram(x.p); memset(&x, 0, sizeof x); } while (0)
    int d, i; if (threaded) { TELL(quit_, 1); pthread_join(load_th, NULL); if (threaded == 1 && load_rc != 5) kzb_free(&load_car); threaded = 0; }
    for (d = 0; d < NRIM; d++) { Rims *r = &rims[d]; for (i = 0; i < r->nbuf; i++) free(r->part[i].d);
        free(r->px); if (r->buf[0]) glDeleteBuffers(RIMS * 4, r->buf); if (r->tex) glDeleteTextures(1, &r->tex); if (tMini[d]) glDeleteTextures(1, &tMini[d]); tMini[d] = 0; memset(r, 0, sizeof *r); }
    worn_ = NULL; own_ = -1;
    for (; nsent < nparcel; nsent++) free(parcel[nsent].d);
    if (buf[0]) { glDeleteBuffers(sizeof buf / sizeof *buf, buf); memset(buf, 0, sizeof buf); }
    if (tCar) glDeleteTextures(1, &tCar);
    if (tFont) glDeleteTextures(1, &tFont);
    if (tQr) glDeleteTextures(1, &tQr);
    if (tShade) glDeleteTextures(1, &tShade);
    if (tWhite) glDeleteTextures(1, &tWhite);
    if (tFloor) glDeleteTextures(1, &tFloor);
    if (tLamps) glDeleteTextures(1, &tLamps);
    if (tHall) glDeleteTextures(1, &tHall);
    station_free(); DROP(pCar); DROP(pFast); DROP(pDay); DROP(pLow); DROP(pBeam); DROP(pGlow); DROP(pBack); DROP(pFloor); DROP(pText); DROP(pCol); DROP(pTint); DROP(pDisc); DROP(pRoute); DROP(pMap); DROP(pStill); DROP(pBake); DROP(pLay); DROP(pHall); DROP(pLamp);
    nbuf = nit = nlow = nparcel = nsent = later = loaded_ = stage_up = 0; memset(&seat, 0, sizeof seat); memset(lamp, 0, sizeof lamp); tCar = tFont = tWhite = tFloor = tLamps = tHall = tQr = tShade = 0; shaded_ = 0;
}

/* ---------- a frame ---------- */
static void attribs(GLuint vb) { glBindBuffer(GL_ARRAY_BUFFER, vb); glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 24, (void *)0); glVertexAttribPointer(1, 3, GL_BYTE, GL_TRUE, 24, (void *)12); glVertexAttribPointer(2, 2, GL_FLOAT, GL_FALSE, 24, (void *)16); }
static M4 bonnet(M4 M, float op) { return mul(M, mul(move(-1.45f, 1.47f, 0), mul(rotZ(-op * .98f), move(1.45f, -1.47f, 0)))); }
static M4 ride_; static float bump[8];  /* the body over its wheels, and how high the ground is under each of them */
static M4 part_(M4 M, int wheel, int axle, float angle) {
    V3 q = hub[wheel]; if (axle) return M; if (!wheel) return mul(M, ride_);
    return mul(M, mul(move(q.x, q.y + bump[wheel], 0), mul(rotZ(angle), move(-q.x, -q.y, 0)))); }
static Prog *cur;                       /* the car's program in use */
static struct { M4 vp; float eye[3], lp[3], lc[3], rim[3], move; } now_;       /* what both of the car's programs are told */
static Prog *plain_; static int hall_;
static void told(Prog *q) {
    cur = q; view_ = now_.vp; glUseProgram(q->p); glUniformMatrix4fv(q->vp, 1, GL_FALSE, now_.vp.m); glUniform3fv(q->eye, 1, now_.eye); glUniform3fv(q->rim, 1, now_.rim); glUniform1i(q->tex, 0); glUniform3fv(q->lp, 1, now_.lp); glUniform3fv(q->lc, 1, now_.lc); glUniform1i(q->lamps, 1); glBindTexture(GL_TEXTURE_2D, tCar); }
/* Paint and windows mirror the hall, the rest of the car does not. To be asked before the matrix is set: it may change the program. */
static void mirror(float much) {
    Prog *q = much > 0 ? &pHall : plain_; if (!hall_) return;
    if (q != cur) told(q);
    if (much > 0) { glUniform1i(q->hall, 2); glUniform2f(q->s, now_.move, much); } }
static void mat(const float *col, const float *k) {
    glUniform4fv(cur->col, 1, col); glUniform4fv(cur->k, 1, k);
    if (cur != &pCar) glBindTexture(GL_TEXTURE_2D, k[2] > .5f ? tCar : tWhite);
}
/* See-through, a dark paint could not be seen at all: it turns towards silver. */
static void painted(float *c, float see) { int i; float u = (1 - see) * .9f; for (i = 0; i < 3; i++) c[i] = PAINTS[paint_].c[i] + (PAINTS[0].c[i] - PAINTS[paint_].c[i]) * u; c[3] = 1; }
/* which: 0 all, 1 all but the driver's side, 2 only those, as faint as far_ says */
static int skipped(float z, int which) { return which && (z > CZ) != (which == 2); }
/* Another car's wheels, in the place of this one's. */
static void shod(int which, const Item *o, int n, M4 M, float angle) {
    const Rims *r = worn_; int i, k; for (i = 0; i < n; i++, o++) { V3 q = r->hub[o->wheel]; float b = 0; M4 h, m; Block all; for (k = 1; k <= nhub; k++) if ((hub[k].x < 0) == (q.x < 0)) b = bump[k]; if (skipped((r->lo[o->wheel][2] + r->hi[o->wheel][2]) / 2, which)) continue;
        h = mul(M, mul(move(q.x, q.y + b, 0), mul(rotZ(angle), move(-q.x, -q.y, 0)))); m = mul(view_, h); memcpy(all.lo, r->lo[o->wheel], 12); memcpy(all.hi, r->hi[o->wheel], 12); if (!o->count || outside(&m, &all)) continue;
        glUniformMatrix4fv(cur->m, 1, GL_FALSE, h.m); attribs(o->vb); { float c[4]; memcpy(c, o->col, 16); if (which == 2) c[3] *= far_; mat(c, o->k); } glBindTexture(GL_TEXTURE_2D, r->tex); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, o->ib); glDrawElements(GL_TRIANGLES, o->count, GL_UNSIGNED_SHORT, (void *)0); }
    glBindTexture(GL_TEXTURE_2D, tCar); }
/* The driver's side while it goes, on the way to the sound. */
static void farwheels(M4 M, float angle) { int i; for (i = 0; i < nit && !worn_; i++) if (it[i].wheel && !skipped(hubz[it[i].wheel], 2)) { M4 h = part_(M, it[i].wheel, 0, angle); float c[4]; memcpy(c, it[i].col, 16); c[3] *= far_; mirror(0); glUniformMatrix4fv(cur->m, 1, GL_FALSE, h.m); attribs(it[i].vb); mat(c, it[i].k); solid(it[i].ib, it[i].count, h); }
    if (worn_) shod(2, worn_->it, worn_->n, M, angle); }
/* pass 0: what always stays solid; 1: what turns see-through for the sound; 2: the glass */
static void sides(int both) { if (both || scene_parts & PART_OLD) glDisable(GL_CULL_FACE); else glEnable(GL_CULL_FACE); }
/* full: the whole inside; hole: the camera sees the body from within, so its back too */
static void car(M4 M, float op, float see, float win, float wheel, int pass, int full, int hole) {
    int i; M4 h; float c[4]; static const float kE[NENG][8] = { { .10f, .11f, .125f, 1, .3f, .55f, 0, 0 }, { .03f, .032f, .036f, 1, 0, .1f, 0, 0 }, { .62f, .65f, .68f, 1, .95f, 1.1f, 0, 0 }, { .75f, .06f, .10f, 1, 0, .6f, 0, .1f }, { .85f, .80f, .62f, 1, 0, .5f, 0, .05f } };
    for (i = 0; i < nit; i++) if (pass == 2 ? it[i].glass : !it[i].glass && it[i].fade % 3 == pass) {
        if (it[i].wheel && (worn_ || (far_ < 1 && skipped(hubz[it[i].wheel], 1)))) continue;
        const Item *o = it[i].fade == 3 && !full && seat.count ? &seat : &it[i];
        sides(pass == 2 ? hole : op > .001f || (pass == 1 && hole));    /* with the bonnet open one sees behind things */
        h = part_(M, it[i].wheel, it[i].axle, wheel); mirror(it[i].paint ? 1 : it[i].glass && it[i].col[3] > .3f ? .8f : 0);
        glUniformMatrix4fv(cur->m, 1, GL_FALSE, h.m); attribs(o->vb); if (it[i].paint) painted(c, see); else memcpy(c, it[i].col, 16); if (it[i].fade == 1) c[3] *= see; if (pass == 2 && c[3] > .3f * see) c[3] *= win; mat(c, it[i].paint ? PAINTS[paint_].k : it[i].k);
        solid(o->ib, o->count, h); }
    if (pass == 1) {
        sides(hole || op > .001f); h = bonnet(mul(M, ride_), op); painted(c, see); c[3] = see;
        mirror(1); glUniformMatrix4fv(cur->m, 1, GL_FALSE, h.m); attribs(vBon); mat(c, PAINTS[paint_].k); solid(iBon, cBon, h); }
    mirror(0); if (pass == 0 && worn_) { sides(op > .001f); shod(far_ < 1, worn_->it, worn_->n, M, wheel); }
    sides(1);
    if (pass == 0 && op > .001f) { glUniformMatrix4fv(cur->m, 1, GL_FALSE, M.m); for (i = 0; i < NENG; i++) if (cEng[i]) { attribs(vEng[i]); mat(kE[i], kE[i] + 4); glDrawArrays(GL_TRIANGLES, 0, cEng[i]); } }
}
static void floorcar(M4 M, float op, float wheel) {
    int i; for (i = 0; i < nlow; i++) { const Item *l = &low[i]; M4 h = l->fade == 2 ? bonnet(mul(M, ride_), op) : part_(M, l->wheel, l->axle, wheel); if (!l->count || (worn_ && l->wheel) || (l->wheel && far_ <= 0 && skipped(hubz[l->wheel], 1))) continue;
        sides(l->fade == 2 && op > .001f);
        glUniformMatrix4fv(cur->m, 1, GL_FALSE, h.m); attribs(l->vb); mat(l->paint ? PAINTS[paint_].c : l->col, l->paint ? PAINTS[paint_].k : l->k); solid(l->ib, l->count, h); }
    sides(1); if (worn_) shod(far_ <= 0, worn_->low, worn_->nlow, M, wheel);
}
static void flat(Prog *p, M4 m, float r, float g, float b, float a) { glUseProgram(p->p); glUniformMatrix4fv(p->m, 1, GL_FALSE, m.m); glUniform4f(p->col, r, g, b, a); }
static M4 rect(float x, float y, float hw, float hh) { M4 r = ident(); r.m[0] = hw / 400; r.m[5] = -hh / 240; r.m[12] = x / 400 - 1; r.m[13] = 1 - y / 240; return r; }
static void unit(void) { attribs(vUnit); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); }
#define MAXCH 96
/* the next letter of a UTF-8 text, as its number in the font */
static int next(const char **p, int bold) {
    const unsigned char *s = (const unsigned char *)*p; int c = *s, n = c < 0xC0 ? 1 : c < 0xE0 ? 2 : c < 0xF0 ? 3 : 4, i;
    if (bold == 2) { ++*p; return 256 + c - 'a'; }
    if (n > 1) { c &= 0x7F >> n; for (i = 1; i < n; i++) { if ((s[i] & 0xC0) != 0x80) { n = i; c = '?'; break; } c = c << 6 | (s[i] & 0x3F); } }
    *p += n;
    if (c < 32 || c == 127 || c > 0x4FF || (c >= 128 && c < 160)) c = '?';
    return c < 128 ? (bold ? 128 : 0) + c : bold ? 1000 + c : '?';
}
static float text(M4 m, const char *s, int bold, float x, float y, int align, float r, float g, float b, float a) {
    static Vtx v[MAXCH * 6]; int n = 0, i, k; float w = 0; const char *p; const int ng = sizeof font_glyph / sizeof *font_glyph; static const int o[6] = { 0, 1, 2, 1, 3, 2 };
/* a letter's place in the font: icons 256 on, the small letters 0 on, the big ones 128 on and, outside English, 1000 on */
    for (p = s; *p;) { i = next(&p, bold); for (k = 0; k < ng; k++) if (font_glyph[k].k == i) w += font_glyph[k].adv; }
    x -= align == 1 ? w / 2 : align == 2 ? w : 0;
    for (p = s; *p && n < MAXCH;) { int key = next(&p, bold); for (i = 0; i < ng; i++) if (font_glyph[i].k == key) { const Glyph *q = &font_glyph[i];
        for (k = 0; k < 6; k++) { Vtx *t = &v[n * 6 + k]; int cx = o[k] & 1, cy = o[k] >> 1; memset(t, 0, sizeof *t); t->p[0] = x + q->l + cx * q->w; t->p[1] = y + q->t + cy * q->h; t->u[0] = (q->x + cx * q->w) / (float)FONT_W; t->u[1] = (q->y + cy * q->h) / (float)FONT_H; }
        x += q->adv; n++; break; } }
    if (!n) return w;
    flat(&pText, m, r, g, b, a); glUniform1i(pText.tex, 0); glBindTexture(GL_TEXTURE_2D, tFont); glBindBuffer(GL_ARRAY_BUFFER, 0);
    glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 24, v[0].p); glVertexAttribPointer(1, 3, GL_BYTE, GL_TRUE, 24, v[0].n); glVertexAttribPointer(2, 2, GL_FLOAT, GL_FALSE, 24, v[0].u);
    glDrawArrays(GL_TRIANGLES, 0, n * 6); return w;
}

/* ---------- the scenes ---------- */
/* colour, where the camera stands and looks (in the car's own measures), its angle, the button's icon */
static struct { float c[3], eye[3], at[3], fov; char icon[2]; } KIND[NKIND] = {
    { { .84f, .87f, .92f }, { -8.6f, 4.6f, 6.f },     { -1.25f, .72f, CZ }, 28, "a" },
    { { .24f, .80f, .51f }, { -1.2f, 2.f, 4.7f },     { .25f, 1.3f, CZ },   22, "b" },
    { { .27f, .59f, 1.f },  { 10.8f, 3.4f, 8.f },     { .9f, 1.95f, CZ },   27, "c" },
    { { .35f, .86f, .67f }, { .85f, 1.70f, CZ },      { -1.08f, 1.36f, CZ }, 37, "d" },
    { { .24f, .47f, 1.f },  { 11.2f, 4.6f, -4.6f },   { -2.4f, .1f, CZ - .5f }, 30, "e" },
    { { 1.f, .18f, .29f },  { 2.6f, 4.6f, -13.2f },   { .165f, .55f, CZ },  25, "f" },
    { { 1.f, .59f, .20f },  { -.7f, 3.05f, -4.3f },   { 2.f, 2.02f, CZ },   27, "g" },
    { { .65f, .37f, 1.f },  { -9.4f, 4.7f, -5.4f },   { -.1f, .28f, CZ },   25, "h" },
    /* Audi drive select */
    { { .95f, .60f, .25f }, { -9.4f, 2.3f, 6.4f },    { -.1f, 1.f, CZ },    28, "m" },
    { { .30f, .80f, .74f }, { -10.2f, 3.3f, -5.8f },  { 0, .85f, CZ },      27, "n" },
    { { .38f, .86f, .40f }, { -5.6f, 3.1f, 11.4f },   { .3f, 1.05f, CZ },   27, "o" },
    { { .40f, .64f, 1.f },  { -8.8f, 4.3f, 7.6f },    { 0, .75f, CZ },      27, "p" },
    { { .84f, .88f, .96f }, { -8.2f, 5.4f, -8.f },    { 0, .6f, CZ },       27, "q" },
    { { 1.f, .20f, .16f },  { 9.8f, 1.9f, 6.2f },     { .1f, .85f, CZ },    27, "r" },
    { { .72f, .45f, 1.f },  { -7.8f, 5.f, 8.6f },     { 0, .95f, CZ },      28, "s" },
    { { .62f, .66f, .72f }, { -8.2f, 1.75f, 2.6f },   { -1.9f, .42f, CZ },  21, "i" } };
static Vtx dyn[4096]; static int nd;    /* what changes with every picture: glows and bars */
static signed char col8(float v) { return (signed char)(cl(v) * 127); }
static void dput(V3 p, const float *c, float a, float u, float w) { Vtx *q; if (nd >= 4096) return; q = &dyn[nd++]; q->p[0] = p.x; q->p[1] = p.y; q->p[2] = p.z; q->n[0] = col8(c[0] * a); q->n[1] = col8(c[1] * a); q->n[2] = col8(c[2] * a); q->n[3] = 0; q->u[0] = u; q->u[1] = w; }
static void dyndraw(Prog *g, M4 m, float a) {
    if (nd) { flat(g, m, 1, 1, 1, a); glBindBuffer(GL_ARRAY_BUFFER, 0); glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 24, dyn[0].p); glVertexAttribPointer(1, 3, GL_BYTE, GL_TRUE, 24, dyn[0].n); glVertexAttribPointer(2, 2, GL_FLOAT, GL_FALSE, 24, dyn[0].u); glDrawArrays(GL_TRIANGLES, 0, nd); }
    nd = 0;
}
static V3 RX, UY;                       /* the camera's right and up */
static void glow(V3 p, float r, const float *c, float a) {
    static const signed char g[6][2] = { { -1, -1 }, { 1, -1 }, { -1, 1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } }; int i;
    for (i = 0; i < 6; i++) { float x = g[i][0] * r, y = g[i][1] * r; dput(v3(p.x + RX.x * x + UY.x * y, p.y + RX.y * x + UY.y * y, p.z + RX.z * x + UY.z * y), c, a, g[i][0], g[i][1]); }
}
static M4 facing(V3 p, float r) { M4 g = ident(); g.m[0] = RX.x * r; g.m[1] = RX.y * r; g.m[2] = RX.z * r; g.m[4] = UY.x * r; g.m[5] = UY.y * r; g.m[6] = UY.z * r; g.m[12] = p.x; g.m[13] = p.y; g.m[14] = p.z; return g; }
static void shape(Prog *g, int k, GLenum how, M4 m, const float *c, float a) { flat(g, m, c[0], c[1], c[2], a); attribs(vS[k]); glDrawArrays(how, 0, cS[k]); }
static void lit(int k, M4 m, float r, float g, float b, float metal, float gloss, float own) { float c[4], q[4]; set4(c, r, g, b, 1); set4(q, metal, gloss, 0, own); glUniformMatrix4fv(cur->m, 1, GL_FALSE, m.m); mat(c, q); attribs(vS[k]); glDrawArrays(GL_TRIANGLES, 0, cS[k]); }
static float frac(float v) { return v - floorf(v); }
static float beat(float t, float f, int p) { float s = sinf(t * f), r = 1; if (s < 0) s = 0; while (p--) r *= s; return r; }
static void bar(float h, float *c) {    /* the equaliser's colour for a height: red, lighter and warmer when high */
    float H = frac(.90f + .17f * (h > 1.1f ? 1.1f : h)) * 6, l = .52f + .10f * (h > 1 ? 1 : h), q = l < .5f ? l * 1.95f : l + .95f - l * .95f, p = 2 * l - q; int i;
    for (i = 0; i < 3; i++) { float x = H + 2 - 2 * i; if (x < 0) x += 6; if (x >= 6) x -= 6; c[i] = x < 1 ? p + (q - p) * x : x < 3 ? q : x < 4 ? p + (q - p) * (4 - x) : p; }
}
static V3 turned(const float *p, float th) { float x = p[0] - .165f, z = p[2] - CZ; return v3(x * cosf(th) + z * sinf(th), p[1], z * cosf(th) - x * sinf(th)); }
static V3 mixv(V3 a, V3 b, float t) { return v3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t); }
static float angle(const Anim *a, float pos) { return (215 - pos * 360 / a->n) * PI / 180; }
static int calm;                 /* behind a screen of the unit: no swaying */
static float size_ = 1, right_, down_;      /* the picture that much larger, about its middle, and so many pixels to the right and down */
static void view(int w, int h) { glViewport((int)floorf((400 - 400 * size_ + right_) * w / 800 + .5f), (int)floorf((240 - 240 * size_ - down_) * h / 480 + .5f), (int)(w * size_ + .5f), (int)(h * size_ + .5f)); }
/* The way to the car's own screen. A smooth line from p to q, leaving with the speed v and arriving with w. */
#define IN .55f                         /* so much of it is outside the car */
static int side = 1;                    /* of the car it goes in and out at */
static V3 curve(V3 p, V3 v, V3 q, V3 w, float u) {
    float s = u * u, c = s * u, P = 2 * c - 3 * s + 1, V = c - 2 * s + u, Q = 3 * s - 2 * c, W = c - s;
    return v3(P * p.x + V * v.x + Q * q.x + W * w.x, P * p.y + V * v.y + Q * q.y + W * w.y, P * p.z + V * v.z + Q * q.z + W * w.z); }
/* On which side of the car the way begins or ends: seen from it once it has turned, or from the scene the menu goes to. */
static float goes(const Anim *a, float th) {
    int i = ((a->target % a->n) + a->n) % a->n, k = a->kind[i]; V3 e = v3(0, 0, -15.2f); if (k == K_PHONE) th = angle(a, a->target); else e = turned(KIND[k].eye, angle(a, i));
    return e.x * sinf(th) + e.z * cosf(th); }
static void camera(const Anim *a, float th, V3 *eye, V3 *look, float *fov) {
    const V3 hp = v3(0, 2.55f, -15.2f), hl = v3(0, .62f, 0); float H = atan2f(hp.x, hp.z), R = 15.2f, tot = 0, nm, A = 0, r = 0, Y = 0, z3 = a->Z[K_PHONE], t = a->t; int i, k; V3 l = hl; *fov = 24;
    for (k = 0; k < NKIND; k++) if (k != K_PHONE) tot += a->Z[k];
    nm = tot > 1 ? 1 / tot : 1;
    for (k = 0; k < NKIND; k++) { float z = a->Z[k] * nm, own = 0, d; V3 p, q; if (k == K_PHONE || z < 1e-4f) continue;
        for (i = 0; i < a->n; i++) if (a->kind[i] == k) own = angle(a, i);      /* where the car stands when this entry is in front */
        if (k == K_PLAIN) own = angle(a, a->plain);     /* there may be several of these */
        p = turned(KIND[k].eye, own); q = turned(KIND[k].at, own);
        if (k == K_RADIO) { float x = aerial.x - 2.3f, y = aerial.y - 2.25f; V3 o = v3(x * cosf(own), y, -x * sinf(own)); p = v3(p.x + o.x, p.y + o.y, p.z + o.z); q = v3(q.x + o.x, q.y + o.y, q.z + o.z); }     /* it looks at this car's fin */ d = atan2f(p.x, p.z) - H; d -= 2 * PI * floorf(d / (2 * PI) + .5f);
        A += z * d; r += z * (sqrtf(p.x * p.x + p.z * p.z) - R); Y += z * (p.y - hp.y); *fov += z * (KIND[k].fov - 24); l.x += (q.x - hl.x) * z; l.y += (q.y - hl.y) * z; l.z += (q.z - hl.z) * z; }
    tot = cl(tot); if (!calm) { float m = 0; for (k = K_OFFROAD; k < K_PLAIN; k++) m += a->Z[k]; m = cl(m); A += tot * .035f * sinf(t * .8f) * (1 - m) + m * .16f * sinf(t * .33f); Y += tot * .1f * sinf(t * .55f) + m * .25f * sinf(t * .21f); }      /* drive select: a slow wander */
    *eye = v3((R + r) * sinf(H + A), hp.y + Y, (R + r) * cosf(H + A));
    if (z3 > 1e-4f) {                   /* in through the window of a front door */
        float c = cosf(th), n = sinf(th), u, x, z, r0, r1, a0, a1, r; V3 b, p, w, d;
        if (z3 < .03f || z3 > .97f) side = goes(a, th) < 0 ? -1 : 1;                        /* at both ends the way is the same on either side */
        w = v3(-.545f, 1.77f, side * 2.6f); p = v3(KIND[K_PHONE].eye[0] - .165f, KIND[K_PHONE].eye[1], 0); d = v3(.92f, -.3f, side * -4.4f);   /* measured from the car's middle */
        if (z3 < IN) {                  /* round the car while it still turns, never over it */
            u = z3 / IN; x = eye->x * c - eye->z * n; z = eye->x * n + eye->z * c; r0 = sqrtf(x * x + z * z); r1 = sqrtf(w.x * w.x + w.z * w.z); a0 = atan2f(z, x); a1 = atan2f(w.z, w.x) - a0; a1 -= 2 * PI * floorf(a1 / (2 * PI) + .5f);
            b = curve(v3(r0, eye->y, 0), v3((r1 - r0) * 1.2f, (w.y - eye->y) * 1.2f, 0), v3(r1, w.y, 0), v3(-4.5f * IN, d.y * IN, 0), u); a0 += a1 * ease(u, 0, .85f);
            x = b.x * cosf(a0); z = b.x * sinf(a0); r = sqrtf(x * x / (4.4f * 4.4f) + z * z / (2.25f * 2.25f)); if (r < 1) { x /= r; z /= r; }
            b = v3(x, b.y, z); }
        else { u = (z3 - IN) / (1 - IN); b = curve(w, v3(d.x * (1 - IN), d.y * (1 - IN), d.z * (1 - IN)), p, v3(2.6f, 0, side * -.1f), u); }     /* past the dash, then back to its place: clear of the seats and the roof */
        b.x += .165f; b.z += CZ;
        { float q[3]; q[0] = b.x; q[1] = b.y; q[2] = b.z; *eye = turned(q, th); }
        l = mixv(l, turned(KIND[K_PHONE].at, th), ease(z3, 0, .6f)); *fov += z3 * (KIND[K_PHONE].fov - 24); if (z3 > .5f && !calm) eye->y += (z3 - .5f) * .03f * sinf(t * .9f); }
    *look = l;
}
#define PAGE_SIDE .7f
static float along(float dx, float dz, float th) { return fabsf(dx * cosf(th) - dz * sinf(th)); }        /* 1: seen from the front or from behind, 0: from the side */
/* Turned by hand: the further round, the more the camera looks at the car's middle; never into the floor, never over the top. */
static void orbit(V3 *eye, V3 *at, float th) {
    float f = (1 - cosf(yaw_)) / 2, r, h, dx, dy, dz, b, b0, top, low, side;
    at->x *= 1 - f; at->z *= 1 - f; dx = eye->x - at->x; dy = eye->y - at->y; dz = eye->z - at->z; h = sqrtf(dx * dx + dz * dz); r = sqrtf(h * h + dy * dy); b0 = atan2f(dy, h); b = b0 + tilt_;
    top = b0 > .85f ? b0 : .85f; low = eye->y < .35f ? b0 : asinf((.35f - at->y) / r); least_ = low - b0; most_ = top - b0; if (yaw_ == 0 && tilt_ == 0) return;
    if (b > top) b = top;
    if (b < low) b = low;
    dx /= h; dz /= h; top = b0 > .35f ? b0 : .35f; h = b > top ? (b - top) / .5f : 0; r *= 1 + .14f * f + .30f * h; at->y -= .30f * f + .55f * h;       /* from the side and from above it takes more room, and the buttons are below */
    if (calm) { side = along(dx, dz, th - yaw_) - along(dx, dz, th); r *= 1 + .16f * f + (side > 0 ? PAGE_SIDE * side : 0); }        /* our page has words beside it */
    *eye = v3(at->x + dx * r * cosf(b), at->y + r * sinf(b), at->z + dz * r * cosf(b));
}
static float nearest(V3 e, float th) {  /* how far the camera is from the car's box: sets where drawing begins */
    float x = e.x * cosf(th) - e.z * sinf(th), z = e.x * sinf(th) + e.z * cosf(th), dx = fabsf(x) - 2.7f, dy = e.y - 1.75f, dz = fabsf(z) - 1.15f;
    if (dx < 0) dx = 0;
    if (dy < 0) dy = 0;
    if (dz < 0) dz = 0;
    dx = sqrtf(dx * dx + dy * dy + dz * dz) * .5f; return dx < .06f ? .06f : dx > 3 ? 3 : dx;
}
static void screen(M4 body, M4 vp, float a, float t) {  /* the car's own screen comes up, with a map on it */
    float way = frac(t * .16429f), x = sinf(way * 2 * PI) * .1214f + sinf(way * 4 * PI + 1) * .05f, g = (sinf((way + .014f) * 2 * PI) * .1214f + sinf((way + .014f) * 4 * PI + 1) * .05f - x) / .014f, half = frac(way * 2); int m = (int)((1 - half) * 30 + .5f) * 10, i; char s[16]; static const float W[3] = { 1, 1, 1 };
    M4 p = mul(body, mul(move(-.985f, 1.13f + .312f * a, CZ), mul(rotY(PI / 2), rotX(-.12f - .35f * (1 - a))))), q; 
    lit(BEZEL, p, .03f, .035f, .04f, 0, .5f, 0); lit(CHROME, p, .85f, .87f, .89f, 1, 1, 0);
    p = mul(p, move(0, .142f, .0085f)); q = mul(vp, mul(p, scale(.2075f, .116f, 1)));
    { static Vtx v[4]; for (i = 0; i < 4; i++) { memset(&v[i], 0, sizeof *v); v[i].p[0] = i & 1 ? 1 : -1; v[i].p[1] = i & 2 ? 1 : -1; v[i].u[0] = i & 1; v[i].u[1] = i & 2 ? 0 : 1; }
        flat(&pMap, q, 1, 1, 1, 1); glUniform4f(pMap.k, way, x, 0, 0); glBindBuffer(GL_ARRAY_BUFFER, 0); glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 24, v[0].p); glVertexAttribPointer(1, 3, GL_BYTE, GL_TRUE, 24, v[0].n); glVertexAttribPointer(2, 2, GL_FLOAT, GL_FALSE, 24, v[0].u); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); }
    q = mul(vp, mul(p, mul(move(-.2075f, .116f, .0006f), scale(.415f / 1000, -.232f / 560, 1)))); m = m < 10 ? 10 : m; glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(0);
    { float c[3] = { .06f, .48f, .31f }; dput(v3(30, 28, 0), c, 1, 0, 0); dput(v3(350, 28, 0), c, 1, 0, 0); dput(v3(350, 158, 0), c, 1, 0, 0); dput(v3(30, 28, 0), c, 1, 0, 0); dput(v3(350, 158, 0), c, 1, 0, 0); dput(v3(30, 158, 0), c, 1, 0, 0); dyndraw(&pTint, q, 1); }
    { M4 r = mul(q, mul(move(500, 392, 0), rotZ(atanf(g)))); static const float P[6][2] = { { 0, -38 }, { 30, 34 }, { 0, 18 }, { 0, -38 }, { 0, 18 }, { -30, 34 } }; for (i = 0; i < 6; i++) dput(v3(P[i][0], P[i][1], 0), W, 1, 0, 0); dyndraw(&pTint, r, 1); }
    snprintf(s, sizeof s, "%d m", m); { float y = (floorf(way * 2) + 1) / 2, b = y + .186f; int right = sinf(b * 2 * PI) * .1214f + sinf(b * 4 * PI + 1) * .05f > sinf(y * 2 * PI) * .1214f + sinf(y * 4 * PI + 1) * .05f;
        text(mul(q, mul(move(48, 136, 0), scale(1.85f, 1.85f, 1))), right ? "k" : "j", 2, 0, 0, 0, 1, 1, 1, 1); text(mul(q, mul(move(150, 113, 0), scale(1.5f, 1.5f, 1))), s, 1, 0, 0, 0, 1, 1, 1, 1); }
    for (i = 0; i < 4; i++) { static const char *k[4] = { "l", "e", "f", "b" }; text(mul(q, mul(move(300 + 120 * i, 549, 0), scale(.9f, .9f, 1))), k[i], 2, 0, 0, 0, 1, 1, 1, 1); }
    glDepthMask(1); glDisable(GL_BLEND);
}
/* Where on the ring an entry's button is. The one chosen is in front with up to three on each side of it, so they can be
 * seen in every scene; only what is left over is behind the car. */
static float place(const Anim *a, int i) {
    float n = a->n, d = i - a->pos, m = (float)((a->n - 1) / 2), g, s; if (m > 3) m = 3;
    d -= n * floorf(d / n + .5f); s = d < 0 ? -1 : 1; d *= s;
#define G(d) (26.f * (d) - (d) * (d) * .8f)
    g = d <= m ? G(d) : G(m) + (180 - G(m)) * (d - m) / (n / 2 - m);
#undef G
    return PI / 2 - s * g * PI / 180;
}
static void tick(M4 px, float X, float Y, float R, float o) {
    float q = 8.5f + R * .1f, x = X + R * .74f, y = Y - R * .74f, s = q * 1.5f / 46;
    flat(&pDisc, rect(x, y, q + 1, q + 1), .95f, .97f, 1, o); glUniform4f(pDisc.k, .05f, .06f, .08f, 1); glUniform3f(pDisc.rim, q, 1.6f, 0); unit();
    text(mul(px, mul(move(x, y + 18 * s, 0), scale(s, s, 1))), "t", 2, 0, 0, 1, .04f, .05f, .07f, o); }
static void button(M4 px, const Anim *a, const Words *txt, int i, float al, const float *C) {
    float A = place(a, i), X = 400 + 348 * cosf(A), Y = RINGY + 74 * sinf(A), dep = (sinf(A) + 1) / 2, d = i - a->pos, u, R, o, s; int k; float f[3], b[3];
    d = fabsf(d - a->n * floorf(d / a->n + .5f)); u = cl(1 - d * 1.5f); R = 21 + dep * 6.5f + u * 16; o = al * (1 - .3f * ease(d, 1, 2) - .3f * ease(d, 2, 3) - .1f * ease(d, 3, 4)); if (o < .01f) return;     /* chosen and next to it 100 %, then 70, 40 */
    for (k = 0; k < 3; k++) { static const float F[3] = { .052f, .06f, .08f }, B[3] = { .59f, .62f, .67f }; f[k] = F[k] + (C[k] * .45f - F[k]) * u; b[k] = B[k] + (C[k] * .65f + .35f - B[k]) * u; }
    if (u > 0) { M4 g = rect(X, Y, R + 36, R + 36); RX = v3(1, 0, 0); UY = v3(0, 1, 0); glow(v3(0, 0, 0), 1, C, 1); glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, g, .85f * u * al); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); }
    flat(&pDisc, rect(X, Y, R + 1, R + 1), f[0], f[1], f[2], o); glUniform4f(pDisc.k, b[0], b[1], b[2], .55f + .45f * u); glUniform3f(pDisc.rim, R, 1.2f + u, 0); unit();
    s = R * 1.16f / 46; text(mul(px, mul(move(X, Y + 23 * s, 0), scale(s, s, 1))), KIND[i + 1 == txt->car ? K_CAR : a->kind[i]].icon, 2, 0, 0, 1, 1, 1, 1, txt->off >> i & 1 ? o * .3f : o);
    if (i + 1 == txt->active) {         /* the mode that is set: a tick at its button, wherever that is */
        tick(px, X, Y, R, al * (o / al > .75f ? 1 : .75f)); }
}
/* A corner key's name with its short bar at the screen's edge. */
static void corner(M4 px, const char *s, int right) {
    static const float C[3] = { .45f, .63f, 1 }; float x = right ? 793 : 7, k = 20 / 34.f; M4 g = rect(x, 402, 16, 24);
    RX = v3(1, 0, 0); UY = v3(0, 1, 0); glow(v3(0, 0, 0), 1, C, 1); glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, g, .7f); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    { int i; static const signed char q[6][2] = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, -1 }, { 1, 1 }, { -1, 1 } }; for (i = 0; i < 6; i++) dput(v3(x + q[i][0] * 2, 402 + q[i][1] * 12, 0), C, 1, 0, 0); dyndraw(&pTint, px, 1); }
    text(mul(px, mul(move(right ? 781 : 20, 409, 0), scale(k, k, 1))), s, 1, 0, 0, right ? 2 : 0, 1, 1, 1, 1);
}
/* Over the lower right key's name: a colour can be chosen there, and which key takes this away (Page.java). */
static void hint(M4 px) {
    static const float LINE[3] = { .45f, .63f, 1 }, FILL[3] = { .075f, .095f, .15f }; const float x = CARD_X0, y = CARD_Y0; float s = 20 / 34.f;
    shape(&pCol, CARD, GL_TRIANGLES, px, LINE, 1); shape(&pCol, INCARD, GL_TRIANGLES, px, FILL, 1);
    text(mul(px, mul(move(x + 48, y + 21, 0), scale(s, s, 1))), "Choose a colour", 1, 0, 0, 0, 1, 1, 1, 1);
    s = 17 / 19.f; text(mul(px, mul(move(x + 48, y + 40, 0), scale(s, s, 1))), "BACK: not now", 0, 0, 0, 0, .71f, .73f, .78f, 1);
    s = 30 / 46.f; text(mul(px, mul(move(x + 25, y + 39, 0), scale(s, s, 1))), "u", 2, 0, 0, 1, .65f, .78f, 1, 1);
}
static void ring(M4 px, int back, const float *C, float al) { flat(&pCol, px, C[0] * .6f + .4f, C[1] * .6f + .4f, C[2] * .6f + .4f, .6f * al); attribs(vS[RING]); glDrawArrays(GL_TRIANGLES, back ? cS[RING] / 2 : 0, cS[RING] / 2); }

/* While the car is being read: a light runs round the place where it will stand. */
static void waiting(M4 vp, const float *C, float t, float al) {
    int i; float W[3]; M4 m = mul(vp, mul(move(0, .01f, 0), mul(scale(2.75f, 1, 2.75f), rotX(-PI / 2)))); for (i = 0; i < 3; i++) W[i] = C[i] * .6f + .4f;
    glBlendFunc(GL_SRC_ALPHA, GL_ONE); shape(&pCol, HOOP, GL_TRIANGLES, m, W, .35f * al);
    for (i = 0; i < 70; i++) { float u = 1 - i / 70.f, g = t * 3.4f - i * .032f; glow(v3(2.64f * cosf(g), .03f, 2.64f * sinf(g)), .05f + .13f * u * u, C, u * u * .8f); }
    glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, vp, al);
}
/* The bar of light behind which it appears. */
static void wave(M4 px, float x, const float *C, float al) {
    int i; float W[3]; for (i = 0; i < 3; i++) W[i] = C[i] * .5f + .5f;
    RX = v3(1, 0, 0); UY = v3(0, 1, 0); for (i = 0; i < 26; i++) { float u = sinf((i + .5f) / 26 * PI); glow(v3(x, 90 + i * 11.f, 0), 15 + 14 * u, W, .30f * u); }
    glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, px, al); flat(&pCol, rect(x, 235, 1.2f, 150), W[0], W[1], W[2], .75f * al); glBlendFunc(GL_SRC_ALPHA, GL_ONE); unit();
}
/* what comes out of the aerial */
/* The light the waves come from. Behind a list (calm) it only swells, once in six seconds: a pulse there draws the eye. */
static float pulse(float t, float mid, float by, float f) { return calm ? mid + by / 3 * sinf(t * 3) : mid + by * sinf(t * f); }
static void waves(M4 body, M4 vp, float t, float e) {
    const float *c = KIND[K_RADIO].c; float W[3]; int i; V3 p = at(&body, aerial); for (i = 0; i < 3; i++) W[i] = c[i] * .6f + .4f;
    glBlendFunc(GL_SRC_ALPHA, GL_ONE);
    for (i = 0; i < 5; i++) { float u = frac(t * .6f + i / 5.f); shape(&pCol, HOOP, GL_TRIANGLES, mul(vp, facing(p, (.06f + u * 1.7f) * (.5f + .5f * e))), c, e * powf(1 - u, 1.3f)); }
    glBlendFunc(GL_ONE, GL_ONE); glow(p, .275f, W, 1); dyndraw(&pGlow, vp, e * pulse(t, .7f, .3f, 9));
}
/* ---------- Audi drive select: a scene for each mode, in the car's own measures ---------- */
#define TURN (2 * PI)
static float ground(float x) { return .042f * sinf(x * TURN / 5) + .026f * sinf(x * TURN / 2 + 1) - .02f; }      /* under the wheels; repeats every 10 */
static float land(float x, float z, float hills) { float d = fabsf(z - CZ); return ground(x) * hills + .015f + (.16f + .5f * ease(d, 2.f, 7)) * ease(d, 1.5f, 3.4f) * hills * (1 + .6f * sinf(x * TURN / 10 + z * 1.1f) + .4f * sinf(x * TURN / 4 - z * .7f)); }
static void ribbon(V3 a, V3 b, V3 w, const float *c, float oa, float ob) {     /* a line of the width 2 w */
    V3 p = v3(a.x - w.x, a.y - w.y, a.z - w.z), q = v3(a.x + w.x, a.y + w.y, a.z + w.z), r = v3(b.x + w.x, b.y + w.y, b.z + w.z), s = v3(b.x - w.x, b.y - w.y, b.z - w.z);
    dput(p, c, oa, 0, 0); dput(q, c, oa, 0, 0); dput(r, c, ob, 0, 0); dput(p, c, oa, 0, 0); dput(r, c, ob, 0, 0); dput(s, c, ob, 0, 0); }
static int wheels(void) { return loaded_ ? nhub : 0; }      /* before that they belong to the second thread */
static void stand(const Anim *a) {      /* the body over its wheels */
    float o = a->E[K_OFFROAD], c = a->E[K_COMFORT], y = a->ride + c * .035f * sinf(a->t * 1.7f), tilt = 0; int i, f = 0, r = 0, riding, n = wheels(); memset(bump, 0, sizeof bump);
    for (i = 1; i <= n; i++) { bump[i] = o * ground(hub[i].x - a->way); if (!f || hub[i].x < hub[f].x) f = i; if (!r || hub[i].x > hub[r].x) r = i; }
    if (f && hub[r].x - hub[f].x > 1) { tilt = atanf((bump[r] - bump[f]) / (hub[r].x - hub[f].x)); y += (bump[r] + bump[f]) / 2; }
    riding = fabsf(y) > 1e-4f || fabsf(tilt) > 1e-4f; ride_ = riding ? mul(move(0, y, 0), rotZ(tilt + c * .006f * sinf(a->t * 1.7f + 1))) : ident(); }
/* What lies on the floor, before the car is drawn. */
static void mode_floor(const Anim *a, M4 m) {
    const float *K = a->E; float e, w = a->way, t = a->t; int i, k; static const float W[3] = { 1, 1, 1 };
    glDepthMask(0); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
    if ((e = K[K_OFFROAD]) > .004f) {   /* rough ground, drawn as lines */
        for (k = 0; k < 15; k++) { float z = CZ + (k - 7) * .95f, y = land(-9 - w, z, 1), v = 1 - .75f * ease(fabsf(k - 7.f), 2, 7); for (i = 0; i < 40; i++) { float x = -9 + i * .45f, n = land(x + .45f - w, z, 1), o = 1 - ease(fabsf(x), 4.5f, 9), q = 1 - ease(fabsf(x + .45f), 4.5f, 9); ribbon(v3(x, y, z), v3(x + .45f, n, z), v3(0, .02f, .04f), KIND[K_OFFROAD].c, o * v, q * v); y = n; } }
        dyndraw(&pTint, m, e * .8f); }
    if ((e = K[K_ALLROAD]) > .004f) {   /* a road through hills */
        for (k = 0; k < 10; k++) { float z = CZ + (k < 5 ? -1 : 1) * (2.7f + (k % 5) * .95f), y = land(-10 - w, z, .8f), v = 1 - .16f * (k % 5); for (i = 0; i < 40; i++) { float x = -10 + i * .5f, n = land(x + .5f - w, z, .8f), o = 1 - ease(fabsf(x), 5, 10), q = 1 - ease(fabsf(x + .5f), 5, 10); ribbon(v3(x, y, z), v3(x + .5f, n, z), v3(0, .012f, .026f), KIND[K_ALLROAD].c, o * v, q * v); y = n; } }
        dyndraw(&pTint, m, e * .7f); }
    if ((e = K[K_ALLROAD] > K[K_DYNAMIC] ? K[K_ALLROAD] : K[K_DYNAMIC]) > .004f) {       /* the lines of the road */
        for (i = 0; i < 20; i++) { float x = fmodf((i / 2) * 4 + w, 40.f) - 20, z = CZ + (i & 1 ? 1.98f : -1.97f), o = 1 - ease(fabsf(x), 7, 15), l = .8f + 1.2f * K[K_DYNAMIC]; if (o > .01f) ribbon(v3(x - l, .012f, z), v3(x + l, .012f, z), v3(0, 0, .04f), W, o, o); }
        dyndraw(&pTint, m, e * .5f); }
    if ((e = K[K_COMFORT]) > .004f)     /* soft waves from below the car */
        for (i = 0; i < 4; i++) { float u = frac(t * .16f + i / 4.f), r = 2.4f + u * 3.8f; shape(&pCol, HOOP, GL_TRIANGLES, mul(m, mul(move(.165f, .012f, CZ), mul(scale(r, 1, r * (.62f + .2f * u)), rotX(-PI / 2)))), KIND[K_COMFORT].c, e * sinf(u * PI) * .9f); }
    if ((e = K[K_AUTO]) > .004f) shape(&pCol, HOOP, GL_TRIANGLES, mul(m, mul(move(.165f, .012f, CZ), mul(scale(4.75f, 1, 2.6f), rotX(-PI / 2)))), KIND[K_AUTO].c, e * .4f);
    glDepthMask(1); glDisable(GL_BLEND);
}
static float roof(float x) {            /* the car's outline from the side, a little above it */
    static const float s[9][2] = { { -6.5f, .75f }, { -4.2f, .85f }, { -3.2f, 1.28f }, { -1.5f, 1.68f }, { -.3f, 2.3f }, { 1.3f, 2.42f }, { 2.7f, 2.3f }, { 3.9f, 1.7f }, { 7, 1.15f } }; int i = 0; float u;
    while (i < 7 && x > s[i + 1][0]) i++;
    u = cl((x - s[i][0]) / (s[i + 1][0] - s[i][0])); return s[i][1] + (s[i + 1][1] - s[i][1]) * u * u * (3 - 2 * u); }
static V3 stream(int k, float x) { float z = (k - 3) * .36f, w = 1 + .12f * ease(x, -4, -1) - .1f * ease(x, 2, 6); return v3(x, roof(x) - z * z * .22f, CZ + z * w); }
/* What shines at the car, after it is drawn. */
static void mode_light(const Anim *a, M4 body, M4 m, V3 eye, int arrows) {
    const float *K = a->E, *c; float e, t = a->t, w = a->way, W[3]; int i, k; V3 rx = RX, uy = UY;
    /* the camera's right and up in the car's measures, as all of this is drawn there */
#define BACK(v) v3(body.m[0] * v.x + body.m[1] * v.y + body.m[2] * v.z, body.m[4] * v.x + body.m[5] * v.y + body.m[6] * v.z, body.m[8] * v.x + body.m[9] * v.y + body.m[10] * v.z)
    RX = BACK(rx); UY = BACK(uy);
    if ((e = K[K_OFFROAD]) > .004f) {   /* dust behind the wheels */
        c = KIND[K_OFFROAD].c; for (i = 0; i < 28; i++) { float u = frac(t * .5f + i * .381966f), x = (i & 1 ? 2.35f : -2.2f) + .45f + u * 1.5f; glow(v3(x, .1f + u * .34f, CZ + (i & 2 ? 1.12f : -1.12f) + sinf(i * 2.4f) * .15f), .13f + .3f * u, c, (1 - u) * u * 1.6f); }
        glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, m, e); }
    if ((e = K[K_ECO]) > .004f) {       /* the air over the car */
        c = KIND[K_ECO].c; for (k = 0; k < 3; k++) W[k] = c[k] * .5f + .5f;
        for (k = 0; k < 7; k++) { V3 p = stream(k, -6.5f); for (i = 0; i < 30; i++) { float x = -6.5f + i * .45f, o = ease(x, -6.5f, -4) * (1 - ease(x, 4, 7)); V3 q = stream(k, x + .45f); ribbon(p, q, v3(UY.x * .014f, UY.y * .014f, UY.z * .014f), c, o, o); p = q; } }
        glBlendFunc(GL_SRC_ALPHA, GL_ONE); dyndraw(&pTint, m, e * .6f);
        for (k = 0; k < 7; k++) for (i = 0; i < 24; i++) { float u = i / 24.f, x = -6.5f + frac(t * .3f + k * .381966f) * 14.5f - i * .07f, o = ease(x, -6.5f, -4) * (1 - ease(x, 4, 7)); if (o > .01f) glow(stream(k, x), .11f - .06f * u, W, o * (1 - u) * (1 - u)); }
        glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, m, e); }
    if ((e = K[K_AUTO]) > .004f) {      /* a light that goes round and looks for what fits: in the colours of the others */
        static const int of[3] = { K_COMFORT, K_ECO, K_DYNAMIC }; for (k = 0; k < 3; k++) for (i = 0; i < 46; i++) { float u = 1 - i / 46.f, g = t * 1.5f + k * TURN / 3 - i * .03f; glow(v3(.165f + 4.5f * cosf(g), .05f, CZ + 2.46f * sinf(g)), .06f + .15f * u * u, KIND[of[k]].c, u * u * .9f); }
        glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, m, e); }
    if ((e = K[K_DYNAMIC]) > .004f) {   /* speed, and the lights behind */
        static const float hot[3] = { 1, .12f, .08f }; c = KIND[K_DYNAMIC].c; for (k = 0; k < 3; k++) W[k] = c[k] * .6f + .4f;
        for (i = 0; i < 60; i++) { float u = frac(w / 20 + i * .381966f), x = -9 + u * 20, l = 1.3f + (i * 7 % 5) * .35f, y = .12f + (i * 13 % 17) * .13f, z = CZ + (i & 1 ? 1 : -1) * (1.75f + (i * 5 % 7) * .2f), o = sinf(u * PI) * .8f; ribbon(v3(x, y, z), v3(x + l, y, z), v3(0, .013f, 0), W, o, 0); }
        glBlendFunc(GL_SRC_ALPHA, GL_ONE); dyndraw(&pTint, m, e);
        for (i = 0; i < 2; i++) for (k = 0; k < 5; k++) glow(v3(3.62f - .02f * k * k, 1.3f + a->ride, CZ + (i ? 1 : -1) * (.72f + k * .12f)), .26f, hot, .55f);
        glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, m, e * (.8f + .2f * sinf(t * 7))); }
    if ((e = K[K_OWN]) > .004f) {       /* what can be set by itself: engine, steering, springs, light, sound */
        static const float P[5][3] = { { -2.45f, 1.5f, 0 }, { -2.2f, .55f, 1.24f }, { 2.3f, .55f, 1.24f }, { -3.35f, .98f, .95f }, { 3.5f, .5f, .75f } }, H[5] = { .75f, 1.25f, 1.25f, .85f, .95f }; c = KIND[K_OWN].c; for (k = 0; k < 3; k++) W[k] = c[k] * .35f + .65f;
        glDisable(GL_DEPTH_TEST);
        for (i = 0; i < 5; i++) { float q = t * .55f + i * .381966f, u = frac(q), v; int at_ = (int)floorf(q) + i; V3 p = v3(P[i][0], P[i][1], P[i][2] + CZ), s = v3(RX.x * .016f, RX.y * .016f, RX.z * .016f), x = v3(p.x, p.y + H[i], p.z), y = v3(p.x, p.y + H[i] + .72f, p.z), z;
#define LEVEL(n) ((((n) * 5 + 2) % 7 + 7) % 7 / 6.f)
            v = LEVEL(at_ - 1) + (LEVEL(at_) - LEVEL(at_ - 1)) * ease(u, 0, .35f); z = v3(x.x, x.y + .72f * v, x.z);
#undef LEVEL
            ribbon(p, x, v3(s.x * .5f, s.y * .5f, s.z * .5f), c, .15f, .7f); ribbon(x, y, s, c, .45f, .45f); s = v3(s.x * 1.7f, s.y * 1.7f, s.z * 1.7f); ribbon(x, z, s, W, 1, 1); }
        glBlendFunc(GL_SRC_ALPHA, GL_ONE); dyndraw(&pTint, m, e);
        for (i = 0; i < 5; i++) { float q = t * .55f + i * .381966f, u = frac(q), v; int at_ = (int)floorf(q) + i; V3 p = v3(P[i][0], P[i][1], P[i][2] + CZ);
#define LEVEL(n) ((((n) * 5 + 2) % 7 + 7) % 7 / 6.f)
            v = LEVEL(at_ - 1) + (LEVEL(at_) - LEVEL(at_ - 1)) * ease(u, 0, .35f); glow(p, .2f, c, 1); glow(v3(p.x, p.y + H[i] + .72f * v, p.z), .15f, W, 1); glow(v3(p.x, p.y + H[i] + .72f * v, p.z), .07f, W, 1); }
#undef LEVEL
        glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, m, e); glEnable(GL_DEPTH_TEST); }
    if (arrows && wheels()) {               /* the car is raised or lowered: at the wheels one sees, blinking while it moves */
        static const float L[3] = { .95f, .98f, 1 }; float up = arrows == 2 ? -1 : 1, o = arrows == 1 ? 1 : frac(t * 1.25f) < .5f ? 1 : .12f; int s;
        V3 q = v3(body.m[8], 0, body.m[10]); s = q.x * eye.x + q.z * eye.z > 0 ? 1 : -1; glDisable(GL_DEPTH_TEST);
        for (i = 1; i <= wheels(); i++) for (k = 0; k < 2; k++) { V3 p = v3(hub[i].x, 1.5f + k * .17f * up + (up < 0 ? .17f : 0), CZ + s * 1.36f); int j; for (j = -1; j < 2; j += 2) { V3 b = v3(p.x + RX.x * .17f * j - UY.x * .15f * up, p.y + RX.y * .17f * j - UY.y * .15f * up, p.z + RX.z * .17f * j - UY.z * .15f * up); ribbon(p, b, v3(UY.x * .035f, UY.y * .035f, UY.z * .035f), L, 1, 1); } }
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); dyndraw(&pTint, m, o); glEnable(GL_DEPTH_TEST); }
    RX = rx; UY = uy;
#undef BACK
}
/* A light that shines into the camera: its core, a star, a long thin streak and pale spots across the picture. */
static void ray(V3 p, float r, float w, float turn, const float *c, float a) {
    float x = cosf(turn), y = sinf(turn); int i; static const signed char g[6][2] = { { -1, -1 }, { 1, -1 }, { -1, 1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };
    for (i = 0; i < 6; i++) { float u = g[i][0] * r, v = g[i][1] * w, X = u * x - v * y, Y = u * y + v * x; dput(v3(p.x + X, p.y + Y, 0), c, a, g[i][0], g[i][1]); } }
static void flares(const Anim *a, M4 body, M4 vp, M4 px, V3 eye, float much) {
    static const float cold[3] = { .72f, .86f, 1 }, white[3] = { 1, 1, 1 }, red[3] = { 1, .10f, .07f }, tint[4][3] = { { .35f, .6f, 1 }, { .4f, 1, .7f }, { 1, .6f, .3f }, { .7f, .45f, 1 } }; int i, k; V3 rx = RX, uy = UY;
    for (i = 0; i < 4; i++) { V3 q, d, f, P; float s, o, X, Y, W; const float *c = i < 2 ? cold : red; if (!lampn[i]) continue;
        q = v3(lampat[i].x / lampn[i], lampat[i].y / lampn[i] + a->ride, lampat[i].z / lampn[i]); P = at(&body, q);
        f = v3(body.m[0], body.m[1], body.m[2]); s = i < 2 ? -1 : 1; { float z = (i & 1 ? -1 : 1) * .45f; f = norm(v3(f.x * s + body.m[8] * z, .12f, f.z * s + body.m[10] * z)); }     /* it shines forward and a little to its side */
        d = norm(sub(eye, P)); o = dot(f, d); if (o < .05f) continue;
        o = ease(o, .05f, .95f) * much * (i < 2 ? 1 : .55f) * (.94f + .06f * sinf(a->t * 1.3f + i));
        W = vp.m[3] * P.x + vp.m[7] * P.y + vp.m[11] * P.z + vp.m[15]; if (W < .5f) continue;
        X = 400 + 400 * (vp.m[0] * P.x + vp.m[4] * P.y + vp.m[8] * P.z + vp.m[12]) / W; Y = 240 - 240 * (vp.m[1] * P.x + vp.m[5] * P.y + vp.m[9] * P.z + vp.m[13]) / W; s = 13.f / W; if (s > 2.2f) s = 2.2f;
        if (X < -100 || X > 900 || Y < -100 || Y > 580) continue;
        P = v3(X, Y, 0); RX = v3(1, 0, 0); UY = v3(0, 1, 0);
        glow(P, 46 * s, c, .55f * o); glow(P, 15 * s, i < 2 ? white : c, o); ray(P, 190 * s, 3.2f * s, 0, c, .8f * o); ray(P, 70 * s, 1.6f * s, 0, white, .7f * o);
        for (k = 0; k < 3; k++) ray(P, (k ? 40 : 52) * s, 1.7f * s, PI / 2 + (k - 1) * .75f, c, .55f * o);
        if (i < 2) for (k = 0; k < 4; k++) { static const float at_[4] = { .45f, .8f, 1.35f, 1.7f }, big[4] = { 16, 9, 24, 38 }; glow(v3(X + (400 - X) * at_[k], Y + (215 - Y) * at_[k], 0), big[k] * s, tint[k], .10f * o); } }
    RX = rx; UY = uy; glDisable(GL_DEPTH_TEST); glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, px, 1); glEnable(GL_DEPTH_TEST);
}
/* ---------- the lights of the menu's scenes ---------- */
static void tel_lights(M4 body, M4 vp, float t, float e) {
    int i;
    const float *c = KIND[K_TEL].c; V3 p = at(&body, v3(.32f, 1.66f, .26f)); glDisable(GL_DEPTH_TEST); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
    for (i = 0; i < 4; i++) { float u = frac(t * .7f + i / 4.f); shape(&pCol, HOOP, GL_TRIANGLES, mul(vp, facing(p, (.14f + u) * (.55f + .45f * e))), c, e * (1 - u) * .9f); }
    glBlendFunc(GL_ONE, GL_ONE); glow(p, .4f, c, 1); dyndraw(&pGlow, vp, e * pulse(t, .6f, .3f, 6)); glEnable(GL_DEPTH_TEST);
}
static void connect_lights(M4 body, M4 vp, V3 eye, float t, float e) {
    int i, k;
    const float *c = KIND[K_CONNECT].c; static const float W[3] = { .8f, .9f, 1 }; float s = .001f + e, r = t * .7f; M4 g = mul(body, mul(move(1.1f, 2.6f + 1.45f * e, CZ), mul(rotY(r), scale(s, s, s)))); V3 mid = at(&g, v3(0, 0, 0));
    glBlendFunc(GL_SRC_ALPHA, GL_ONE); shape(&pCol, GLOBE, GL_LINES, mul(vp, g), c, .30f * e); glLineWidth(2); shape(&pCol, ARCS, GL_LINES, mul(vp, body), c, .5f * e * e); glLineWidth(1);
    for (i = 0; i < 260; i++) { float y = 1 - 2 * (i + .5f) / 260, b = i * 2.4f, R = sqrtf(1 - y * y); V3 p; if (sinf(b * 1.7f + 3 * y) + cosf(3.1f * y - b * .6f) <= .1f) continue; p = at(&g, v3(.8f * R * cosf(b), .8f * y, .8f * R * sinf(b))); glow(p, .055f, W, dot(sub(p, mid), sub(eye, mid)) > 0 ? 1 : .35f); }
    for (i = 0; i < 5; i++) for (k = 0; k < 2; k++) { float u = frac(t * .6f + i * .21f + k * .5f); glow(at(&body, arc(i, k ? 1 - u : u)), .08f, W, e * sinf(u * PI)); }
    glow(at(&body, v3(aerial.x, aerial.y, CZ)), .3f, c, 1); glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, vp, e);
}
static void media_lights(M4 body, M4 vp, V3 eye, float t, float e, int half) {     /* half: 0 all, 1 those before the car, -1 those behind it */
    int i, k;
    float b = beat(t, 6.5f, 6);
    for (i = 0; i < 96; i++) {
        float g = i * PI / 48, j = fabsf((i % 48) - 24.f) / 24, y = .02f + e * (.12f + .95f * fabsf(sinf(i * 1.7f + t * 5.1f) * sinf(i * .53f - t * 3.3f)) * (1 - .3f * j) + .35f * b), c[3], x = .165f + 4.6f * cosf(g), z = CZ + 2.35f * sinf(g), s = .05f * sinf(g), q = .05f * cosf(g); V3 p[4], f_ = at(&body, v3(x, 0, z)), o_ = at(&body, v3(.165f, 0, CZ)); static const int o[6] = { 0, 1, 2, 0, 2, 3 }; int m;
        if (half) { V3 d = sub(f_, o_), v = sub(eye, o_); if ((d.x * v.x + d.z * v.z > 0) != (half > 0)) continue; }     /* only those before, or behind the car */
        bar(y, c); p[0] = v3(x - q - s, 0, z - s + q); p[1] = v3(x + q - s, 0, z + s + q); p[2] = v3(x + q + s, 0, z + s - q); p[3] = v3(x - q + s, 0, z - s - q);
        for (k = 0; k < 4; k++) { V3 A = p[k], B = p[(k + 1) & 3], f[4]; f[0] = A; f[1] = B; f[2] = B; f[3] = A; f[2].y = f[3].y = y; for (m = 0; m < 6; m++) dput(f[o[m]], c, o[m] < 2 ? .45f : 1, 0, 0); }
        for (m = 0; m < 6; m++) { V3 f = p[o[m]]; f.y = y; dput(f, c, 1, 0, 0); }
    }
    glBlendFunc(GL_SRC_ALPHA, GL_ONE); dyndraw(&pTint, mul(vp, body), e * .8f);
}
static void sound_lights(M4 body, M4 vp, float t, float X) {
    int i, k;
    static const float S[7][5] = { { -.62f, .78f, .70f, 1, .17f }, { -.62f, .78f, -1.37f, -1, .17f }, { .98f, .8f, .70f, 1, .17f }, { .98f, .8f, -1.37f, -1, .17f }, { -1.15f, 1.42f, .35f, 2, .1f }, { -1.15f, 1.42f, -1.02f, 2, .1f }, { 3.f, .95f, CZ, 0, .24f } }; const float *c = KIND[K_SOUND].c; float W[3], b = beat(t, 6.2f, 3);
    for (i = 0; i < 3; i++) W[i] = c[i] * .7f + .3f;
    glDisable(GL_DEPTH_TEST);
    for (i = 0; i < 7; i++) glow(at(&body, v3(S[i][0], S[i][1], S[i][2])), S[i][4] * 2.5f, c, 1);
    glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, vp, X * (.45f + .5f * b)); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
    for (i = 0; i < 7; i++) { const float *s = S[i]; float R = s[4]; M4 lay = s[3] == 0 ? rotX(-PI / 2) : s[3] == 2 ? rotX(-1.1f) : ident();
        for (k = -1; k < 3; k++) { float u = k < 0 ? 0 : frac(t * .8f + k / 3.f + i * .07f), r = R * (1 + u * 2.1f), out = k < 0 ? 0 : u * .35f; int side = s[3] == 1 || s[3] == -1; M4 m = mul(vp, mul(body, mul(move(s[0], s[1] + (side ? 0 : out), s[2] + (side ? s[3] * out : 0)), mul(lay, scale(r, r, 1)))));
            shape(&pCol, k < 0 ? DISC : HOOP, GL_TRIANGLES, m, W, k < 0 ? X * (.35f + .4f * b) : X * (1 - u) * .9f); } }
}
/* The lights that are on in the real car, in the place of the flares (0.42). much: how much of them is to be seen. */
static void pool(float x, float z, float lx, float lz, const float *c, float a) { static const signed char g[6][2] = { { -1, -1 }, { 1, -1 }, { -1, 1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } }; int i; for (i = 0; i < 6; i++) dput(v3(x + g[i][0] * lx, .02f, z + g[i][1] * lz), c, a, g[i][0], g[i][1]); }
static V3 nearer(V3 p, V3 eye, float by) { V3 d = norm(sub(eye, p)); return v3(p.x + d.x * by, p.y + d.y * by, p.z + d.z * by); }
static void carlights(const Anim *a, M4 body, M4 vp, V3 eye, float much) {
    static const float W[3] = { .80f, .90f, 1 }, A[3] = { 1, .46f, .03f }, R[3] = { 1, .06f, .04f }; int g, i, b = lamps_; M4 m = mul(vp, mul(body, move(0, a->ride, 0))); V3 rx = RX, uy = UY; float o[4]; V3 at_[4];
#define ON(x) ((b & (x)) != 0)
    for (g = 0; g < 4; g++) { float s = g & 1 ? -1 : 1, x = g < 2 ? -1 : 1; V3 c = lampm[g]; c.y += a->ride; at_[g] = at(&body, c);       /* how much each looks at us */
        o[g] = lamp[g].count ? dot(norm(v3(body.m[0] * x + body.m[8] * s * .55f, .1f, body.m[2] * x + body.m[10] * s * .55f)), norm(sub(eye, at_[g]))) : -1; }
    glEnable(GL_DEPTH_TEST); glDepthMask(0); glEnable(GL_BLEND); glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(-3, -12); glDisable(GL_CULL_FACE); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
    for (g = 0; g < 4; g++) { int turn = ON(g & 1 ? L_RIGHT : L_LEFT), any = g < 2 ? L_DAY | L_LOW | L_HIGH : L_TAIL | L_BRAKE | L_BACK | L_FOGBACK; if (o[g] < -.6f || !(turn || b & any)) continue;
        if (g < 2) flat(&pLamp, m, ON(L_DAY) && !ON(g ? L_NORIGHT : L_NOLEFT), ON(L_LOW), ON(L_HIGH), turn); else flat(&pLamp, m, ON(L_TAIL), ON(L_BRAKE), ON(L_BACK), turn);
        glUniform4f(pLamp.k, sweep_, g >= 2, g == 2 && ON(L_FOGBACK), much); attribs(lamp[g].vb); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, lamp[g].ib); glDrawElements(GL_TRIANGLES, lamp[g].count, GL_UNSIGNED_SHORT, (void *)0); }
    glDisable(GL_POLYGON_OFFSET_FILL); glBlendFunc(GL_ONE, GL_ONE);
    for (g = 0; g < 2; g++) { float s = g ? -1 : 1, z = CZ + s * .72f;      /* on the floor */
        if (ON(L_LOW)) { pool(-5.6f, z, 2.3f, 1.2f, W, .85f); pool(-6.9f, z, 3.6f, 1.7f, W, .5f); }
        if (ON(L_HIGH)) { pool(-7.f, z, 3.8f, 1.3f, W, .9f); pool(-10.5f, z, 7.f, 1.9f, W, .9f); }
        if (ON(L_DAY) && !ON(L_LOW)) pool(-4.2f, z, .9f, .8f, W, .14f);
        if (ON(L_BRAKE)) pool(4.2f, z, .8f, .8f, R, ON(L_TAIL) ? .7f : .45f); else if (ON(L_TAIL)) pool(4.2f, z, .8f, .8f, R, .22f);
        if (ON(L_BACK)) pool(4.9f, z, 1.6f, 1.1f, W, .7f);
        if (ON(g ? L_RIGHT : L_LEFT)) { pool(-3.5f, CZ + s * 1.35f, .8f, .7f, A, .40f); pool(3.9f, CZ + s * 1.25f, .8f, .7f, A, .40f); } }
    dyndraw(&pGlow, mul(vp, body), much);
    for (g = 0; g < 4; g++) { V3 P; float u = ease(o[g], 0, .8f); int turn = ON(g & 1 ? L_RIGHT : L_LEFT); if (u <= 0) continue; P = nearer(at_[g], eye, .35f);         /* around the lamps */
        if (turn) glow(P, .55f, A, .42f * u);
        if (g < 2) { if (ON(L_LOW)) glow(P, .55f, W, .30f * u);
            if (ON(L_DAY) && !ON(g ? L_NORIGHT : L_NOLEFT)) glow(P, .42f, W, .26f * u);
            if (ON(L_HIGH)) { glow(P, 1, W, .30f * u); glow(P, .36f, W, .34f * u);
                for (i = 0; i < 2; i++) { float x = i ? .05f : 1.5f, y = i ? .75f : .035f; RX = v3(rx.x * x, rx.y * x, rx.z * x); UY = v3(uy.x * y, uy.y * y, uy.z * y); glow(P, 1, W, .55f * u); }
                RX = rx; UY = uy; } }
        else { if (ON(L_TAIL)) glow(P, .42f, R, .28f * u); if (ON(L_BRAKE)) glow(P, .62f, R, .36f * u); if (ON(L_BACK)) glow(P, .42f, W, .42f * u); if (g == 2 && ON(L_FOGBACK)) glow(P, .6f, R, .5f * u); } }
    glDisable(GL_DEPTH_TEST); dyndraw(&pGlow, vp, much); glEnable(GL_DEPTH_TEST);
    for (g = 0; g < 2; g++) if (ON(g ? L_RIGHT : L_LEFT)) for (i = 0; i < 6; i++) {         /* in the mirrors */
        V3 e = nearer(at(&body, v3(mirr[g].x + .015f + i * .010f * (i > 3), mirr[g].y + .005f + a->ride, mirr[g].z - (g ? -1 : 1) * (i * .028f - .03f))), eye, .06f); glow(e, .045f, A, 1); glow(e, .13f, A, .25f); }
    if (ON(L_BRAKE) && third.y > 0) for (i = 0; i < 23; i++) { V3 e = at(&body, v3(third.x + .03f, third.y - .035f + a->ride, CZ + (i - 11) * .017f)), d = norm(sub(eye, e));
        if (d.x * body.m[0] + d.z * body.m[2] < .15f) break;
        e = nearer(e, eye, .10f); glow(e, .028f, R, 1); glow(e, .11f, R, .14f); }
    dyndraw(&pGlow, vp, much);
#undef ON
}
static void road(M4 body, M4 vp, float way, float t, float n) {
    static const float W[3] = { 1, 1, 1 }; M4 m = mul(vp, body); int i;
    for (i = 0; i < 32; i++) { float x = fmodf((i / 2) * 3 + way, 48.f) - 30, z = CZ + (i & 1 ? 1.98f : -1.97f), o = 1 - ease(fabsf(x), 8, 16); if (o < .01f) continue;
        dput(v3(x - .75f, .012f, z - .045f), W, o, 0, 0); dput(v3(x + .75f, .012f, z - .045f), W, o, 0, 0); dput(v3(x + .75f, .012f, z + .045f), W, o, 0, 0); dput(v3(x - .75f, .012f, z - .045f), W, o, 0, 0); dput(v3(x + .75f, .012f, z + .045f), W, o, 0, 0); dput(v3(x - .75f, .012f, z + .045f), W, o, 0, 0); }
    glDepthMask(0); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE); dyndraw(&pTint, m, n * .5f);
    glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); flat(&pRoute, m, 1, 1, 1, n * .95f); glUniform4f(pRoute.k, frac(t * 2.4f), 0, 0, 0); attribs(vS[ROUTE]); glDrawArrays(GL_TRIANGLES, 0, cS[ROUTE]); glDepthMask(1); glDisable(GL_BLEND);
}
static void pin(M4 body, float t, float n) {
    M4 p = mul(body, mul(move(-12.2f, .1f + fabsf(sinf(t * 3)) * .18f, -2.7f + CZ), scale(.001f + n * 1.15f, .001f + n * 1.15f, .001f + n * 1.15f)));
    told(plain_); lit(PIN, p, 1, .18f, .27f, 0, .5f, .5f); lit(DOT, p, 1, 1, 1, 0, 0, .8f);
}
void scene_draw(int w, int h, const Anim *a, const Words *txt) {
    far_ = a->E[K_SOUND] < .004f ? 1 : 1 - cl(a->E[K_SOUND] * 2);       /* sound: through the bonnet one would see the wheels of the other side */
    float there = loaded_ ? a->there : 0, edge = 60 + 680 * there; int coming = there > 0 && there < 1;
    float C[3], t = a->t, th = angle(a, a->car) + yaw_, fov, op = a->E[K_CAR] < .004f ? 0 : a->E[K_CAR], X = a->E[K_SOUND] < .004f ? 0 : a->E[K_SOUND], z3 = a->Z[K_PHONE], in = a->E[K_PHONE] > z3 ? a->E[K_PHONE] : z3, near, win, tot = 0, back, e; M4 body, mir, vp, px = ident(); V3 eye, look_, lp; int i, k; const float *K = a->E;
    {   int i0 = (int)floorf(a->pos), n = a->n; float f = a->pos - i0; const float *p = KIND[a->kind[((i0 % n) + n) % n]].c, *q = KIND[a->kind[(((i0 + 1) % n) + n) % n]].c; for (i = 0; i < 3; i++) C[i] = p[i] + (q[i] - p[i]) * f; }
    body = mul(rotY(th), move(-.165f, 0, -CZ)); mir = ident(); mir.m[5] = -1; mir = mul(mir, body);
    stand(a); camera(a, th, &eye, &look_, &fov); orbit(&eye, &look_, th); near = nearest(eye, th);
    vp = mul(persp(fov, (float)w / h, near, 60.f), look(eye, look_, &RX, &UY)); {
    px.m[0] = 1 / 400.f; px.m[5] = -1 / 240.f; px.m[12] = -1; px.m[13] = 1;
    for (i = 0; i < K_PLAIN; i++) if (i != K_PHONE) tot += a->Z[i];
    e = cl(cl(tot) + z3); back = 1 - ease(e, 0, .5f); win = (1 - .7f * K[K_TEL]) * (1 - .86f * in);

    view(w, h); glColorMask(1, 1, 1, 1); glDepthMask(1); glClearColor(.018f, .022f, .032f, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | (scene_covers ? 0x8000 : 0) /* GL_COVERAGE_BUFFER_BIT_NV */); glColorMask(1, 1, 1, 0);
    glEnableVertexAttribArray(0); glEnableVertexAttribArray(1); glEnableVertexAttribArray(2); glDisable(GL_CULL_FACE); glActiveTexture(GL_TEXTURE2); glBindTexture(GL_TEXTURE_2D, tHall); glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, tLamps); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tFont);
    if (scene_parts & PART_EMPTY) { glColorMask(1, 1, 1, 1); return; } }
    int hole = z3 > .3f, full = scene_parts & PART_OLD || X > 0 || K[K_TEL] > .004f || a->Z[K_TEL] > .05f || z3 > .02f, outside = X <= 0 && z3 < .5f && !(scene_parts & PART_OLD);
    /* The car comes first when it stands there (0.40): what it hides is then not painted. */
    int first = there >= 1 && scene_parts & PART_CAR && !(scene_parts & (PART_OLD | PART_LATE)) && !scene_covers;
    /* one lamp in or at the car, in the colour of the scene that is strongest */
    {   float s = op, L[3]; int dark; const float *c; static const float warm[3] = { 1, .95f, .86f }, cold[3] = { .8f, .92f, 1 }; lp = v3(-2.5f, 1.75f, CZ); c = warm; e = 1.5f + .4f * sinf(t * 2.6f);
        if (K[K_TEL] > s) { s = K[K_TEL]; lp = v3(0, 1.5f, CZ); c = KIND[K_TEL].c; e = 2.6f; }
        if (in > s) { s = in; lp = v3(-.35f, 1.62f, CZ); c = cold; e = .55f; }
        for (i = 0; i < 3; i++) L[i] = c[i] * s * e;
        dark = s < .002f; lp = at(&body, lp); e = calm ? 1 : 1 + 1.6f * beat(t, 6.5f, 6) * K[K_MEDIA];
    now_.vp = vp; now_.move = calm ? 0 : t * .55f; memcpy(now_.lc, L, 12); now_.eye[0] = eye.x; now_.eye[1] = eye.y; now_.eye[2] = eye.z; now_.lp[0] = lp.x; now_.lp[1] = lp.y; now_.lp[2] = lp.z; for (i = 0; i < 3; i++) now_.rim[i] = (C[i] * .65f + .35f) * 1.6f * e;
    plain_ = (scene_parts & PART_OLD) || !pFast.p ? &pCar : dark && pDay.p ? &pDay : &pFast; hall_ = shine_ && pHall.p && plain_ != &pCar && z3 < .5f;
#define CAR() told(plain_)
#define SOLID() do { CAR(); if (outside) car(body, op, 1, 1, a->wheel, 1, full, hole); car(body, op, 1, 1, a->wheel, 0, full, hole); \
        if (in > .01f) { screen(body, vp, K[K_PHONE], t); CAR(); } \
        if (!outside && X <= 0) car(body, op, 1, 1, a->wheel, 1, full, hole); } while (0)
    if (first) { glDepthMask(1); glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDisable(GL_BLEND); SOLID(); glDisable(GL_CULL_FACE); }
    { V3 rx = RX, uy = UY;
    /* behind the car */
    if (first) { glDepthRangef(1, 1); glEnable(GL_DEPTH_TEST); } else glDisable(GL_DEPTH_TEST);
    glDepthMask(0); glDisable(GL_BLEND); if (scene_parts & PART_BACK) { flat(&pBack, rect(400, 205, 450, 450), C[0], C[1], C[2], 1); unit(); }
    glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    if (back > .01f && !calm) { ring(px, 1, C, back); for (i = 0; i < a->n; i++) if (sinf(place(a, i)) < 0) button(px, a, txt, i, back, C); }
    RX = rx; UY = uy; if (first) glDepthRangef(0, 1); }
    glDepthMask(1); glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDisable(GL_BLEND);
    if (coming) { glScissor(0, 0, (int)(edge * w / 800), h); glEnable(GL_SCISSOR_TEST); }
    if (there > 0 && z3 < .7f && scene_parts & PART_FLOORCAR) {     /* the car in the floor */
        if (scene_parts & PART_OLD) { CAR(); car(mir, op, 1, 1, a->wheel, 0, 1, 1); car(mir, op, 1, 1, a->wheel, 1, 1, 1); }
        else if (pLow.p) { int keep = hall_; hall_ = 0; told(&pLow); glFrontFace(GL_CW); floorcar(mir, op, a->wheel); glFrontFace(GL_CCW); hall_ = keep;     /* a mirror turns every face round */ } }
    glDisable(GL_SCISSOR_TEST);
    if (scene_parts & PART_BEAMS) { glDepthMask(0); glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE); shape(&pBeam, BEAM, GL_TRIANGLES, vp, C, .75f); glDepthMask(1); glDisable(GL_BLEND); }
    if (z3 < .7f && scene_parts & PART_FLOOR) {                     /* the floor */
        M4 f = ident(); glDepthMask(0); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); f.m[0] = 24; f.m[5] = 0; f.m[6] = 24; f.m[10] = 0; f.m[9] = 1; flat(&pFloor, mul(vp, f), C[0], C[1], C[2], 1); glUniform1i(pFloor.tex, 0); glBindTexture(GL_TEXTURE_2D, tFloor); unit(); glDepthMask(1); glDisable(GL_BLEND);
    }
    if (there < 1) { V3 rx = RX, uy = UY; glDepthMask(0); glEnable(GL_BLEND); waiting(vp, C, t, 1 - ease(there, .5f, 1)); RX = rx; UY = uy; glDepthMask(1); glDisable(GL_BLEND); if (coming) glEnable(GL_SCISSOR_TEST); }
    if (K[K_NAV] > .004f && !(scene_parts & PART_LIGHTS)) { road(body, vp, a->road, t, K[K_NAV]); pin(body, t, K[K_NAV]); }        /* the road, the route and its end */
    if (there > 0) mode_floor(a, mul(vp, body));
    if (there > 0 && scene_parts & PART_CAR) {
    /* What hides most comes first: the body, unless it is see-through or the camera is inside. */
    if (!first) SOLID(); else CAR();
    if (X > 0) { glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(X < .6f); }
    if (X > 0 && far_ > 0) farwheels(body, a->wheel);
    if (X > 0) car(body, op, 1 - .8f * X, 1, a->wheel, 1, full, hole);
    glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(0); car(body, op, 1 - .8f * X, win, a->wheel, 2, full, hole); } }
    glDisable(GL_SCISSOR_TEST); glEnable(GL_BLEND); glDepthMask(0);
    if (coming) { V3 rx = RX, uy = UY; glDisable(GL_DEPTH_TEST); wave(px, edge, C, sinf(there * PI) * .6f + .4f); glEnable(GL_DEPTH_TEST); RX = rx; UY = uy; }
    /* the lights of each scene, added on top */
    if (there > 0 && shine_ && z3 < .3f) { float much = there * (1 - z3 / .3f) * (1 - cl(X * 2)); if (GLINT) flares(a, body, vp, px, eye, much); if (lamps_ >= 0 && much > .004f) carlights(a, body, vp, eye, much); }
    if (!(scene_parts & PART_LIGHTS)) {
    if (op > .01f) {
        static const float blue[3] = { .30f, .71f, 1 }, hot[3] = { 1, .48f, .16f }, day[3] = { .87f, .92f, 1 }; M4 l = ident(); float q = .0034f;
        for (i = 0; i < 14; i++) { int s = i < 7 ? 1 : -1; float u = frac(t * .55f + (i % 7) / 7.f); V3 p = hose(s, s > 0 ? 1 - u : u); p.y += .03f; glow(at(&body, p), .11f, s > 0 ? blue : hot, sinf(u * PI) * .95f); }
        glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, vp, op);
        if (GLINT) { glDisable(GL_DEPTH_TEST); glow(at(&body, v3(-3.22f, 1.03f, .78f)), .21f, day, 1); glow(at(&body, v3(-3.02f, 1.07f, .9f)), .21f, day, 1); dyndraw(&pGlow, vp, op * (.5f + .25f * sinf(t * 2.6f))); glEnable(GL_DEPTH_TEST); }
        l.m[0] = 0; l.m[2] = q; l.m[4] = -q; l.m[5] = 0; l.m[10] = 0; l.m[12] = -2.38f; l.m[13] = 1.192f; l.m[14] = CZ;   /* lies on the cover, read from the front */
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); text(mul(vp, mul(body, l)), txt->engine, 1, 0, 0, 1, .92f, .94f, .96f, op);
    }
    if ((e = K[K_TEL]) > .004f) tel_lights(body, vp, t, e);
    if ((e = K[K_CONNECT]) > .004f) connect_lights(body, vp, eye, t, e);
    if ((e = K[K_MEDIA]) > .004f) media_lights(body, vp, eye, t, e, 0);
    if (there > 0) mode_light(a, body, mul(vp, body), eye, txt->arrows);
    if ((e = K[K_RADIO]) > .004f) waves(body, vp, t, e);
    if (X > 0) sound_lights(body, vp, t, X);
    }
    /* in front: shade, the ring with its buttons, the words */
    glDisable(GL_DEPTH_TEST); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); e = cl(cl(tot) + z3); if (scene_parts & PART_FRONT) {
    { static const float D[3] = { .02f, .024f, .035f }; shape(&pCol, SHADE, GL_TRIANGLES, px, D, 1); }
    ring(px, 0, C, 1 - .55f * e);
    for (k = 0; k < 2; k++) for (i = 0; i < a->n; i++) { float s = sinf(place(a, i)), d = i - a->pos; d = fabsf(d - a->n * floorf(d / a->n + .5f)); if (s < 0 || (d < .7f) != k) continue; button(px, a, txt, i, k ? 1 : back + (1 - back) * ease(s, 0, .25f), C); }
    e = 1 - cl(fabsf(a->pos - floorf(a->pos + .5f)) * 1.7f);
    if (there < 1) {        /* whoever was made to pay for this reads it at every start; gone when the car is there */
        float o = 1 - ease(there, 0, .2f); text(px, "Free software. If you paid for it, you were cheated.", 0, 400, 96, 1, .93f, .94f, .97f, o); text(px, "github.com/mortefer/MMI-Reskin", 0, 400, 122, 1, .55f, .68f, 1, o); }
    if (txt->title) text(mul(px, mul(move(400, RINGY + 143, 0), scale(28 / 34.f, 28 / 34.f, 1))), txt->title, 1, 0, 0, 1, 1, 1, 1, e);
    if (txt->line) text(px, txt->line, 0, 400, RINGY + 165, 1, .71f, .73f, .78f, e);
    if (txt->left) text(px, txt->left, 0, 24, 36, 0, .84f, .85f, .88f, 1);
    if (txt->right) text(px, txt->right, 1, 776, 42, 2, 1, 1, 1, 1);
    if (txt->key) corner(px, txt->key, 1);
    if (txt->hint) hint(px);
    }
    glDepthMask(1); glColorMask(1, 1, 1, 1);
}

/* What is behind the unit's own screens: one of the menu's scenes, moved to where the screen leaves room. The car stands
 * still there, so it is drawn once: a copy of the picture stays, and only the lights move over it. A second copy, white
 * where the car does not hide them, keeps those that are behind it out of the car. The numbers are those of our Java. */
static GLuint tStill[3]; static int still_, baked_, stillw[3], stillh[3]; static M4 stBody, stVp; static V3 stRX, stUY, stEye;
static int copied(int i, int w, int h) {
    if (!tStill[i]) glGenTextures(1, &tStill[i]);
    while (glGetError()) ;
    glBindTexture(GL_TEXTURE_2D, tStill[i]);
    if (stillw[i] == w && stillh[i] == h) { glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h); return !glGetError(); }      /* the same room again */
    glCopyTexImage2D(GL_TEXTURE_2D, 0, i == 2 ? GL_RGBA : GL_RGB, 0, 0, w, h, 0); stillw[i] = stillh[i] = 0;
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    if (glGetError()) return 0;
    stillw[i] = w; stillh[i] = h; return 1;
}
static void over(int i) { flat(&pStill, ident(), 1, 1, 1, 1); glUniform1i(pStill.tex, 0); glBindTexture(GL_TEXTURE_2D, tStill[i]); unit(); }
static void station_free(void) { if (tStill[0] || tStill[1] || tStill[2]) glDeleteTextures(3, tStill); memset(tStill, 0, sizeof tStill); memset(stillw, 0, sizeof stillw); still_ = baked_ = 0; }
typedef struct { float c[3], eye[3], at[3], fov; } From;
static const From SPEAKERS = { { 1, .56f, .16f }, { -9.4f, 4.5f, -6.6f }, { -.1f, .55f, CZ }, 31 }, CALLS = { { .24f, .86f, .58f }, { -8.6f, 4.3f, 7.4f }, { -.1f, .75f, CZ }, 31 },
    PLAYER = { { 1, .5f, .12f }, { 2.6f, 4.6f, -13.2f }, { .165f, .55f, CZ }, 25 }, DASH = { { .62f, .66f, .72f }, { .85f, 1.70f, CZ }, { -1.08f, 1.36f, CZ }, 37 }, GREENDASH = { { .24f, .86f, .58f }, { .85f, 1.70f, CZ }, { -1.08f, 1.36f, CZ }, 37 };
/* The dark over the scene, so that names and lists can be read, is part of the picture (0.32). As a picture of the interface
 * it was taken away with a screen's texts, before the next screen was there: the bare car was seen. dim: all of it; left: from
 * there to the right it fades. The same as in tools/skin.py and skin_inner.py, which draw it for the time without our program. */
enum { S_LIST, S_KNOB, S_RING, S_STATION };
static const struct { int number, kind; float size, right, down; const From *from; int shade; float dim, left; } BEHIND[] = {
    { SCENE_STATION, K_RADIO, 1, 215, -36, NULL, S_STATION, 0, 0 }, { 9997, K_SOUND, .96f, 0, -46, &SPEAKERS, S_RING, .34f, 0 }, { 9998, K_TEL, .92f, 4, -52, &CALLS, S_RING, .42f, 0 },
    { 9999, K_MEDIA, .82f, 0, -48, &PLAYER, S_RING, .46f, 0 }, { 10000, K_SOUND, 1.45f, 0, 0, &SPEAKERS, S_KNOB, .66f, 0 }, { 10001, K_MEDIA, .70f, 215, -12, &PLAYER, S_LIST, .77f, 350 },
    { 10002, K_TEL, .74f, 190, -14, &CALLS, S_LIST, .72f, 320 }, { 10003, K_SOUND, .84f, 170, -6, &SPEAKERS, S_LIST, .60f, 300 }, { 10007, K_NAV, .80f, 170, 0, NULL, S_LIST, .66f, 300 },
    { 10008, K_CONNECT, .80f, 175, 10, NULL, S_LIST, .66f, 300 }, { 10009, K_PHONE, .90f, 120, 0, &DASH, S_LIST, .74f, 260 }, { 10010, K_RADIO, .80f, 170, 0, NULL, S_LIST, .74f, 320 },
    { 10016, K_PHONE, .90f, 120, 0, &GREENDASH, S_LIST, .66f, 260 } };
/* From a at x0 to b at x1, and level outside. */
static float slope(float x, float x0, float x1, float a, float b) { return x <= x0 ? a : x >= x1 ? b : a + (b - a) * (x - x0) / (x1 - x0); }
/* How dark it is at a place of the screen, 0 to 1. */
static float dark_at(int i, float x, float y) {
    float left = 1 - BEHIND[i].dim, r; int k = BEHIND[i].shade;
    if (k == S_STATION) return 1 - (1 - (y < 300 ? slope(y, 0, 90, .85f, 0) : slope(y, 300, 435, 0, 1))) * (1 - (x < 330 ? slope(x, 215, 330, 1, .86f) : slope(x, 330, 560, .86f, 0)));
    if (k == S_RING) { r = sqrtf((x - 400) * (x - 400) / 160000 + (y - 185) * (y - 185) / 50625);
        return 1 - left * (1 - (y < 50 ? slope(y, 0, 50, .80f, .55f) : slope(y, 50, 100, .55f, 0))) * (1 - slope(r, .55f, 1.05f, 0, .75f)) * (1 - slope(y, 290, 350, 0, .95f)); }
    left *= (1 - (y < 60 ? slope(y, 0, 60, .9f, .7f) : slope(y, 60, 110, .7f, 0))) * (1 - slope(y, 330, 425, 0, 1));
    if (k == S_KNOB) return 1 - left * (1 - .88f * expf(-((x - 401) * (x - 401) + (y - 257) * (y - 257)) / 28900));
    return 1 - left * (1 - slope(x, BEHIND[i].left, BEHIND[i].left + 260, 1, 0));
}
enum { SHW = 200, SHH = 108 };                      /* one for four dots each way; the rest is smoothed */
static void shade_ready(int i) {
    if (shaded_ != BEHIND[i].number) {
        static unsigned char d[SHW * SHH * 2]; int x, y;
        for (y = 0; y < SHH; y++) for (x = 0; x < SHW; x++) { unsigned char *p = d + (y * SHW + x) * 2; p[0] = 255; p[1] = (unsigned char)(dark_at(i, x * 4 + 2, y * 4 + 2) * 255 + .5f); }
        if (!tShade) glGenTextures(1, &tShade);
        glBindTexture(GL_TEXTURE_2D, tShade); glTexImage2D(GL_TEXTURE_2D, 0, GL_LUMINANCE_ALPHA, SHW, SHH, 0, GL_LUMINANCE_ALPHA, GL_UNSIGNED_BYTE, d);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); shaded_ = BEHIND[i].number; }
}
static void shade_over(int i, int w, int h) {
    shade_ready(i); glViewport(0, 0, w, h); glDisable(GL_DEPTH_TEST); glDepthMask(0); glDisable(GL_CULL_FACE); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glColorMask(1, 1, 1, 0);
    flat(&pFloor, rect(400, 216, 400, 216), 5 / (255 * .18f), 6 / (255 * .18f), 9 / (255 * .18f), 1); glUniform1i(pFloor.tex, 0); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tShade); unit();
    glColorMask(1, 1, 1, 1); glDepthMask(1);
}
static int unshaded;                                /* tests/station.c only */
/* The car, what it hides and the dark, in one picture (0.38). All lights only add to what is there, so they may come first and this
 * is laid over them: half the points of before. Needs a window with an alpha of 8 bits; without it the slower way below. */
static int bake(int i, int hides, int w, int h) {
    GLint bits = 0; glGetIntegerv(GL_ALPHA_BITS, &bits); if (bits < 8 || !pBake.p || !pLay.p) return 0;
    shade_ready(i); glViewport(0, 0, w, h); glDisable(GL_BLEND); glDisable(GL_DEPTH_TEST); glDisable(GL_CULL_FACE); glDepthMask(0); glColorMask(1, 1, 1, 1);
    flat(&pBake, ident(), 5 / 255.f, 6 / 255.f, 9 / 255.f, 1); glUniform1i(pBake.tex, 0); glUniform1i(pBake.lamps, 3); glUniform1i(pBake.hall, 4);
    glActiveTexture(GL_TEXTURE4); glBindTexture(GL_TEXTURE_2D, hides ? tStill[1] : tWhite); glActiveTexture(GL_TEXTURE3); glBindTexture(GL_TEXTURE_2D, tShade); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tStill[0]); unit(); glDepthMask(1);
    return copied(2, w, h); }
static void lay(void) { glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); flat(&pLay, ident(), 1, 1, 1, 1); glUniform1i(pLay.tex, 0); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tStill[2]); unit(); }
/* Only there the radio's waves can be: nothing has to be hidden elsewhere. */
static void waves_box(int w, int h) {
    int p[4], i; float lo[2] = { 1, 1 }, hi[2] = { -1, -1 }; M4 m = mul(stVp, facing(at(&stBody, aerial), 1.9f)); glGetIntegerv(GL_VIEWPORT, p);
    for (i = 0; i < 4; i++) { float x = i & 1 ? 1 : -1, y = i & 2 ? 1 : -1, q = m.m[3] * x + m.m[7] * y + m.m[15], u = (m.m[0] * x + m.m[4] * y + m.m[12]) / q, v = (m.m[1] * x + m.m[5] * y + m.m[13]) / q; if (q < .01f) return;
        lo[0] = fminf(lo[0], u); hi[0] = fmaxf(hi[0], u); lo[1] = fminf(lo[1], v); hi[1] = fmaxf(hi[1], v); }
    {   int x0 = (int)(p[0] + (lo[0] + 1) / 2 * p[2]) - 1, x1 = (int)(p[0] + (hi[0] + 1) / 2 * p[2]) + 2, y0 = (int)(p[1] + (lo[1] + 1) / 2 * p[3]) - 1, y1 = (int)(p[1] + (hi[1] + 1) / 2 * p[3]) + 2;
        x0 = x0 < 0 ? 0 : x0; y0 = y0 < 0 ? 0 : y0; x1 = x1 > w ? w : x1; y1 = y1 > h ? h : y1;
        if (x1 > x0 && y1 > y0) { glScissor(x0, y0, x1 - x0, y1 - y0); glEnable(GL_SCISSOR_TEST); } }
}
int scene_behind_kind(int number) { unsigned i; for (i = 0; i < sizeof BEHIND / sizeof *BEHIND; i++) if (BEHIND[i].number == number) return BEHIND[i].kind; return -1; }
int scene_behind_number(int i) { return i >= 0 && i < (int)(sizeof BEHIND / sizeof *BEHIND) ? BEHIND[i].number : -1; }
int scene_behind_way(void) { return still_ > 0 ? baked_ ? 1 : 2 : 0; }
void scene_behind_new(void) { still_ = 0; }
static void seen_from(int k, const From *f) { memcpy(KIND[k].c, f->c, 12); memcpy(KIND[k].eye, f->eye, 12); memcpy(KIND[k].at, f->at, 12); KIND[k].fov = f->fov; }
/* The map on the car's own screen, in one brightness: its place in the pictures. */
static void map_place(float v) {
    M4 p = mul(mul(stBody, mul(move(-.985f, 1.13f + .312f, CZ), mul(rotY(PI / 2), rotX(-.12f)))), mul(move(0, .142f, .0105f), scale(.2075f, .116f, 1)));
    glEnable(GL_DEPTH_TEST); glDepthMask(0); glDisable(GL_BLEND); flat(&pStill, mul(stVp, p), 1, 1, 1, v); glUniform1i(pStill.tex, 0); glBindTexture(GL_TEXTURE_2D, tWhite); unit(); glDepthMask(1); }
/* White where the lights that may be behind the car are seen. */
static void mask(int k, V3 eye) {
    glClearColor(0, 0, 0, 1); glClear(GL_COLOR_BUFFER_BIT); glEnable(GL_DEPTH_TEST); glDepthMask(0); glDisable(GL_BLEND);
    if (k == K_RADIO || k == K_CONNECT) {       /* as far away as the aerial */
        flat(&pStill, mul(stVp, facing(at(&stBody, aerial), k == K_RADIO ? 1.9f : 9)), 1, 1, 1, 1); glUniform1i(pStill.tex, 0); glBindTexture(GL_TEXTURE_2D, tWhite); unit(); }
    else if (k == K_MEDIA) {                    /* where the bars behind the car are */
        static const float W[3] = { 1, 1, 1 }; int i; V3 o = at(&stBody, v3(.165f, 0, CZ)), v = sub(eye, o); for (i = 0; i < 96; i++) { float g = (i - .5f) * PI / 48, n = g + PI / 48; V3 p = v3(.165f + 4.6f * cosf(g), .8f, CZ + 2.35f * sinf(g)), q = v3(.165f + 4.6f * cosf(n), .8f, CZ + 2.35f * sinf(n)), d = sub(at(&stBody, p), o);
            if (d.x * v.x + d.z * v.z > 0) continue;
            ribbon(p, q, v3(0, .85f, 0), W, 1, 1); } dyndraw(&pTint, mul(stVp, stBody), 1); }
    else if (k == K_PHONE) map_place(1);
    else {                                      /* the road is on the floor, the pin before the wall: wherever the car is not; its mirror image does not count */
        M4 m = ident(), f = ident(); m.m[14] = .9999f; flat(&pStill, m, 1, 1, 1, 1); glUniform1i(pStill.tex, 0); glBindTexture(GL_TEXTURE_2D, tWhite); unit();
        f.m[0] = 24; f.m[5] = 0; f.m[6] = 24; f.m[10] = 0; f.m[9] = 1; f.m[13] = .012f; flat(&pStill, mul(stVp, f), 1, 1, 1, 1); glUniform1i(pStill.tex, 0); glBindTexture(GL_TEXTURE_2D, tWhite); unit(); }
    glDepthMask(1);
}
int scene_behind(int w, int h, int number, const Anim *a) {
    static const Words none = { NULL, NULL, NULL, NULL, "", 0, 0, 0, NULL, 0, 0 }; static int before; int parts = scene_parts, i, k, row, there, hides, one = 0, dark = 0, lit = lamps_; V3 eye, to; From was; float th, fov;
    for (i = 0; i < (int)(sizeof BEHIND / sizeof *BEHIND) - 1 && BEHIND[i].number != number; i++) ;
    row = i; k = BEHIND[i].kind; memcpy(was.c, KIND[k].c, 12); memcpy(was.eye, KIND[k].eye, 12); memcpy(was.at, KIND[k].at, 12); was.fov = KIND[k].fov; if (BEHIND[i].from) seen_from(k, BEHIND[i].from);
    if (before != number) { before = number; still_ = 0; }
    lamps_ = -1;        /* the car stands still in one picture there: a light that changes would mean to draw it anew each time */
    hides = k == K_RADIO || k == K_CONNECT || k == K_MEDIA || k == K_NAV || k == K_PHONE; there = a->there >= 1 && a->Z[k] > .9995f && a->E[k] > .9995f;
    if (!there) still_ = 0;
    calm = 1; size_ = BEHIND[i].size; right_ = BEHIND[i].right; down_ = BEHIND[i].down; scene_parts &= ~PART_FRONT;
    if (!still_) { if (there && pStill.p) scene_parts |= PART_LIGHTS; scene_draw(w, h, a, &none); }
    if (!still_ && there && pStill.p) {
        th = angle(a, a->car);
        stBody = mul(rotY(th), move(-.165f, 0, -CZ)); camera(a, th, &eye, &to, &fov); stEye = eye; stVp = mul(persp(fov, (float)w / h, nearest(eye, th), 60.f), look(eye, to, &stRX, &stUY));
        RX = stRX; UY = stUY; if (k == K_PHONE) { view(w, h); map_place(0); }
        still_ = copied(0, w, h) ? 1 : -1;
        if (hides && still_ > 0) { mask(k, eye); if (!copied(1, w, h)) still_ = -1; }
        baked_ = still_ > 0 && k != K_MEDIA && bake(row, hides, w, h);        /* the players have lights behind the car and before it */
    }
    scene_parts = parts & ~PART_FRONT;
    if (still_ < 0) scene_draw(w, h, a, &none);         /* no room for the copies: all of it, every time */
    if (still_ > 0) {
        float t = a->t; one = baked_ && !unshaded;       /* the car comes last: with the dark, at once */
        glColorMask(1, 1, 1, 1); glDepthMask(1); glClearColor(0, 0, 0, 1);
        if (hides || one) glClear(GL_COLOR_BUFFER_BIT | (k == K_NAV || k == K_PHONE ? GL_DEPTH_BUFFER_BIT : 0) | (scene_covers ? 0x8000 : 0));
        else if (scene_covers) glClear(0x8000);
        glColorMask(1, 1, 1, 0);
        glDisable(GL_DEPTH_TEST); glDepthMask(0); glEnable(GL_BLEND); RX = stRX; UY = stUY; now_.vp = stVp;
        if (hides) {
            view(w, h);
            if (k == K_RADIO) waves(stBody, stVp, t, 1);
            if (k == K_CONNECT) connect_lights(stBody, stVp, stEye, t, 1);
            if (k == K_MEDIA) media_lights(stBody, stVp, stEye, t, 1, -1);
            if (k == K_PHONE) { glDisable(GL_BLEND); glDepthMask(1); glEnable(GL_DEPTH_TEST); told(plain_); screen(stBody, stVp, 1, t); glDisable(GL_DEPTH_TEST); glDepthMask(0); glEnable(GL_BLEND); }
            if (k == K_NAV) { glEnable(GL_DEPTH_TEST); road(stBody, stVp, a->road, t, 1); pin(stBody, t, 1); glDisable(GL_DEPTH_TEST); glDepthMask(0); glEnable(GL_BLEND); }
            if (!one) {
                if (k == K_RADIO) waves_box(w, h);
                glViewport(0, 0, w, h); glBlendFunc(GL_ZERO, GL_SRC_COLOR); over(1); glDisable(GL_SCISSOR_TEST); } }
        if (one) { view(w, h); if (k == K_SOUND) sound_lights(stBody, stVp, t, 1); if (k == K_TEL) tel_lights(stBody, stVp, t, 1); }
        glViewport(0, 0, w, h); glDisable(GL_DEPTH_TEST);
        if (one) { lay(); dark = 1; }
        else { if (hides) glBlendFunc(GL_ONE, GL_ONE); else glDisable(GL_BLEND); over(0); glEnable(GL_BLEND); }
        view(w, h);
        if (k == K_SOUND && !one) sound_lights(stBody, stVp, t, 1);
        if (k == K_TEL && !one) tel_lights(stBody, stVp, t, 1);
        if (k == K_MEDIA) media_lights(stBody, stVp, stEye, t, 1, 1);
        glDepthMask(1); glColorMask(1, 1, 1, 1);
    }
    if (!unshaded && !dark) shade_over(row, w, h);
    glViewport(0, 0, w, h); glColorMask(1, 1, 1, 1); glEnable(GL_SCISSOR_TEST); glScissor(0, 0, w, 49 * h / 480); glClearColor(.018f, .022f, .032f, 1); glClear(GL_COLOR_BUFFER_BIT); glDisable(GL_SCISSOR_TEST);     /* the bar with the clock */
    seen_from(k, &was); scene_parts = parts; lamps_ = lit; calm = 0; size_ = 1; right_ = down_ = 0; return still_ > 0;
}

/* ---------- our own page: "My car" ---------- */
/* A design as its button shows it: the front wheel straight from the side, drawn unseen before the next picture, half as large and lighter. */
static void mini(int d) {
    enum { S = 128 }; static unsigned char big[S * S * 16], small[S * S * 3]; unsigned char light[256]; const Rims *r = d == own_ ? NULL : &rims[d], *was = worn_; const V3 *hubs = r ? r->hub : hub; int i, j, k, n = r ? r->n : nit; V3 c = hubs[1], eye; float C[3] = { .45f, .62f, 1.f };
    for (i = 1; i <= (r ? r->nhub : nhub); i++) if (hubs[i].x < c.x) c = hubs[i];
    eye = v3(c.x, c.y, 16); glViewport(0, 0, S * 2, S * 2); glScissor(0, 0, S * 2, S * 2); glEnable(GL_SCISSOR_TEST); glColorMask(1, 1, 1, 1); glDepthMask(1); glClearColor(.012f, .013f, .016f, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | (scene_covers ? 0x8000 : 0));
    glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDisable(GL_BLEND); glEnableVertexAttribArray(0); glEnableVertexAttribArray(1); glEnableVertexAttribArray(2); glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, tLamps); glActiveTexture(GL_TEXTURE0);
    memset(&now_, 0, sizeof now_); now_.vp = mul(persp(3.42f, 1, 14.5f, 16), look(eye, v3(c.x, c.y, 0), &RX, &UY)); now_.eye[0] = eye.x; now_.eye[1] = eye.y; now_.eye[2] = eye.z; for (i = 0; i < 3; i++) now_.rim[i] = (C[i] * .65f + .35f) * 1.6f;
    plain_ = pDay.p ? &pDay : pFast.p ? &pFast : &pCar; hall_ = 0; told(plain_); sides(0);     /* no farther than the middle of the car: the wheel of the other side is not to be seen through it */
    if (r) { worn_ = r; shod(0, r->it, n, ident(), 0); worn_ = was; }
    else for (i = 0; i < n; i++) if (it[i].wheel) { M4 h = ident(); glUniformMatrix4fv(cur->m, 1, GL_FALSE, h.m); attribs(it[i].vb); mat(it[i].col, it[i].k); solid(it[i].ib, it[i].count, h); }
    glDisable(GL_SCISSOR_TEST); glReadPixels(0, 0, S * 2, S * 2, GL_RGBA, GL_UNSIGNED_BYTE, big);
    for (i = 0; i < 256; i++) light[i] = (unsigned char)(powf(cl(i / 255.f * 1.15f), .72f) * 255 + .5f);
    for (j = 0; j < S; j++) for (i = 0; i < S; i++) for (k = 0; k < 3; k++) { const unsigned char *p = big + (j * S * 4 + i * 2) * 4 + k; small[(j * S + i) * 3 + k] = light[(p[0] + p[4] + p[S * 8] + p[S * 8 + 4]) / 4]; }
    glGenTextures(1, &tMini[d]); glBindTexture(GL_TEXTURE_2D, tMini[d]); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB, S, S, 0, GL_RGB, GL_UNSIGNED_BYTE, small); glGenerateMipmap(GL_TEXTURE_2D);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); }
/* as the paints look in the hall, in the order of PAINTS */
static const unsigned char SWATCH[][3] = { { 196, 199, 204 }, { 240, 242, 246 }, { 16, 17, 20 }, { 74, 78, 86 }, { 26, 60, 140 }, { 168, 20, 26 }, { 88, 58, 40 }, { 24, 74, 48 } };
static void choice(M4 px, const Anim *a, const Button *b, int i, float al, int set, const float *C) {
    float A = place(a, i), X = 400 + 348 * cosf(A), Y = RINGY + 74 * sinf(A), dep = (sinf(A) + 1) / 2, d = i - a->pos, u, R, o, s; int k; float f[3], r[3];
    d = fabsf(d - a->n * floorf(d / a->n + .5f)); u = cl(1 - d * 1.5f); R = 21 + dep * 6.5f + u * (b->text ? 14 : 12); o = al * (1 - .3f * ease(d, 1, 2) - .3f * ease(d, 2, 3) - .1f * ease(d, 3, 4)); if (o < .01f) return;
    for (k = 0; k < 3; k++) { static const float F[3] = { .118f, .133f, .165f }, ON[3] = { .19f, .28f, .5f }, L[3] = { .59f, .62f, .67f }, LON[3] = { .75f, .82f, 1 }; f[k] = F[k] + (ON[k] - F[k]) * u; r[k] = L[k] + (LON[k] - L[k]) * u; }
    if (b->paint) for (i = 0; i < (int)(sizeof PAINTS / sizeof *PAINTS); i++) if (!strcmp(PAINTS[i].name, b->paint)) for (k = 0; k < 3; k++) { f[k] = SWATCH[i][k] / 255.f; r[k] = .7f + .3f * u; }
    if (b->wheels) { f[0] = .10f; f[1] = .105f; f[2] = .12f; }
    if (u > 0) { M4 g = rect(X, Y, R + 34, R + 34); RX = v3(1, 0, 0); UY = v3(0, 1, 0); glow(v3(0, 0, 0), 1, C, 1); glBlendFunc(GL_ONE, GL_ONE); dyndraw(&pGlow, g, .85f * u * al); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); }
    flat(&pDisc, rect(X, Y, R + 1, R + 1), f[0], f[1], f[2], o); glUniform4f(pDisc.k, r[0], r[1], r[2], .55f + .45f * u); glUniform3f(pDisc.rim, R, 1.2f + u, 0); unit();
    if (b->wheels) { int d = rim_named(b->wheels); if (d < 0) d = own_;
        if (d >= 0 && tMini[d]) {       /* a round piece of its picture; how strong it is comes from the blending, so no program of its own is needed */
            for (k = 0; k < 48; k++) { float g = k * PI / 24, n = g + PI / 24; dput(v3(0, 0, 0), C, 1, 0, 0); dput(v3(cosf(g), sinf(g), 0), C, 1, cosf(g), -sinf(g)); dput(v3(cosf(n), sinf(n), 0), C, 1, cosf(n), -sinf(n)); }
            glBlendColor(0, 0, 0, o); glBlendFunc(GL_CONSTANT_ALPHA, GL_ONE_MINUS_CONSTANT_ALPHA); glBindTexture(GL_TEXTURE_2D, tMini[d]); dyndraw(&pStill, rect(X, Y, R - 1.5f - u, R - 1.5f - u), 1); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); } }
    if (b->icon) { s = R * 1.12f / 46; text(mul(px, mul(move(X, Y + 23 * s, 0), scale(s, s, 1))), b->icon, 2, 0, 0, 1, 1, 1, 1, o); }
    if (b->text) { s = R * .47f / 34; text(mul(px, mul(move(X, Y + 12 * s, 0), scale(s, s, 1))), b->text, 1, 0, 0, 1, 1, 1, 1, o); }
    if (set) tick(px, X, Y, R, al * (o / al > .75f ? 1 : .75f));
}
void scene_page(int w, int h, const Anim *car, const Anim *a, const Button *b, const Page *p) {
    static const From FAR_ = { { .45f, .62f, 1.f }, { -9.f, 3.3f, 7.f }, { -.05f, .62f, CZ }, 27 }, NEAR_ = { { .45f, .62f, 1.f }, { -4.55f, 1.f, 4.3f }, { -2.02f, .37f, .85f }, 27 }; From f = FAR_; float z = cl(p->near); static const Words none = { NULL, NULL, NULL, NULL, "", 0, 0, 0, NULL, 0, 0 };
    static const float D[3] = { .02f, .024f, .035f }; From was; int parts = scene_parts, i, k; float e = 1 - cl(fabsf(a->pos - floorf(a->pos + .5f)) * 1.7f), s = 27 / 34.f; M4 px = ident();
    z = z * z * (3 - 2 * z); for (i = 0; i < 3; i++) { f.eye[i] += (NEAR_.eye[i] - f.eye[i]) * z; f.at[i] += (NEAR_.at[i] - f.at[i]) * z; }
    memcpy(was.c, KIND[K_PLAIN].c, 12); memcpy(was.eye, KIND[K_PLAIN].eye, 12); memcpy(was.at, KIND[K_PLAIN].at, 12); was.fov = KIND[K_PLAIN].fov;
    seen_from(K_PLAIN, &f); calm = 1; down_ = -44; scene_parts &= ~PART_FRONT; scene_draw(w, h, car, &none); scene_parts = parts; calm = 0; down_ = 0; seen_from(K_PLAIN, &was);
    if (nprog < NPROG) return;          /* so early that not all shaders are there: the empty stage */
    glViewport(0, 0, w, h); glColorMask(1, 1, 1, 0); glDepthMask(0); glDisable(GL_DEPTH_TEST); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    px.m[0] = 1 / 400.f; px.m[5] = -1 / 240.f; px.m[12] = -1; px.m[13] = 1;
    shape(&pCol, SHADE, GL_TRIANGLES, px, D, 1); ring(px, 0, f.c, .8f);
    for (k = 0; k < 2; k++) for (i = 0; i < a->n; i++) { float q = sinf(place(a, i)), d = i - a->pos; d = fabsf(d - a->n * floorf(d / a->n + .5f)); if (q < 0 || (d < .7f) != k) continue; choice(px, a, &b[i], i, (k ? 1 : ease(q, 0, .25f)) * (1 - cl(p->faint)), i + 1 == p->active, f.c); }
    if (p->title) text(mul(px, mul(move(400, 400, 0), scale(s, s, 1))), p->title, 1, 0, 0, 1, 1, 1, 1, e);
    if (p->line) text(px, p->line, 0, 400, 422, 1, .71f, .73f, .78f, e);
    s = 24 / 34.f; if (p->head) text(mul(px, mul(move(400, 34, 0), scale(s, s, 1))), p->head, 1, 0, 0, 1, 1, 1, 1, 1);
    if (p->back) corner(px, p->back, 0);
    if (z > .2f) { glDepthMask(1); glColorMask(1, 1, 1, 1); return; }     /* it would lie on the car */
    if (pStill.p) { flat(&pStill, rect(730, 70, 54, 54), 1, 1, 1, .72f); glUniform1i(pStill.tex, 0); glBindTexture(GL_TEXTURE_2D, tQr); unit(); }
    text(px, "Free software", 0, 784, 150, 2, .93f, .94f, .97f, 1); text(px, "Never pay for it", 0, 784, 173, 2, .71f, .73f, .78f, 1);
    glDepthMask(1); glColorMask(1, 1, 1, 1);
}
