package local.mmireskin;

import de.audi.atip.hmi.event.EventDispatcher;
import de.audi.tghu.hmi.view.HMITerminalImpl;
import de.audi.tghu.hmi.view.mibhigh.ImageLoaderMIBHigh;
import java.io.InputStream;
import org.osgi.framework.BundleContext;

/** Audi's own loader, except that a picture we have is read from our folder. One that cannot be read is Audi's. */
public final class Pictures extends ImageLoaderMIBHigh {
    Pictures(int a, int b, int c, HMITerminalImpl t, EventDispatcher d, BundleContext x) {
        super(a, b, c, t, d, x);
    }

    /**
     * Every picture is looked for here first. In the FM list the logo's place asks for its station's frequency, on the
     * station's screen for the one that plays: both get the logo, or our radio where there is none.
     */
    public Object getHybridImageFromCache(int n, int screen, int terminal) {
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
        Object p = super.getHybridImageFromCache(n, screen, terminal);
        return p != null ? p : doLoadHybridBitmap(n, Skin.ours.get(new Integer(n)), false, true, 0, screen, terminal);
    }

    protected Object doLoadHybridBitmap(int n, Object from, boolean a, boolean b, int c, int d, int e) {
        Object file = Skin.ours.get(new Integer(n));
        if (file != null) {
            Object p = super.doLoadHybridBitmap(n, file, a, b, c, d, e);
            if (p != null && p != getHybridErrorImage()) {
                if (from instanceof InputStream) {
                    try {
                        ((InputStream) from).close();
                    } catch (java.io.IOException ignored) {
                        // not needed any more
                    }
                }
                return p;
            }
            Skin.ours.remove(new Integer(n));
            Menu.log("inner screens: could not read picture ".concat(String.valueOf(n)));
        }
        return super.doLoadHybridBitmap(n, from, a, b, c, d, e);
    }
}
