#ifndef TURN_H
#define TURN_H
/* The car turned by the touch pad. No graphics in here. */
typedef struct {
    int number, x, y, down;         /* as our Java wrote them (Turn.java): the way the finger has gone in all, and whether it is on the pad; number 0: nothing read yet */
    int dx, dy, caught, told;       /* since the last step; the finger has just come down; and it did anything at all, lifting too */
    float yaw, tilt;                /* what is to be drawn, radians: scene_orbit() */
    float toyaw, totilt, idle;      /* where that is going, and seconds since the finger last did something */
    int home;                       /* it is going back to the view the scene is made for */
} Turn;
void turn_init(Turn *t);
int  turn_parse(const char *text, int len, Turn *t);        /* 0: not whole, nothing is changed */
void turn_reset(Turn *t);                                   /* another picture: at once as the scene is made */
/* may: the car in front can be turned; knob: it was turned just now; least, most: how far the camera may go down and up. 1: something moves */
int  turn_step(Turn *t, int may, int knob, float least, float most, float seconds);
#endif
