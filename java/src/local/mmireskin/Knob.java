package local.mmireskin;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

/**
 * Which way our rings turn (the user, 0.39). In Audi's menus a light goes with the knob; ours is the ring itself that
 * turns, so what is seen in front has to go with the hand: a right turn brings the entry on the left to the front.
 * MMIRESKIN_TURN=1, "Reversed": a right turn brings the one on the right, as the main menu had it until 0.38.
 *
 * All our rings turn alike, both ways: Wizard.java (main menu, drive select), Page.java and Flat.java (sound, telephone,
 * media) ask here. Lists and Audi's own menu stay as they are.
 */
final class Knob {
    private static final int RIGHT = 0, LEFT = 1;
    private static final File CONF = new File(Menu.DIR.concat(".conf"));
    private static long time = -1, size = -1;
    private static boolean other;
    private static boolean next;                        /* the engine: a right turn goes to the next entry, the one on the right. Not so in the car (the owner, 2027-01-02) */
    private static boolean known;
    private static int sent = -1;
    private static long last;

    private Knob() {
    }

    /** As it is written now: our page, the green menu and the phone may all have changed it. */
    static synchronized boolean reversed() {
        long t = CONF.lastModified(), n = CONF.length();
        if (t != time || n != size) {
            Properties p = new Properties();
            InputStream f = null;
            try {
                f = new FileInputStream(CONF);
                p.load(f);
            } catch (java.io.IOException e) {
                // never chosen
            } finally {
                try {
                    if (f != null) {
                        f.close();
                    }
                } catch (java.io.IOException ignored) {
                    // nothing to do
                }
            }
            other = "1".equals(p.getProperty("MMIRESKIN_TURN", "0").trim());
            time = t;
            size = n;
        }
        return other;
    }

    /** What the menu's engine is to be told of a turn. */
    static synchronized int way(int direction, int clicks) {
        int to = direction;
        if (Menu.isOurs() && next != reversed()) {
            to = direction == RIGHT ? LEFT : direction == LEFT ? RIGHT : direction;
        }
        long t = System.currentTimeMillis();
        /* Only a single click by itself tells which way the engine counts. */
        sent = clicks == 1 && Math.abs(t - last) > 400 && (to == RIGHT || to == LEFT) ? to : -1;
        last = t;
        return to;
    }

    /** The engine's answer: so many entries on, of all that are there. How it counts is nowhere written; it is seen here. */
    static synchronized void went(int step, int all) {
        int was = sent;
        sent = -1;
        if (was < 0 || all < 3 || step != 1 && step != all - 1) {
            return;
        }
        boolean is = (was == RIGHT) == (step == 1);
        if (!known || is != next) {
            Menu.log(is ? "the knob: right is the next entry" : "the knob: right is the entry before");
        }
        known = true;
        next = is;
    }
}
