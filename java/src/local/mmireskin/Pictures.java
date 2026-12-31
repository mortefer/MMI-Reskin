package local.mmireskin;

import de.audi.atip.hmi.event.EventDispatcher;
import de.audi.tghu.hmi.view.HMITerminalImpl;
import de.audi.tghu.hmi.view.mibhigh.ImageLoaderMIBHigh;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.Hashtable;
import org.osgi.framework.BundleContext;

/**
 * Audi's own loader, except that a picture we have is read from our folder. One that cannot be read is Audi's for a while:
 * ours is tried again when it is asked for later, three times in all. Audi's then has a number of its own in the memory,
 * or it would stay there in the place of ours.
 */
public final class Pictures extends ImageLoaderMIBHigh {
    private static final int AUDIS = 200000000, TRIES = 3;
    static long wait = 10000;                           /* ms until the next try */
    private final Hashtable failed = new Hashtable();   /* number of a picture: how often, and when last */

    Pictures(int a, int b, int c, HMITerminalImpl t, EventDispatcher d, BundleContext x) {
        super(a, b, c, t, d, x);
    }

    /**
     * Every picture is looked for here first. In the FM list the logo's place asks for its station's frequency, on the
     * station's screen for the one that plays: both get the logo, or our radio where there is none.
     */
    public Object getHybridImageFromCache(int n, int screen, int terminal) {
        if (failed.size() > 0) {
            for (Enumeration k = failed.keys(); k.hasMoreElements();) {
                Integer one = (Integer) k.nextElement();
                if (due(one.intValue())) {
                    forget(one);
                }
            }
        }
        if (failed.containsKey(new Integer(n))) {
            return due(n) ? null : super.getHybridImageFromCache(AUDIS + n, screen, terminal);
        }
        boolean plays = n == Screens.PLAYING;
        if (!plays && (screen != Screens.LIST || n < 60000 || n > 110000)) {
            return super.getHybridImageFromCache(n, screen, terminal);
        }
        int logo = plays ? Logo.shown : Logos.at(n);
        if (logo >= 0) {
            Integer key = new Integer(100000000 + 2 * logo + (plays ? 1 : 0));
            try {
                Object p = super.getHybridImageFromCache(key.intValue(), screen, terminal);
                if (p == null) {
                    p = super.doLoadHybridBitmap(key.intValue(), Logos.picture(logo, plays), false, true, 0, screen, terminal);
                }
                if (p != null && p != getHybridErrorImage()) {
                    return p;
                }
            } catch (Exception e) {
                Menu.log("inner screens: could not read a logo", e);
            }
        }
        n = plays ? Screens.NO_LOGO_LARGE : Screens.NO_LOGO;
        Object p = getHybridImageFromCache(n, screen, terminal);      /* neither number is one of the two above */
        return p != null ? p : doLoadHybridBitmap(n, Skin.ours.get(new Integer(n)), false, true, 0, screen, terminal);
    }

    /** Some pictures are asked for once and then kept beside the memory for good (HWGManager.getPermanentBitmap). It is only
     * forgotten there, not destroyed: a screen may show it. */
    static boolean forget(Integer n) {
        try {
            Hashtable kept = (Hashtable) Menu.field(Skin.VIEW.concat("HWGManager"), "permanentBitmaps").get(null);
            return kept != null && kept.remove(n) != null;
        } catch (Exception e) {
            return false;                               /* then Audi's stays */
        }
    }

    /** Whether ours is to be tried. */
    private boolean due(int n) {
        long[] f = (long[]) failed.get(new Integer(n));
        return f == null || f[0] < TRIES && Math.abs(System.currentTimeMillis() - f[1]) >= wait;
    }

    private void failed(int n) {
        long[] f = (long[]) failed.get(new Integer(n));
        long times = f == null ? 1 : f[0] + 1;
        failed.put(new Integer(n), new long[] {times, System.currentTimeMillis()});
        Menu.log("inner screens: could not read picture ".concat(String.valueOf(n)).concat(", try ").concat(String.valueOf(times)));
    }

    protected Object doLoadHybridBitmap(int n, Object from, boolean a, boolean b, int c, int d, int e) {
        Object file = Skin.ours.get(new Integer(n));
        if (file != null && due(n)) {
            Object p = super.doLoadHybridBitmap(n, file, a, b, c, d, e);
            if (p != null && p != getHybridErrorImage()) {
                failed.remove(new Integer(n));
                if (from instanceof InputStream) {
                    try {
                        ((InputStream) from).close();
                    } catch (java.io.IOException ignored) {
                        // not needed any more
                    }
                }
                return p;
            }
            failed(n);
        }
        return super.doLoadHybridBitmap(file == null ? n : AUDIS + n, from, a, b, c, d, e);
    }
}
