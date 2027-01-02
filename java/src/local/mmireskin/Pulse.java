package local.mmireskin;

import java.lang.reflect.Method;

/**
 * How long the interface's own thread stood still, for the log (0.40, after the hang of 2026-12-30).
 *
 * One small job of ours waits in the interface's queue, behind everything else there; how late it comes is how long the
 * interface was busy or stuck. The next one is put in only when the last one was seen. Measured with the unit's clock that
 * never jumps: the other one is set while the unit starts.
 *
 * Audi's own guard restarts the unit when one job takes 20 s (HMIEventDispatcher, ErrorManager). So a long wait is said
 * while it lasts, not only after it.
 */
final class Pulse implements Runnable {
    private static final long LATE = 350, LONG = 3000, APART = 60000;
    private static final int MOST = 40;                 /* lines: the log has room for more than these */
    private static Object clock;
    private static Method time;
    private static Pulse last;
    private static boolean on, off;
    private static int times, lines;
    private static long worst, ownMost, said, lastLook;
    private static String where;
    private final long sent;
    private boolean told;
    private volatile long came = -1;
    private long own;

    private Pulse(long now) {
        sent = now;
    }

    private static long now() throws Exception {
        if (time == null) {
            clock = Menu.field(Menu.WIDGET, "framework").get(null);
            time = Menu.method(clock, "getMonotonicTime", new Class[0]);
        }
        return ((Long) time.invoke(clock, new Object[0])).longValue();
    }

    /** On the interface's thread. */
    public void run() {
        try {
            came = now();
        } catch (Throwable t) {
            off = true;
        }
    }

    /** Again and again from our own thread; from the moment the program is there, the start before that is busy anyway. */
    static void look(boolean there) {
        on = on || there;
        if (!on || off) {
            return;
        }
        try {
            long t = now();
            Pulse p = last;
            if (lastLook != 0 && p != null) {
                long gap = t - lastLook;
                if (gap > p.own) {
                    p.own = gap;
                }
            }
            lastLook = t;
            if (p != null && p.came < 0) {
                if (!p.told && t - p.sent >= LONG) {
                    p.told = true;
                    say("the interface does not answer, for 3 s now, on: ".concat(Menu.on()));
                }
                return;
            }
            if (p != null && p.came - p.sent >= LATE) {
                times++;
                if (p.came - p.sent > worst) {
                    worst = p.came - p.sent;
                    where = Menu.on();
                }
                if (p.own > ownMost) {
                    ownMost = p.own;
                }
            }
            if (times > 0 && (lines == 0 || worst >= LONG || t - said >= APART)) {
                say("the interface stood still: ".concat(String.valueOf(times)).concat(times == 1 ? " time, " : " times, up to ")
                        .concat(String.valueOf(worst)).concat(" ms, on: ").concat(where)
                        .concat(ownMost >= LATE ? ", our own thread late too, up to " : ", our own thread on time, at most ")
                        .concat(String.valueOf(ownMost)).concat(" ms"));
                times = 0;
                worst = 0;
                ownMost = 0;
                said = t;
            }
            last = new Pulse(t);
            Menu.onHmi(last);
        } catch (Throwable t) {
            off = true;
            Menu.log("the interface cannot be timed", t);
        }
    }

    private static void say(String s) {
        if (lines++ < MOST) {
            Menu.log(s);
        }
    }
}
