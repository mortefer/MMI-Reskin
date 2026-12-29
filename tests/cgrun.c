/* Runs the unit's own shader compiler (libcgdrv.so, QNX, ARM) on an ARM Linux, to check our
 * shaders with it: cgrun <libcgdrv.so> <file.vert|file.frag>... The library is the unit's: not in here. */
#define _GNU_SOURCE
#include <dlfcn.h>
#include <elf.h>
#include <errno.h>
#include <math.h>
#include <stdarg.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/mman.h>
static char *base; static Elf32_Sym *sy; static const char *st;
/* QNX's C library where it differs from Linux's */
static char qout[512], qin[512], qerr[512]; static int threaded = 0; static short ct[257], lo[257], up[257]; static const short *pct = ct + 1, *plo = lo + 1, *pup = up + 1;
static int q_vfprintf(void *f, const char *s, va_list a) { (void)f; return vfprintf(stderr, s, a); }
static int q_fprintf(void *f, const char *s, ...) { va_list a; int r; va_start(a, s); r = q_vfprintf(f, s, a); va_end(a); return r; }
static int q_fputs(const char *s, void *f) { (void)f; return fputs(s, stderr); }
static int q_fputc(int c, void *f) { (void)f; return fputc(c, stderr); }
static size_t q_fwrite(const void *p, size_t s, size_t n, void *f) { (void)f; return fwrite(p, s, n, stderr); }
static int q_zero(void) { return 0; }
static void q_exit(int c) { fprintf(stderr, "compiler called exit(%d)\n", c); exit(3); }
static size_t q_stack(void) { return 1 << 20; }
static short q_dtest(double *d) { return isnan(*d) ? 2 : isinf(*d) ? 1 : *d == 0 ? 0 : isnormal(*d) ? -1 : -2; }
static short q_fdtest(float *d) { return isnan(*d) ? 2 : isinf(*d) ? 1 : *d == 0 ? 0 : isnormal(*d) ? -1 : -2; }
static double q_sin(double x, unsigned q) { switch (q & 3) { case 0: return sin(x); case 1: return cos(x); case 2: return -sin(x); } return -cos(x); }
static double q_log(double x, int d) { return d ? log10(x) : log(x); }
static size_t nv_copy(char *d, const char *s, size_t n) { strncpy(d, s, n); return 0; }
static int q_mprotect(void) { return 0; }
int q_setjmp(int *); void q_longjmp(int *, int);
__asm__(".arm\n.global q_setjmp\nq_setjmp: stmia r0,{r4-r11,sp,lr}\n mov r0,#0\n bx lr\n.global q_longjmp\nq_longjmp: ldmia r0,{r4-r11,sp,lr}\n movs r0,r1\n moveq r0,#1\n bx lr\n");
static void missing(void) { fprintf(stderr, "a function that is not there was called\n"); exit(4); }
extern void __aeabi_f2lz(void), __aeabi_f2ulz(void), __aeabi_uidiv(void), __aeabi_d2ulz(void), __aeabi_uidivmod(void), __aeabi_d2lz(void), __aeabi_uldivmod(void), __aeabi_ldivmod(void), __aeabi_idivmod(void), __aeabi_idiv(void);     /* from libgcc */
static const struct { const char *n; void *p; } shim[] = {
    { "_Stdout", qout }, { "_Stdin", qin }, { "_Stderr", qerr }, { "_Multi_threaded", &threaded }, { "_Ctype", &pct }, { "_Tolotab", &plo }, { "_Touptab", &pup },
    { "vfprintf", q_vfprintf }, { "fprintf", q_fprintf }, { "fputs", q_fputs }, { "fputc", q_fputc }, { "fwrite", q_fwrite }, { "fflush", q_zero }, { "feof", q_zero }, { "fgetc", q_zero }, { "fread", q_zero }, { "fclose", q_zero }, { "fopen64", q_zero }, { "fseek", q_zero }, { "ftell", q_zero },
    { "exit", q_exit }, { "__stackavail", q_stack }, { "_Dtest", q_dtest }, { "_FDtest", q_fdtest }, { "_Sin", q_sin }, { "_Log", q_log }, { "__get_errno_ptr", __errno_location }, { "mprotect", q_mprotect },
    { "_setjmp", q_setjmp }, { "siglongjmp", q_longjmp }, { "__sigjmp_prolog", q_zero },
    { "__aeabi_f2lz", __aeabi_f2lz }, { "__aeabi_f2ulz", __aeabi_f2ulz }, { "__aeabi_uidiv", __aeabi_uidiv }, { "__aeabi_d2ulz", __aeabi_d2ulz }, { "__aeabi_uidivmod", __aeabi_uidivmod }, { "__aeabi_d2lz", __aeabi_d2lz }, { "__aeabi_uldivmod", __aeabi_uldivmod }, { "__aeabi_ldivmod", __aeabi_ldivmod }, { "__aeabi_idivmod", __aeabi_idivmod }, { "__aeabi_idiv", __aeabi_idiv },
    { "NvOsAlloc", malloc }, { "NvOsFree", free }, { "NvOsRealloc", realloc }, { "NvOsMemcpy", memcpy }, { "NvOsMemset", memset }, { "NvOsStrlen", strlen }, { "NvOsStrcmp", strcmp }, { "NvOsStrncmp", strncmp }, { "NvOsStrncpy", nv_copy }, { "NvOsSnprintf", snprintf }, { "NvUStrtol", strtol }, { "NvUStrstr", strstr } };
