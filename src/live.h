#ifndef LIVE_H
#define LIVE_H
#include "anim.h"
#include "scene.h"
/* What the stock menu shows, as our Java (java/src/local/mmireskin/Menu.java) writes it. */
#define MENU_SIZE 2048
typedef struct {
    long number;                    /* counts up with every change */
    int shown, behind, front, pressed, night, n;     /* front: the id of the entry in front; behind: one of the unit's own screens is on instead, the number of its scene */
    int active;                     /* the id of the drive mode that is set; -1: none */
    int arrows, level;              /* the car's height: 1 it is up, 2 going down, 3 going up; its level 1 to 5, 0: not told */
    int id[MAXITEMS], usable[MAXITEMS]; char name[MAXITEMS][96];
} Menu;
int menu_parse(const char *text, int len, Menu *m);     /* 0: not whole, *m is as it was */
int menu_entry(const Menu *m);                          /* where the entry in front is in the list */
int menu_kind(int id);                                  /* its scene, K_... */
/* The user's choices, a file KEY=VALUE that set.sh writes. The colour and the light may change at any time. */
typedef struct { char car[16], colour[16]; int shine; } Settings;
void settings_read(Settings *s);                        /* what is missing: auto, silver, 1 */
enum { ANOTHER_CAR = 10 };                              /* live() gives this: start me again */
int live(int w, int h, int smooth, const char *kzb, int type, int line);       /* the car as the unit is coded */
#endif
