/* Reads what our Java writes, whole and broken in every way. */
#include "live.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
static int bad;
static void ok(const char *n, int g) { printf("%s  %s\n", g ? "ok  " : "FAIL", n); bad += !g; }
int main(void) {
    static const char *T = "MR2 7 1 1009 0 1 1003 0 4 3\n1003 1 Car\n1009 0 Radijas \xC4\x85\n1013 1 \nEND 7\n"; Menu m, k; char b[MENU_SIZE + 64], *p; int i, n = strlen(T), g = 1; unsigned r = 1;
    memset(&m, 0, sizeof m); ok("read", menu_parse(T, n, &m) && m.number == 7 && m.shown && m.night && !m.pressed && m.n == 3 && m.active == 1003 && !m.arrows && m.level == 4 && menu_entry(&m) == 1 && !m.usable[1] && !strcmp(m.name[1], "Radijas \xC4\x85") && !m.name[2][0]);
    memset(b, 0, sizeof b); memcpy(b, T, n); ok("read with the empty rest of the file", menu_parse(b, MENU_SIZE, &m));
    for (k = m, i = 0; i < n - 1; i++) { p = malloc(i + 1); memcpy(p, T, i); if (menu_parse(p, i, &m) || memcmp(&k, &m, sizeof m)) g = 0; free(p); } ok("cut short anywhere: not taken, the old one stays", g);
    memcpy(b, T, n); b[n - 2] = '8'; ok("two numbers that differ: not taken", !menu_parse(b, n, &m));
    for (i = 0; i < 200000; i++) { int c = 1 + i % 4; memcpy(b, T, n); while (c--) { r = r * 1103515245u + 12345u; b[(r >> 16) % n] = (char)(r >> 8); } if (menu_parse(b, n, &m)) { if (m.n < 0 || m.n > MAXITEMS) g = 0; for (c = 0; c < m.n; c++) if (strlen(m.name[c]) >= sizeof m.name[0] || menu_kind(m.id[c]) < 0 || menu_kind(m.id[c]) >= NKIND) g = 0; } } ok("200000 damaged ones: never out of bounds", g);
    p = b + sprintf(b, "MR2 1 1 1003 0 0 -1 0 0 16\n"); for (i = 0; i < 16; i++) p += sprintf(p, "%d 1 %s\n", 1003 + i, "0123456789012345678901234567890123456789"); p += sprintf(p, "END 1\n"); ok("more entries than fit: the first twelve", menu_parse(b, (int)(p - b), &m) && m.n == MAXITEMS);
    ok("no entries: not shown", menu_parse("MR2 2 1 0 0 0 -1 0 0 0\nEND 2\n", 29, &m) && !m.shown);
    ok("a station, before any menu was open", menu_parse("MR2 3 2 -1 0 0 -1 0 0 0\nEND 3\n", 30, &m) && m.behind && !m.shown); ok("and a menu again", menu_parse(T, n, &m) && m.shown && !m.behind);
    ok("a height that cannot be: not taken", !menu_parse("MR2 4 1 0 0 0 -1 0 6 0\nEND 4\n", 29, &m) && !menu_parse("MR2 4 1 0 0 0 -1 4 1 0\nEND 4\n", 29, &m));
    for (g = 1, i = 0; i < 7; i++) g &= menu_kind(60138002 + 2 * i) != K_PLAIN;
    { static const int Q[][2] = { { -1, K_CAR }, { 0, K_PLAIN }, { 60138002, K_OFFROAD }, { 60138004, K_ALLROAD }, { 60138006, K_ECO }, { 60138008, K_COMFORT }, { 60138010, K_AUTO }, { 60138012, K_DYNAMIC }, { 60138014, K_OWN }, { 1004, K_CAR }, { 77, K_CAR } }; int y = 1;
        for (i = 0; i < 11; i++) { p = b + sprintf(b, "MR2 8 1 1003 0 0 %d 0 0 2\n1003 1 Car\n1009 1 Radio\nEND 8\n", Q[i][0]); y &= menu_parse(b, (int)(p - b), &m) && menu_scene(&m, 0) == Q[i][1] && menu_scene(&m, 1) == K_RADIO && !menu_mode(&m) == (Q[i][1] == K_CAR || Q[i][1] == K_PLAIN); }
        ok("the car's own menu shows the drive mode that is set", y && !strcmp((m.active = 60138012, menu_mode(&m)), "Dynamic")); }
    ok("every drive mode has its scene", g && menu_kind(60138030) == K_PLAIN);
    p = b + sprintf(b, "MR2 5 4 1009 0 0 -1 0 0 1\n1009 1 Radio\nEND 5\n"); ok("the menu with a key to our page", menu_parse(b, (int)(p - b), &m) && m.shown && m.key && !m.page);
    p = b + sprintf(b, "MR2 5 5 1009 0 0 -1 0 0 1\n1009 1 Radio\nEND 5\n"); ok("the same with the hint", !m.hint && menu_parse(b, (int)(p - b), &m) && m.shown && m.key && m.hint && !m.page && !m.behind);
    p = b + sprintf(b, "MR2 6 3 9201 0 0 9200 0 0 2\n9200 1 Silver\tIn use\tsilver\t\n9201 1 White\tPress to keep it\twhite\t\nEND 6\n"); ok("our page", menu_parse(b, (int)(p - b), &m) && m.page && !m.shown && !m.key && !m.behind && m.active == 9200 && menu_entry(&m) == 1);
    { char t[96], s[6]; ok("its names in parts", !strcmp(menu_part(m.name[1], 0, t, sizeof t), "White") && !strcmp(menu_part(m.name[1], 1, t, sizeof t), "Press to keep it") && !strcmp(menu_part(m.name[1], 2, t, sizeof t), "white") && !*menu_part(m.name[1], 3, t, sizeof t) && !*menu_part(m.name[1], 9, t, sizeof t) && !*menu_part("", 1, t, sizeof t) && !strcmp(menu_part(m.name[1], 1, s, sizeof s), "Press")); }
    return bad != 0; }
