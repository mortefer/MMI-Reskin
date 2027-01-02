#ifndef DRIVE_H
#define DRIVE_H
/* What the real car does just now: its lights, and how fast its wheels turn. No graphics in here. */
enum { L_DAY = 1, L_LOW = 2, L_HIGH = 4, L_LEFT = 8, L_RIGHT = 16, L_TAIL = 32, L_BRAKE = 64, L_BACK = 128, L_FOG = 256 /* front: not drawn, no car in the file has such lamps */, L_FOGBACK = 512,
       L_NOLEFT = 1024, L_NORIGHT = 2048,       /* that side's daytime strip is off: it stays so between two flashes */
       L_PART = 4096 };     /* only low beam and reverse are known, and only when they are on; the others glint as if nothing was */
typedef struct {
    int number, bits, pace;         /* as our Java wrote them. bits: -1 the car has not told; pace: -1 the same, 0 stands, 1 to PACES in steps of 10 km/h */
    int lit; float sweep;           /* what is to be drawn: -1 not known; and how far along the strip the turn signal has come */
    float on, held[2];              /* seconds since the signal came on, and since each side last was */
} Drive;
enum { PACES = 6 };
void  drive_init(Drive *d);
int   drive_parse(const char *text, int len, Drive *d);     /* 0: not whole, nothing is changed */
void  drive_step(Drive *d, float seconds);
int   drive_known(const Drive *d);                          /* does it say how the wheels turn */
float drive_wheels(const Drive *d);                         /* how fast, as an angle in a second; below 0 backwards */
#endif
