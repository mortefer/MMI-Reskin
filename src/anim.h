#ifndef ANIM_H
#define ANIM_H
/* How the menu moves: springs that follow the knob, so it can be turned at any
 * speed and reversed halfway. No graphics in here. */
enum { K_CAR, K_TEL, K_CONNECT, K_PHONE, K_NAV, K_MEDIA, K_RADIO, K_SOUND,
       K_OFFROAD, K_ALLROAD, K_ECO, K_COMFORT, K_AUTO, K_DYNAMIC, K_OWN,      /* Audi drive select */
       K_PLAIN, NKIND };
#define MAXITEMS 16
typedef struct {
    int n, kind[MAXITEMS];          /* the entries, in the order of the ring */
    int target;                     /* counts clicks; the entry is target modulo n */
    float pos, posv, car, carv;     /* the ring, and the car that follows it */
    float E[NKIND], Ev[NKIND];      /* how much of each scene is on, 0 to 1 */
    float Z[NKIND], Zv[NKIND];      /* how near its camera is, 0 to 1 */
    float plain, plainv;            /* where on the ring the unknown entry in view is: there may be several */
    float there; int coming;        /* the car on its stage, 0 to 1: it comes in once coming is set. 1 from anim_init */
    float t, wheel, way;            /* seconds, the angle of the wheels, and how far they have rolled */
    float ride, ridev;     /* how high the body stands over its wheels */
    float road;            /* how far the road beside the car has run, 0 to 48 */
    int driven; float pace, pacev, want;     /* the wheels turn as the real car's: how fast now, and how fast they are to */
    int held; float height;         /* it stands where the car itself says, not where the mode in front would have it */
} Anim;
void anim_init(Anim *a, const int *kind, int n, int first);
void anim_turn(Anim *a, int clicks);
void anim_to(Anim *a, int entry);       /* the short way round */
void anim_height(Anim *a, int level, int arrows, int set);      /* as the car says: see Menu in live.h; set: the mode in front is the one that is on */
void anim_drive(Anim *a, int known, float want);        /* how fast the real car's wheels turn; known 0: as the scene has it */
void anim_step(Anim *a, float seconds);
void anim_behind(Anim *a, float seconds);        /* the same behind the unit's own screens: the lights take three times as long */
int  anim_entry(const Anim *a);         /* the entry chosen */
int  anim_front(const Anim *a);         /* the entry whose button is in front just now */
#endif
