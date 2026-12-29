#include "scene.h"
#include "font.h"
#include <GLES2/gl2.h>
#include <GLES2/gl2ext.h>
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#ifndef GL_ETC1_RGB8_OES
#define GL_ETC1_RGB8_OES 0x8D64
#endif
#define CZ (-.335f)
#define PI 3.14159265f
long scene_gpu_bytes;

/* ---------- small maths, column-major as OpenGL wants it ---------- */
typedef struct { float m[16]; } M4;
typedef struct { float x, y, z; } V3;
static V3 v3(float x, float y, float z) { V3 r = { x, y, z }; return r; }
static M4 mul(M4 a, M4 b) { M4 r; int i, j; for (i = 0; i < 4; i++) for (j = 0; j < 4; j++) r.m[i * 4 + j] = a.m[j] * b.m[i * 4] + a.m[4 + j] * b.m[i * 4 + 1] + a.m[8 + j] * b.m[i * 4 + 2] + a.m[12 + j] * b.m[i * 4 + 3]; return r; }
static M4 ident(void) { M4 r; int i; for (i = 0; i < 16; i++) r.m[i] = i % 5 == 0; return r; }
static M4 move(float x, float y, float z) { M4 r = ident(); r.m[12] = x; r.m[13] = y; r.m[14] = z; return r; }
static M4 rotY(float a) { M4 r = ident(); r.m[0] = r.m[10] = cosf(a); r.m[2] = -sinf(a); r.m[8] = sinf(a); return r; }
static M4 rotZ(float a) { M4 r = ident(); r.m[0] = r.m[5] = cosf(a); r.m[1] = sinf(a); r.m[4] = -sinf(a); return r; }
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
static V3 pipe(int side, float t) {     /* a smooth line through five points */
    static const float c[5][3] = { { -3.12f, 1.02f, .5f }, { -2.95f, 1.12f, .52f }, { -2.6f, 1.1f, .47f }, { -2.2f, 1.12f, .48f }, { -1.85f, 1.05f, .4f } };
    float u = cl(t) * 4, o[3]; int i = (int)u, k; if (i > 3) i = 3; u -= i;
    for (k = 0; k < 3; k++) { float a = c[i ? i - 1 : 0][k], b = c[i][k], d = c[i + 1][k], e = c[i < 3 ? i + 2 : 4][k]; o[k] = .5f * (2 * b + (d - a) * u + (2 * a - 5 * b + 4 * d - e) * u * u + (3 * b - a - 3 * d + e) * u * u * u); }
    return v3(o[0], o[1], o[2] * side + CZ);
}
static void tube(List *l, int side, float r) {
    int i, j; V3 a[11], b[11], na[11], nb[11];
    for (i = 0; i <= 30; i++) { V3 c = pipe(side, i / 30.f), d = norm(sub(pipe(side, (i + 1) / 30.f), pipe(side, (i - 1) / 30.f))), s = norm(cross(d, v3(0, 1, 0))), u = cross(s, d);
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
static const char *VS_CAR = "attribute highp vec3 p;attribute vec3 n;attribute vec2 u;uniform highp mat4 m,vp;uniform highp vec3 eye;varying vec3 N,V;varying vec2 T;"
    "void main(){highp vec4 w=m*vec4(p,1.);N=(m*vec4(n,0.)).xyz;V=normalize(eye-w.xyz);T=u;gl_Position=vp*w;}";
/* One material for everything: colour (or picture), how metallic, how glossy. The
 * studio's lamps are worked out, not looked up: a long one above, one at each side. */
static const char *FS_CAR = PREC "varying vec3 N,V;varying vec2 T;uniform sampler2D tex;uniform vec4 col;uniform vec4 k;uniform vec3 rim;"
    "void main(){vec3 v=normalize(V),n=normalize(N);float a=dot(n,v);if(a<0.){n=-n;a=-a;}vec3 r=reflect(-v,n);"
    "vec3 b=col.rgb;if(k.z>.5)b*=texture2D(tex,T).rgb;"
    "float top=smoothstep(.55,.90,r.y);float side=smoothstep(.26,0.,abs(r.y-.30))*smoothstep(.25,.85,abs(r.x));"
    "float env=.07+1.35*top+1.05*side+.34*smoothstep(-.05,.55,r.y);"
    "float d=.26+.12*n.y+.85*max(dot(n,vec3(-.352,.704,-.616)),0.);vec3 dd=vec3(d)+rim*(.30*max(dot(n,vec3(.291,.388,.874)),0.));"
    "float f=1.-a;f=f*f;f=.05+.6*f*f;"
    "vec3 c=b*dd*(1.-.55*k.x)+env*k.y*mix(vec3(f),b*.62+f*.5,k.x)+b*k.w;gl_FragColor=vec4(c,col.a);}";
static const char *VS_FLAT = "attribute highp vec3 p;attribute vec3 n;attribute vec2 u;uniform highp mat4 m;varying vec2 T;varying vec3 A;void main(){T=u;A=n;gl_Position=m*vec4(p,1.);}";
static const char *FS_BEAM = PREC "varying vec2 T;varying vec3 A;uniform vec4 col;void main(){float g=T.y<.25?mix(1.,.27,1.-T.y*4.):1.-(T.y-.25)/.75;gl_FragColor=vec4(col.rgb*(A.x*g*col.a),0.);}";
static const char *FS_GLOW = PREC "varying vec2 T;uniform vec4 col;void main(){float g=1.-min(1.,length(T));gl_FragColor=vec4(col.rgb*(g*g*col.a),0.);}";
static const char *FS_BACK = PREC "varying vec2 T;uniform vec4 col;void main(){float g=1.-min(1.,length(T));gl_FragColor=vec4(vec3(.018,.022,.032)+col.rgb*(g*.26),1.);}";
static const char *FS_FLOOR = PREC "varying vec2 T;uniform vec4 col;void main(){float q=dot(T,T)*576.;float r=sqrt(q);float sh=1.-smoothstep(1.2,3.9,r);"
    "vec3 c=col.rgb*(.035+.13*exp(-q*.0143))*(1.-.6*sh);gl_FragColor=vec4(c,(.88-.12*exp(-q*.0714))*(1.-smoothstep(15.,23.,r)));}";
static const char *FS_TEXT = PREC "varying vec2 T;uniform vec4 col;uniform sampler2D tex;void main(){gl_FragColor=vec4(col.rgb,col.a*texture2D(tex,T).r);}";
static const char *FS_COL = PREC "varying vec2 T;varying vec3 A;uniform vec4 col;void main(){gl_FragColor=vec4(col.rgb,col.a*A.x);}";
typedef struct { GLuint p; GLint m, vp, eye, col, k, rim, tex; } Prog;
static Prog pCar, pBeam, pGlow, pBack, pFloor, pText, pCol;
static GLuint shader(GLenum t, const char *s, char *err, int n) { GLuint o = glCreateShader(t); GLint ok = 0; glShaderSource(o, 1, &s, NULL); glCompileShader(o); glGetShaderiv(o, GL_COMPILE_STATUS, &ok); if (!ok) { char l[200] = ""; glGetShaderInfoLog(o, sizeof l, NULL, l); snprintf(err, n, "shader: %.150s", l); glDeleteShader(o); return 0; } return o; }
static int prog(Prog *g, const char *v, const char *f, char *err, int n) {
    GLuint a = shader(GL_VERTEX_SHADER, v, err, n), b = a ? shader(GL_FRAGMENT_SHADER, f, err, n) : 0; GLint ok = 0;
    if (!b) { if (a) glDeleteShader(a); return 0; }
    g->p = glCreateProgram(); glAttachShader(g->p, a); glAttachShader(g->p, b); glBindAttribLocation(g->p, 0, "p"); glBindAttribLocation(g->p, 1, "n"); glBindAttribLocation(g->p, 2, "u"); glLinkProgram(g->p); glDeleteShader(a); glDeleteShader(b);
    glGetProgramiv(g->p, GL_LINK_STATUS, &ok); if (!ok) { snprintf(err, n, "shaders do not link"); return 0; }
#define L(x) g->x = glGetUniformLocation(g->p, #x)
    L(m); L(vp); L(eye); L(col); L(k); L(rim); L(tex); return 1;
#undef L
}

/* ---------- what is on the graphics chip ---------- */
typedef struct { GLuint vb, ib; int first, count, glass; float col[4], k[4]; } Item;
static Item it[40]; static int nit; static GLuint buf[40]; static int nbuf;
static GLuint tCar, tFont, vBon, vEng[NENG], vBeam, vUnit, vRing; static int cBon, cEng[NENG], cBeam, cRing;
static GLuint vbo(GLenum t, const void *d, long n) { GLuint b; glGenBuffers(1, &b); glBindBuffer(t, b); glBufferData(t, n, d, GL_STATIC_DRAW); buf[nbuf++] = b; scene_gpu_bytes += n; return b; }
static GLuint list(List *l, int *n) { GLuint b = l->n ? vbo(GL_ARRAY_BUFFER, l->v, (long)l->n * sizeof(Vtx)) : 0; *n = l->n; free(l->v); memset(l, 0, sizeof *l); return b; }
static void set4(float *d, float a, float b, float c, float e) { d[0] = a; d[1] = b; d[2] = c; d[3] = e; }
static const float PAINT[4] = { .80f, .82f, .84f, 1 }, PAINTK[4] = { .55f, 1.f, 1, 0 };
/* k: metallic, glossy, has the picture, own light */
static void material(Item *i, const char *part, const char *m) {
    set4(i->col, 1, 1, 1, 1); set4(i->k, .05f, .25f, 1, 0);
    if (strstr(m, "Paint")) { memcpy(i->col, PAINT, 16); memcpy(i->k, PAINTK, 16); }
    else if (strstr(m, "Windows")) { set4(i->col, .03f, .035f, .045f, strcmp(part, "Frontlight") ? .72f : .14f); set4(i->k, .1f, 1.3f, 0, 0); i->glass = 1; }
    else if (strstr(m, "Alloy")) set4(i->k, .7f, .9f, 1, 0);
    else if (strstr(m, "Brake")) set4(i->k, .5f, .6f, 1, 0);
    else if (strstr(m, "Tyre")) set4(i->k, 0, .12f, 1, 0);
    else if (strstr(m, "Exhaust")) { set4(i->col, .8f, .83f, .85f, 1); set4(i->k, 1, 1.2f, 0, 0); }
    else if (strstr(m, "Grill")) { set4(i->col, .58f, .61f, .64f, 1); set4(i->k, 1, .9f, 0, 0); }
    else if (strstr(m, "Rear_L")) set4(i->k, 0, .9f, 1, .55f);
}
#define RINGN 64
int scene_init(Car *c, char *err, int errlen) {
    int i, j, k; List body = { 0 }, bon = { 0 }, e[NENG], b = { 0 }; Vtx q[6 * 4]; static const float un[4][2] = { { -1, -1 }, { 1, -1 }, { -1, 1 }, { 1, 1 } };
    memset(e, 0, sizeof e); oom = 0; nit = nbuf = 0; scene_gpu_bytes = 0;
    if (!prog(&pCar, VS_CAR, FS_CAR, err, errlen) || !prog(&pBeam, VS_FLAT, FS_BEAM, err, errlen) || !prog(&pGlow, VS_FLAT, FS_GLOW, err, errlen) || !prog(&pBack, VS_FLAT, FS_BACK, err, errlen) ||
        !prog(&pFloor, VS_FLAT, FS_FLOOR, err, errlen) || !prog(&pText, VS_FLAT, FS_TEXT, err, errlen) || !prog(&pCol, VS_FLAT, FS_COL, err, errlen)) return 0;
    for (i = 0; i < c->nm; i++) {
        Mesh *m = &c->m[i]; GLuint vb = vbo(GL_ARRAY_BUFFER, m->v, (long)m->nv * sizeof(Vtx)), ib = vbo(GL_ELEMENT_ARRAY_BUFFER, m->ix, (long)m->ni * 2);
        for (j = 0; j < m->nsub && nit < 38; j++) {
            Sub *s = &m->sub[j]; Item *o = &it[nit];
            if (i == 0 && j == 0) {     /* the painted body: split in body and bonnet */
                for (k = s->first; k + 2 < s->first + s->count; k += 3) { const Vtx *t[3]; t[0] = &m->v[m->ix[k]]; t[1] = &m->v[m->ix[k + 1]]; t[2] = &m->v[m->ix[k + 2]]; cut(t, &body, &bon); }
                memset(o, 0, sizeof *o); o->count = -1; material(o, s->part, s->mat); nit++; continue;
            }
            memset(o, 0, sizeof *o); o->vb = vb; o->ib = ib; o->first = s->first; o->count = s->count; material(o, s->part, s->mat); nit++;
        }
    }
    engine(e);
    for (i = 0; i < 150; i++) {         /* the light beams behind */
        float a = i * 2.399963f, R = 20 + (i * 37 % 30) / 10.f, w = (.05f + (i * 31 % 4) * .035f) / 2, o = .05f + (i * 73 % 50) / 260.f; V3 at = v3(R * cosf(a), 0, R * sinf(a)), s = v3(-sinf(a) * w, 0, cosf(a) * w), n = v3(o * 3, 0, 0); if (n.x > 1) n.x = 1;
        for (k = 0; k < 6; k++) { static const int g[6] = { 0, 1, 2, 1, 3, 2 }; int x = g[k] & 1, y = g[k] >> 1; push(&b, v3(at.x + s.x * (x ? 1 : -1), y ? 8.9f : -.1f, at.z + s.z * (x ? 1 : -1)), n, (float)x, (float)y); }
    }
    if (oom) { free(body.v); free(bon.v); free(b.v); for (i = 0; i < NENG; i++) free(e[i].v); snprintf(err, errlen, "out of memory (engine)"); return 0; }
    for (i = 0; i < nit; i++) if (it[i].count == -1) it[i].vb = list(&body, &it[i].count);
    vBon = list(&bon, &cBon); for (i = 0; i < NENG; i++) vEng[i] = list(&e[i], &cEng[i]); vBeam = list(&b, &cBeam);
    memset(q, 0, sizeof q); for (i = 0; i < 4; i++) { q[i].p[0] = q[i].u[0] = un[i][0]; q[i].p[1] = q[i].u[1] = un[i][1]; } vUnit = vbo(GL_ARRAY_BUFFER, q, 4 * sizeof(Vtx));
    for (i = 0; i <= RINGN; i++) { float a = i * PI / RINGN; int s; for (s = 0; s < 2; s++) { float r = s ? 1.9f : 0; push(&b, v3(400 + (348 + r) * cosf(a), 276 + (74 + r) * sinf(a), 0), v3(1, 0, 0), 0, 0); } }
    vRing = list(&b, &cRing);
    glGenTextures(1, &tCar); glBindTexture(GL_TEXTURE_2D, tCar); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
    while (glGetError()) ;
    glCompressedTexImage2D(GL_TEXTURE_2D, 0, GL_ETC1_RGB8_OES, c->tw, c->th, 0, c->tbytes, c->etc1); scene_gpu_bytes += c->tbytes;
    if ((i = glGetError())) { snprintf(err, errlen, "the car's picture was refused (0x%x)", i); return 0; }
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glGenTextures(1, &tFont); glBindTexture(GL_TEXTURE_2D, tFont); glTexImage2D(GL_TEXTURE_2D, 0, GL_LUMINANCE, FONT_W, FONT_H, 0, GL_LUMINANCE, GL_UNSIGNED_BYTE, font_px); scene_gpu_bytes += FONT_W * FONT_H;
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    if ((i = glGetError())) { snprintf(err, errlen, "the graphics chip is out of memory (0x%x)", i); return 0; }
    return 1;
}
void scene_free(void) {
#define DROP(x) do { if (x.p) glDeleteProgram(x.p); memset(&x, 0, sizeof x); } while (0)
    if (nbuf) glDeleteBuffers(nbuf, buf);
    if (tCar) glDeleteTextures(1, &tCar);
    if (tFont) glDeleteTextures(1, &tFont);
    DROP(pCar); DROP(pBeam); DROP(pGlow); DROP(pBack); DROP(pFloor); DROP(pText); DROP(pCol);
    nbuf = nit = 0; tCar = tFont = 0;
}

/* ---------- a frame ---------- */
static void attribs(GLuint vb) { glBindBuffer(GL_ARRAY_BUFFER, vb); glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 24, (void *)0); glVertexAttribPointer(1, 3, GL_BYTE, GL_TRUE, 24, (void *)12); glVertexAttribPointer(2, 2, GL_FLOAT, GL_FALSE, 24, (void *)16); }
static void mat(const float *col, const float *k) { glUniform4fv(pCar.col, 1, col); glUniform4fv(pCar.k, 1, k); }
static void car(M4 M, float op, int glass) {
    int i; M4 h; static const float kE[NENG][8] = { { .10f, .11f, .125f, 1, .3f, .55f, 0, 0 }, { .03f, .032f, .036f, 1, 0, .1f, 0, 0 }, { .62f, .65f, .68f, 1, .95f, 1.1f, 0, 0 }, { .75f, .06f, .10f, 1, 0, .6f, 0, .1f }, { .85f, .80f, .62f, 1, 0, .5f, 0, .05f } };
    glUniformMatrix4fv(pCar.m, 1, GL_FALSE, M.m);
    for (i = 0; i < nit; i++) if (it[i].glass == glass) { attribs(it[i].vb); mat(it[i].col, it[i].k);
        if (it[i].ib) { glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, it[i].ib); glDrawElements(GL_TRIANGLES, it[i].count, GL_UNSIGNED_SHORT, (void *)(long)(it[i].first * 2)); } else glDrawArrays(GL_TRIANGLES, 0, it[i].count); }
    if (glass) return;
    h = mul(M, mul(move(-1.45f, 1.47f, 0), mul(rotZ(-op * .98f), move(1.45f, -1.47f, 0))));
    glUniformMatrix4fv(pCar.m, 1, GL_FALSE, h.m); attribs(vBon); mat(PAINT, PAINTK); glDrawArrays(GL_TRIANGLES, 0, cBon);
    if (op > .001f) { glUniformMatrix4fv(pCar.m, 1, GL_FALSE, M.m); for (i = 0; i < NENG; i++) if (cEng[i]) { attribs(vEng[i]); mat(kE[i], kE[i] + 4); glDrawArrays(GL_TRIANGLES, 0, cEng[i]); } }
}
static void flat(Prog *p, M4 m, float r, float g, float b, float a) { glUseProgram(p->p); glUniformMatrix4fv(p->m, 1, GL_FALSE, m.m); glUniform4f(p->col, r, g, b, a); }
static M4 rect(float x, float y, float hw, float hh) { M4 r = ident(); r.m[0] = hw / 400; r.m[5] = -hh / 240; r.m[12] = x / 400 - 1; r.m[13] = 1 - y / 240; return r; }
static void unit(void) { attribs(vUnit); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); }
#define MAXCH 96
static float text(M4 m, const char *s, int bold, float x, float y, int align, float r, float g, float b, float a) {
    static Vtx v[MAXCH * 6]; int n = 0, i, k; float w = 0; const char *p; const int ng = sizeof font_glyph / sizeof *font_glyph; static const int o[6] = { 0, 1, 2, 1, 3, 2 };
#define KEY(c) (bold == 2 ? 256 : (bold ? 128 : 0) + (((unsigned char)(c) < 32 || (unsigned char)(c) > 126) ? '?' : (c)))
    for (p = s; *p; p++) for (i = 0; i < ng; i++) if (font_glyph[i].k == KEY(*p)) w += font_glyph[i].adv;
    x -= align == 1 ? w / 2 : align == 2 ? w : 0;
    for (p = s; *p && n < MAXCH; p++) for (i = 0; i < ng; i++) if (font_glyph[i].k == KEY(*p)) { const Glyph *q = &font_glyph[i];
        for (k = 0; k < 6; k++) { Vtx *t = &v[n * 6 + k]; int cx = o[k] & 1, cy = o[k] >> 1; memset(t, 0, sizeof *t); t->p[0] = x + q->l + cx * q->w; t->p[1] = y + q->t + cy * q->h; t->u[0] = (q->x + cx * q->w) / (float)FONT_W; t->u[1] = (q->y + cy * q->h) / (float)FONT_H; }
        x += q->adv; n++; break; }
#undef KEY
    if (!n) return w;
    flat(&pText, m, r, g, b, a); glUniform1i(pText.tex, 0); glBindTexture(GL_TEXTURE_2D, tFont); glBindBuffer(GL_ARRAY_BUFFER, 0);
    glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 24, v[0].p); glVertexAttribPointer(1, 3, GL_BYTE, GL_TRUE, 24, v[0].n); glVertexAttribPointer(2, 2, GL_FLOAT, GL_FALSE, 24, v[0].u);
    glDrawArrays(GL_TRIANGLES, 0, n * 6); return w;
}
/* stage 1: the car. 2: with the mirrored floor and the lights. 3: with the bonnet, the engine and the camera. */
void scene_draw(int w, int h, float t, int stage, const char *title, const char *line, const char *right, const char *left) {
    static const float C[3] = { .84f, .87f, .92f };
    float op = 0, z = 0, th, fov; M4 body, mir, vp, px = ident(), base; V3 eye, at, rx, uy; int i;
    float cyc = stage == 3 ? fmodf(t, 15.f) : 0;
    if (stage == 3) { op = ease(cyc, 1.2f, 2.6f) * (1 - ease(cyc, 11.4f, 12.6f)); z = ease(cyc, .3f, 2.4f) * (1 - ease(cyc, 11.6f, 13.8f)); }
    th = (215 + (stage == 3 ? 360 * ease(cyc, 12.2f, 15.f) : t * 36)) * PI / 180;
    base = mul(rotY(th), move(-.165f, 0, -CZ)); body = base; mir = ident(); mir.m[5] = -1; mir = mul(mir, body);
    {   V3 hp = v3(0, 2.55f, -15.2f), hl = v3(0, .62f, 0), p = v3(-8.6f - .165f, 4.6f, 6.f - CZ), q = v3(-1.25f - .165f, .72f, 0); float a = 215 * PI / 180, A0, R0, A1, R1, d, A, R, Y;
        p = v3(p.x * cosf(a) + p.z * sinf(a), p.y, p.z * cosf(a) - p.x * sinf(a)); q = v3(q.x * cosf(a) + q.z * sinf(a), q.y, q.z * cosf(a) - q.x * sinf(a));
        A0 = atan2f(hp.x, hp.z); R0 = sqrtf(hp.x * hp.x + hp.z * hp.z); A1 = atan2f(p.x, p.z); R1 = sqrtf(p.x * p.x + p.z * p.z); d = A1 - A0; d -= 2 * PI * floorf(d / (2 * PI) + .5f);
        A = A0 + d * z + z * .035f * sinf(t * .8f); R = R0 + (R1 - R0) * z; Y = hp.y + (p.y - hp.y) * z + z * .1f * sinf(t * .55f);
        eye = v3(R * sinf(A), Y, R * cosf(A)); at = v3(hl.x + (q.x - hl.x) * z, hl.y + (q.y - hl.y) * z, hl.z + (q.z - hl.z) * z); fov = 24 + 4 * z; }
    vp = mul(persp(fov, (float)w / h, 3.f, 60.f), look(eye, at, &rx, &uy));
    px.m[0] = 1 / 400.f; px.m[5] = -1 / 240.f; px.m[12] = -1; px.m[13] = 1;

    glViewport(0, 0, w, h); glColorMask(1, 1, 1, 1); glDepthMask(1); glClearColor(.02f, .024f, .035f, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT); glColorMask(1, 1, 1, 0);
    glEnableVertexAttribArray(0); glEnableVertexAttribArray(1); glEnableVertexAttribArray(2); glDisable(GL_CULL_FACE); glActiveTexture(GL_TEXTURE0);
    if (stage >= 2) { glDisable(GL_DEPTH_TEST); glDepthMask(0); glDisable(GL_BLEND); flat(&pBack, rect(400, 205, 450, 450), C[0], C[1], C[2], 1); unit(); glDepthMask(1); }
    glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDisable(GL_BLEND);
#define CAR() (glUseProgram(pCar.p), glUniformMatrix4fv(pCar.vp, 1, GL_FALSE, vp.m), glUniform3f(pCar.eye, eye.x, eye.y, eye.z), glUniform3f(pCar.rim, C[0] * 1.6f, C[1] * 1.6f, C[2] * 1.6f), glUniform1i(pCar.tex, 0), glBindTexture(GL_TEXTURE_2D, tCar))
    if (stage >= 2) {
        M4 f; CAR(); car(mir, op, 0);
        glDepthMask(0); glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE); flat(&pBeam, vp, C[0], C[1], C[2], .34f); attribs(vBeam); glDrawArrays(GL_TRIANGLES, 0, cBeam);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); f = ident(); f.m[0] = 24; f.m[5] = 0; f.m[6] = 24; f.m[10] = 0; f.m[9] = 1; flat(&pFloor, mul(vp, f), C[0], C[1], C[2], 1); unit(); glDepthMask(1); glDisable(GL_BLEND);
    }
    CAR(); car(body, op, 0);
    glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(0); car(body, op, 1);
    if (op > .01f) {                    /* the engine runs */
        glBlendFunc(GL_ONE, GL_ONE);
        for (i = 0; i < 14; i++) { int s = i < 7 ? 1 : -1; float u = fmodf(t * .55f + (i % 7) / 7.f, 1.f), o = op * sinf(u * PI) * .95f, q = .11f; V3 p = pipe(s, s > 0 ? 1 - u : u); M4 g = ident(); float X = p.x, Y = p.y + .03f, Z = p.z;
            g.m[0] = rx.x * q; g.m[1] = rx.y * q; g.m[2] = rx.z * q; g.m[4] = uy.x * q; g.m[5] = uy.y * q; g.m[6] = uy.z * q;
            g.m[12] = body.m[0] * X + body.m[4] * Y + body.m[8] * Z + body.m[12]; g.m[13] = body.m[1] * X + body.m[5] * Y + body.m[9] * Z + body.m[13]; g.m[14] = body.m[2] * X + body.m[6] * Y + body.m[10] * Z + body.m[14];
            if (s > 0) flat(&pGlow, mul(vp, g), .30f, .71f, 1.f, o); else flat(&pGlow, mul(vp, g), 1.f, .48f, .16f, o);
            unit(); }
        {   M4 l = ident(); float q = .0034f; l.m[0] = 0; l.m[2] = q; l.m[4] = -q; l.m[5] = 0; l.m[10] = 0; l.m[12] = -2.38f; l.m[13] = 1.192f; l.m[14] = CZ;   /* lies on the cover, read from the front */
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); text(mul(vp, mul(body, l)), "V6 TDI", 1, 0, 0, 1, .92f, .94f, .96f, op); }
    }
    glDisable(GL_DEPTH_TEST); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    if (stage >= 2) { flat(&pCol, px, .92f, .94f, .97f, .34f); attribs(vRing); glDrawArrays(GL_TRIANGLE_STRIP, 0, cRing);
        for (i = 3; i > 0; i--) { static const float R[4] = { 0, 33, 35, 62 }, L[4][4] = { { 0 }, { .36f, .38f, .41f, 1 }, { .92f, .94f, .97f, 1 }, { .84f, .87f, .92f, .30f } }; M4 d = rect(400, 350, 1, 1); int s; static Vtx v[50];
            if (i == 3) { glBlendFunc(GL_ONE, GL_ONE); flat(&pGlow, rect(400, 350, R[3], R[3]), L[3][0], L[3][1], L[3][2], L[3][3]); unit(); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); continue; }
            for (s = 0; s < 50; s++) { memset(&v[s], 0, sizeof *v); v[s].n[0] = 127; if (s) { v[s].p[0] = R[i] * cosf((s - 1) * PI / 24); v[s].p[1] = R[i] * sinf((s - 1) * PI / 24); } }
            flat(&pCol, d, L[i][0], L[i][1], L[i][2], L[i][3]); glBindBuffer(GL_ARRAY_BUFFER, 0); glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 24, v[0].p); glVertexAttribPointer(1, 3, GL_BYTE, GL_TRUE, 24, v[0].n); glVertexAttribPointer(2, 2, GL_FLOAT, GL_FALSE, 24, v[0].u); glDrawArrays(GL_TRIANGLE_FAN, 0, 50); }
        text(px, "c", 2, 400, 373, 1, 1, 1, 1, 1); }
    text(px, title, 1, 400, 424, 1, 1, 1, 1, 1); text(px, line, 0, 400, 452, 1, .68f, .71f, .76f, 1); text(px, left, 0, 24, 36, 0, .84f, .85f, .88f, 1); text(px, right, 1, 776, 42, 2, 1, 1, 1, 1);
    glDepthMask(1); glColorMask(1, 1, 1, 1);
}