static uint32_t find(int i) {
    const char *n = st + sy[i].st_name; unsigned k; void *p;
    if (sy[i].st_shndx) return (uint32_t)base + sy[i].st_value;
    for (k = 0; k < sizeof shim / sizeof *shim; k++) if (!strcmp(shim[k].n, n)) return (uint32_t)shim[k].p;
    if ((p = dlsym(RTLD_DEFAULT, n))) return (uint32_t)p;
    fprintf(stderr, "missing: %s\n", n); return (uint32_t)missing;
}
static void rel(Elf32_Rel *r, int bytes) {
    for (; bytes > 0; bytes -= sizeof *r, r++) { uint32_t *w = (uint32_t *)(base + r->r_offset);
        switch (ELF32_R_TYPE(r->r_info)) { case R_ARM_RELATIVE: *w += (uint32_t)base; break; case R_ARM_ABS32: *w += find(ELF32_R_SYM(r->r_info)); break; case R_ARM_GLOB_DAT: case R_ARM_JUMP_SLOT: *w = find(ELF32_R_SYM(r->r_info)); break; default: fprintf(stderr, "reloc?\n"); exit(2); } }
}
static void *sym(const char *n) { int i; for (i = 1; i < 200; i++) if (sy[i].st_shndx && !strcmp(st + sy[i].st_name, n)) return base + sy[i].st_value; fprintf(stderr, "no %s\n", n); exit(2); }
static char *slurp(const char *f, long *n) { FILE *h = fopen(f, "rb"); char *b; if (!h) { perror(f); exit(2); } fseek(h, 0, SEEK_END); *n = ftell(h); rewind(h); b = calloc(1, *n + 1); if (fread(b, 1, *n, h) != (size_t)*n) exit(2); fclose(h); return b; }
int main(int c, char **v) {
    long n; char *d = slurp(v[1], &n); Elf32_Ehdr *e = (void *)d; Elf32_Phdr *p = (void *)(d + e->e_phoff); Elf32_Dyn *y = NULL; int i, bad = 0; uint32_t t[40] = { 0 }, *init;
    static const char *kind[] = { "?", "vertex", "fragment" }; int types = getenv("TYPES") ? atoi(getenv("TYPES")) : 0, prof = getenv("PROF") ? atoi(getenv("PROF")) : 1;
    base = mmap(NULL, 0x500000, PROT_READ | PROT_WRITE | PROT_EXEC, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    for (i = 0; i < e->e_phnum; i++) { if (p[i].p_type == PT_LOAD) memcpy(base + p[i].p_vaddr, d + p[i].p_offset, p[i].p_filesz); if (p[i].p_type == PT_DYNAMIC) y = (void *)(base + p[i].p_vaddr); }
    for (i = 0; i < 256; i++) { int s = 0; if (i < 128) { if (i >= 'A' && i <= 'Z') s |= 2; if (i >= 'a' && i <= 'z') s |= 16; if (i >= '0' && i <= '9') s |= 32; if (i == ' ') s |= 4; if ((i >= 9 && i <= 13)) s |= 64; else if (i < 32 || i == 127) s |= 128; if (i > 32 && i < 127 && !(s & 50)) s |= 8; if (strchr("0123456789abcdefABCDEF", i) && i) s |= 1; }
        ct[i + 1] = s; lo[i + 1] = i >= 'A' && i <= 'Z' ? i + 32 : i; up[i + 1] = i >= 'a' && i <= 'z' ? i - 32 : i; }
    lo[0] = up[0] = -1;
    for (; y->d_tag; y++) if (y->d_tag < 40) t[y->d_tag] = y->d_un.d_val;
    sy = (void *)(base + t[DT_SYMTAB]); st = base + t[DT_STRTAB]; rel((void *)(base + t[DT_REL]), t[DT_RELSZ]); rel((void *)(base + t[DT_JMPREL]), t[DT_PLTRELSZ]); __builtin___clear_cache(base, base + 0x500000);
    init = (void *)(base + t[DT_INIT_ARRAY]); for (i = 0; i < (int)t[DT_INIT_ARRAYSZ] / 4; i++) if (init[i] && init[i] != ~0u) ((void (*)(void))init[i])();
    void **(*create)(void) = sym("CgDrv_Create"); int (*compile)(void *, int, int, const char *, int, void *, void *) = sym("CgDrv_Compile"); void (*bin)(void *, void **, int *) = sym("CgDrv_GetCgBin"); int (*num)(void *) = sym("CgDrv_NumInstructions"); void (*del)(void *) = sym("CgDrv_Delete");
    for (i = 2; i < c; i++) {
        long len; char *s = slurp(v[i], &len); void **cg = create(), *b = NULL; int size = 0, r, ty = types ? types : strstr(v[i], ".vert") ? 1 : 2;
        r = compile(cg, prof, ty, s, len, NULL, NULL); bin(cg, &b, &size);
        printf("%s %s: %s %d, %d bytes, %d instructions\n", r || !size ? "FAIL" : "ok  ", v[i], kind[ty & 3], r, size, size ? num(cg) : 0); bad += r || !size;
        if (cg[0] && *(char *)cg[0]) printf("  [0] %.1500s\n", (char *)cg[0]);
        if (cg[1] && *(char *)cg[1]) printf("  [1] %.1500s\n", (char *)cg[1]);
        if (getenv("DUMP")) { FILE *f = fopen(getenv("DUMP"), "wb"); if (f) { fwrite(b, 1, size, f); fclose(f); } }
        fflush(stdout); del(cg); free(s);
    }
    return bad != 0;
}
