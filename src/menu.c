#include "live.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
/* The numbers of the stock menu's entries. */
int menu_kind(int id) {
    switch (id) {
    case 1003: return K_CAR; case 1004: return K_TEL; case 1005: return K_CONNECT; case 1007: return K_NAV;
    case 1008: return K_MEDIA; case 1009: return K_RADIO; case 1010: return K_SOUND;
    case 1012: case 1013: case 1014: return K_PHONE;    /* smartphone, CarPlay, Android Auto */
    /* Audi drive select */
    case 60138002: return K_OFFROAD; case 60138004: return K_ALLROAD; case 60138006: return K_ECO; case 60138008: return K_COMFORT;
    case 60138010: return K_AUTO; case 60138012: return K_DYNAMIC; case 60138014: return K_OWN;
    default: return K_PLAIN; }
}
/* The car's own menu is about springs, steering and lights: it shows the drive mode that is set (the user, 2026-12-30). Bonnet and engine
 * are left for cars without drive select; until the car has told its mode it just stands there. */
int menu_scene(const Menu *m, int i) {
    int k = menu_kind(m->id[i]), d; if (k != K_CAR) return k;
    if (!m->active) return K_PLAIN;
    d = m->active > 0 ? menu_kind(m->active) : K_CAR; return d >= K_OFFROAD && d < K_PLAIN ? d : K_CAR; }
const char *menu_mode(const Menu *m) {
    static const char *const N[] = { "Offroad", "Allroad", "Efficiency", "Comfort", "Auto", "Dynamic", "Individual" };
    int d = m->active > 0 ? menu_kind(m->active) : K_CAR; return d >= K_OFFROAD && d < K_PLAIN ? N[d - K_OFFROAD] : NULL; }
int menu_entry(const Menu *m) { int i; for (i = 0; i < m->n; i++) if (m->id[i] == m->front) return i; return 0; }
/* a whole number and the character after it */
static int num(char **p, char after, long *v) { char *e; if ((**p < '0' || **p > '9') && **p != '-') return 0; *v = strtol(*p, &e, 10); if (e == *p || *e != after) return 0; *p = e + 1; return 1; }
const char *menu_part(const char *name, int part, char *to, int size) {
    int n = 0; while (part > 0 && *name) if (*name++ == '\t') part--;
    while (*name && *name != '\t' && n < size - 1) to[n++] = *name++;
    to[n] = 0; return to; }
int menu_parse(const char *text, int len, Menu *m) {
    char b[MENU_SIZE + 1], *p = b, *e; Menu r; long v[9], a, u; int i;
    if (len < 0 || len > MENU_SIZE) return 0;
    memcpy(b, text, len); b[len] = 0; memset(&r, 0, sizeof r);
    if (strncmp(p, "MR2 ", 4)) return 0;
    p += 4; for (i = 0; i < 9; i++) if (!num(&p, i == 8 ? '\n' : ' ', &v[i])) return 0;
    if (v[8] < 0 || v[8] > 16 || v[6] < 0 || v[6] > 3 || v[7] < 0 || v[7] > 5) return 0;
    r.number = v[0]; r.shown = v[1] == 1 || v[1] == 4 || v[1] == 5; r.key = v[1] == 4 || v[1] == 5; r.hint = v[1] == 5; r.page = v[1] == 3; r.front = (int)v[2]; r.behind = v[1] == 2 ? r.front : 0; r.pressed = v[3] == 1; r.night = v[4] == 1; r.active = (int)v[5]; r.arrows = (int)v[6]; r.level = (int)v[7];
    for (i = 0; i < v[8]; i++) {
        if (!num(&p, ' ', &a) || !num(&p, ' ', &u) || !(e = strchr(p, '\n'))) return 0;
        if (r.n < MAXITEMS) { size_t k = e - p; if (k > sizeof r.name[0] - 1) { k = sizeof r.name[0] - 1; while (k && (p[k] & 0xC0) == 0x80) k--; } memcpy(r.name[r.n], p, k); r.id[r.n] = (int)a; r.usable[r.n++] = u == 1; }
        p = e + 1; }
    /* The number is there twice: a file half old and half new does not count. */
    if (strncmp(p, "END ", 4)) return 0;
    p += 4; if (!num(&p, '\n', &a) || a != r.number) return 0;
    if (!r.n) r.shown = r.page = 0;
    *m = r; return 1;
}
#ifndef CONF
#define CONF "/mnt/app/mmi-reskin.conf"
#define CONF_FAST "/tmp/mmireskin.conf"
#define CONF_MIRROR 1
#else
#define CONF_FAST CONF
#endif
void settings_read(Settings *s) {
    FILE *f = fopen(CONF_FAST, "r"); char l[80], v[16]; memset(s, 0, sizeof *s); strcpy(s->car, "auto"); strcpy(s->colour, "silver"); strcpy(s->wheels, "auto"); s->shine = 1;
#ifdef CONF_MIRROR
    /* menu.sh and remember() keep this copy in step; if it is not there, read the one on flash. */
    if (!f) f = fopen(CONF, "r");
#endif
    if (!f) return;
    while (fgets(l, sizeof l, f)) {
        if (sscanf(l, "MMIRESKIN_CAR=%15[a-z0-9]", v) == 1) { memset(s->car, 0, sizeof s->car); strcpy(s->car, v); }
        else if (sscanf(l, "MMIRESKIN_COLOUR=%15[a-z]", v) == 1) { memset(s->colour, 0, sizeof s->colour); strcpy(s->colour, v); }
        else if (sscanf(l, "MMIRESKIN_WHEELS=%15[a-z0-9]", v) == 1) { memset(s->wheels, 0, sizeof s->wheels); strcpy(s->wheels, v); }
        else if (sscanf(l, "MMIRESKIN_SHINE=%15[01]", v) == 1) s->shine = v[0] == '1';
        else if (sscanf(l, "MMIRESKIN_SMOOTH=%15[01]", v) == 1) s->smooth = v[0] == '1'; }
    fclose(f);
}
