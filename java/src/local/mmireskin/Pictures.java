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
