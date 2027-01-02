#ifndef LIVE_H
#define LIVE_H
#include "anim.h"
#include "scene.h"
/* What the stock menu shows, as our Java (java/src/local/mmireskin/Menu.java) writes it. */
#define MENU_SIZE 2048
typedef struct {
    long number;                    /* counts up with every change */
    int shown, behind, front, pressed, night, n;     /* front: the id of the entry in front; behind: one of the unit's own screens is on instead, the number of its scene */
    int key, page;                  /* the menu's lower right key opens our page; that page is on instead of the menu */
    int hint;                       /* and the menu says that a colour can be chosen there */
    int active;                     /* the id of the drive mode that is set, in the main menu too; -1: none; 0, in the main menu: not known yet */
    int arrows, level;              /* the car's height: 1 it is up, 2 going down, 3 going up; its level 1 to 5, 0: not told */
    int id[MAXITEMS], usable[MAXITEMS]; char name[MAXITEMS][96];
} Menu;
int menu_parse(const char *text, int len, Menu *m);     /* 0: not whole, *m is as it was */
int menu_entry(const Menu *m);                          /* where the entry in front is in the list */
int menu_kind(int id);                                  /* its scene, K_... */
int menu_scene(const Menu *m, int i);                   /* the scene of an entry: the car's own menu has that of the drive mode that is set */
const char *menu_mode(const Menu *m);                   /* its name in the main menu, NULL when there is none to show */
/* The entries of our page "My car" (Page.java): what they are, and in their name, with tabs between: name, line below it,
 * value for the settings, short name for the button. */
enum { PAGE_TOP = 9001, PAGE_CARS = 9100, PAGE_COLOURS = 9200, PAGE_WHEELS = 9300, PAGE_VOLUME = 9400, PAGE_VENT = 9500,
       PAGE_VOLUME_SIZE = 9600, PAGE_VENT_SIZE = 9700, PAGE_END = 9800 };
const char *menu_part(const char *name, int part, char *to, int size);
/* The user's choices, a file KEY=VALUE that set.sh writes. They may change at any time. */
typedef struct { char car[16], colour[16], wheels[16]; int shine, smooth; } Settings;
void settings_read(Settings *s);                        /* what is missing: auto, silver, auto, 1 */
int live(int w, int h, int smooth, const char *kzb, int type, int line);       /* the car as the unit is coded */
#endif
