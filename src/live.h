#ifndef LIVE_H
#define LIVE_H
#include "anim.h"
#include "scene.h"
/* What the stock menu shows, as our Java (java/src/local/mmireskin/Menu.java) writes it. */
#define MENU_SIZE 2048
typedef struct {
    long number;                    /* counts up with every change */
    int shown, station, front, pressed, night, n;    /* front: the id of the entry in front; station: a playing station is on instead */
    int id[MAXITEMS], usable[MAXITEMS]; char name[MAXITEMS][96];
} Menu;
int menu_parse(const char *text, int len, Menu *m);     /* 0: not whole, *m is as it was */
int menu_entry(const Menu *m);                          /* where the entry in front is in the list */
int menu_kind(int id);                                  /* its scene, K_... */
int live(int w, int h, int smooth, const char *kzb, const Which *which);
#endif
