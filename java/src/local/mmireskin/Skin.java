package local.mmireskin;

import de.audi.atip.hmi.event.EventDispatcher;
import de.audi.tghu.hmi.view.HMITerminalImpl;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Hashtable;
import java.util.Properties;
import org.osgi.framework.BundleContext;

/**
 * MMI-Reskin: the look of the inner screens (lists, corner buttons, windows, status bar).
 *
 * Every screen is put together from the same few pictures, two fonts, a table
 * of colours and one of distances. Those four are exchanged here, once, after
 * the interface has its graphics and before it draws a screen. No screen, no
 * entry and no key is touched.
 *
 * Each part is on its own: one that does not work leaves Audi's in its place.
 * Off: a file NOLOOK in our folder, from the next start of the unit.
 */
final class Skin {
    static final String VIEW = "de.audi.tghu.hmi.view.";
    static final String PLAIN = "MMI Reskin", BOLD = "MMI Reskin Bold";
    /* number, Audi's value, ours. 88, 85, 84: the selected row's upper and lower picture 9 rows closer, for round
     * corners. 90, 93: the line along the list straight instead of an arc. */
    private static final int[][] DISTANCES = {{88, 3, 12}, {85, 24, 15}, {84, -33, -24}, {90, 26, 100000}, {93, 365, 8000}};
    /* Audi's colours, ours: orange, green, blue, red and the pale ones of the corner buttons' names. */
    static final int[][] COLOURS = {
        {0xffffaa06, 0xffff9632}, {0xff47e341, 0xff5adcaa}, {0xff2ba4ff, 0xff50a0ff}, {0xffff0000, 0xffff4a42},
        {0xfff2cf8c, 0xffe6ebf2}, {0xffb8d5a2, 0xffe6ebf2}, {0xff98ccf3, 0xffe6ebf2}, {0xffd5b3a2, 0xffe6ebf2}};
    static final Hashtable ours = new Hashtable();      /* number of a picture: its file */
    /* The pop-ups' pictures are changed in the same place. Other styles lie beside their number, as 8174-subtle.png. */
    static final String[] POPUP_STYLES = {"default", "subtle", "accent"};
    static final int[] POPUP_VOLUME = {8174, 8175, 8176, 8177, 8178, 8179, 8180, 8181, 8182, 8788, 8789, 8790};
    static final int[] POPUP_VENT = {8311, 8315, 8327, 8416};
    static String volumeStyle = "default", ventStyle = "default";

    static boolean on;                                  /* the look is ours, not only the main menu */

    private Skin() {
    }

    static void put() {
        if (new File(Menu.DIR.concat("/NOLOOK")).exists()) {
            Menu.log("inner screens: Audi's look");
            return;
        }
        on = true;
        styles();
        Popups.read();
        Object t;
        try {
            Object loader = Menu.field(VIEW.concat("HMITerminalImpl"), "imageLoader").get(null);
            t = Menu.field(VIEW.concat("ImageLoader"), "terminal").get(loader);
        } catch (Throwable e) {
            Menu.log("inner screens: no graphics yet", e);
            return;
        }
        try {
            fonts(t);
        } catch (Throwable e) {
            Menu.log("inner screens: Audi's font", e);
        }
        try {
            int[] d = distances();      /* asked first: with another set of distances ours would not fit */
            pictures(t);
            for (int i = 0; i < DISTANCES.length; i++) {
                d[DISTANCES[i][0]] = DISTANCES[i][2];
            }
        } catch (Throwable e) {
            Menu.log("inner screens: Audi's pictures", e);
        }
        try {
            colours(t);
        } catch (Throwable e) {
            Menu.log("inner screens: Audi's colours", e);
        }
        try {
            screens(t);
        } catch (Throwable e) {
            Menu.log("inner screens: Audi's places", e);
        }
    }

    /** Which pop-up styles were chosen at this start: a change in "My car" waits for the next one. */
    private static void styles() {
        Properties p = new Properties();
        InputStream f = null;
        try {
            f = new FileInputStream(Menu.DIR.concat(".conf"));
            p.load(f);
        } catch (java.io.IOException e) {
            // never chosen: as they come
        } finally {
            try {
                if (f != null) {
                    f.close();
                }
            } catch (java.io.IOException ignored) {
                // nothing to do
            }
        }
        volumeStyle = style(p.getProperty("MMIRESKIN_VOLUME", "default").trim());
        ventStyle = style(p.getProperty("MMIRESKIN_VENT", "default").trim());
        Menu.log("inner screens: pop-up style ".concat(volumeStyle).concat(" volume, ").concat(ventStyle).concat(" ventilation"));
    }

    private static String style(String v) {
        for (int i = 0; i < POPUP_STYLES.length; i++) {
            if (POPUP_STYLES[i].equals(v)) {
                return v;
            }
        }
        return POPUP_STYLES[0];
    }

    /** The other styles' files, beside our folder's numbers. All of them or none, so a partial copy stays Audi's. */
    static boolean popup(Hashtable into, String dir, String style, int[] pictures) {
        if ("default".equals(style)) {
            return true;
        }
        String[] file = new String[pictures.length];
        for (int i = 0; i < pictures.length; i++) {
            file[i] = dir.concat("/").concat(String.valueOf(pictures[i])).concat("-").concat(style).concat(".png");
            if (!new File(file[i]).isFile()) {
                Menu.log("inner screens: ".concat(style).concat(" pop-up pictures missing, default"));
                return false;
            }
        }
        for (int i = 0; i < pictures.length; i++) {
            into.put(new Integer(pictures[i]), file[i]);
        }
        return true;
    }

    /** Last, and only with our pictures: the bars and the shades are among them. 9992 is no longer in use. */
    private static void screens(Object t) throws Exception {
        for (int i = Screens.BAR_LEFT; i <= Screens.LAST; i++) {
            if (i != 9992 && i != Screens.PLAYING && !ours.containsKey(new Integer(i))) {
                throw new IllegalStateException("no picture ".concat(String.valueOf(i)));
            }
        }
        for (int i = 10040; i <= 10043; i++) {
            if (!ours.containsKey(new Integer(i))) {
                throw new IllegalStateException("no picture ".concat(String.valueOf(i)));
            }
        }
        try {
            Logos.load();
        } catch (Exception e) {
            Menu.log("inner screens: no station logos", e);
        }
        try {
            Rows.load();
        } catch (Exception e) {
            Menu.log("inner screens: no icons for rows", e);
        }
        String c = VIEW.concat("HMITerminalImpl");
        Field f = Menu.field(c, "widgetRegistry");
        Object old = f.get(t), moves = Menu.field(c, "animationController").get(t);
        Field in = Menu.field(VIEW.concat("AnimationController"), "widgetRegistry");
        if (in.get(moves) != old) {
            throw new IllegalStateException("another registry is in use");
        }
        Screens s = new Screens(Menu.field(c, "fontLoader").get(null));
        copy(VIEW.concat("WidgetRegistry"), old, s);
        in.set(moves, s);
        f.set(t, s);
        Menu.log("inner screens: our places");
    }

    /** What the old one was told so far. */
    private static void copy(String name, Object from, Object to) throws Exception {
        Field[] all = Class.forName(name).getDeclaredFields();
        for (int i = 0; i < all.length; i++) {
            if ((all[i].getModifiers() & java.lang.reflect.Modifier.STATIC) == 0) {
                all[i].setAccessible(true);
                all[i].set(to, all[i].get(from));
            }
        }
    }

    /** The unit reads its font folders as it starts (lsd.sh names ours). A font it does not find must never be asked for. */
    private static void fonts(Object t) throws Exception {
        Object f = Menu.field(VIEW.concat("HMITerminalImpl"), "fontLoader").get(null);
        if (!found(f, PLAIN, 0) || !found(f, BOLD, 2)) {
            return;
        }
        String c = VIEW.concat("FontLoader");
        Menu.field(c, "STANDARD_FONT_PLAIN").set(null, PLAIN);
        Menu.field(c, "STANDARD_FONT_LIGHT").set(null, PLAIN);
        Menu.field(c, "STANDARD_FONT_BASE").set(null, PLAIN);
        Menu.field(c, "STANDARD_FONT_BOLD").set(null, BOLD);
        Menu.log("inner screens: our font");
    }

    private static boolean found(Object loader, String name, int style) throws Exception {
        Object f = loader.getClass().getMethod("getFont", new Class[] {name.getClass(), Integer.TYPE, Integer.TYPE})
                .invoke(loader, new Object[] {name, new Integer(style), new Integer(28)});
        String is = f == null ? "none" : String.valueOf(f.getClass().getMethod("getName", new Class[0]).invoke(f, new Object[0]));
        if (f != null && is.startsWith(PLAIN)) {
            return true;
        }
        Menu.log("inner screens: Audi's font, asked for ".concat(name).concat(" and got ").concat(is));
        return false;
    }

    /* Audi's picture memory holds 4 million bytes. Full, it throws out the oldest first, also what the open screen still
     * shows, and our cards, rings and buttons are larger than Audi's. */
    private static final int ROOM = 4000000;

    private static void pictures(Object t) throws Exception {
        String[] all = new File(Menu.DIR).list();
        for (int i = 0; all != null && i < all.length; i++) {
            if (all[i].endsWith(".png")) {
                try {
                    ours.put(new Integer(all[i].substring(0, all[i].length() - 4)), Menu.DIR.concat("/").concat(all[i]));
                } catch (NumberFormatException e) {
                    // not one of them
                }
            }
        }
        if (ours.size() == 0) {
            throw new IllegalStateException("none here");
        }
        popup(ours, Menu.DIR, volumeStyle, POPUP_VOLUME);
        popup(ours, Menu.DIR, ventStyle, POPUP_VENT);
        String c = VIEW.concat("HMITerminalImpl");
        Field shared = Menu.field(c, "imageLoader");
        Object old = shared.get(null), manager = Menu.field(c, "hwgManager").get(t);
        Pictures p = new Pictures(Menu.field(c, "imageCacheSizeStandard").getInt(t) + ROOM, Menu.field(c, "imageCacheSizePOI").getInt(t),
                Menu.field(c, "imageCacheSizeRessourceIcons").getInt(t), (HMITerminalImpl) t,
                (EventDispatcher) Menu.field(VIEW.concat("ImageLoader"), "dispatcher").get(old),
                (BundleContext) Menu.field(c, "bundleContext").get(t));
        Field inManager = Menu.field(VIEW.concat("HWGManager"), "imageLoader");
        if (inManager.get(manager) != old) {
            throw new IllegalStateException("another loader is in use");
        }
        inManager.set(manager, p);
        shared.set(null, p);
        Menu.log("inner screens: our pictures, ".concat(String.valueOf(ours.size())));
        try {
            int n = remembered(Menu.field(c, "framework").get(t), old, p);
            int kept = 0;
            for (java.util.Enumeration k = ours.keys(); k.hasMoreElements();) {
                if (Pictures.forget((Integer) k.nextElement())) {
                    kept++;
                }
            }
            if (n > 0 || kept > 0) {
                Menu.log("inner screens: the interface had asked for a picture before us, ours are in all the same, kept ones ".concat(String.valueOf(kept)));
            }
        } catch (Throwable e) {
            Menu.log("inner screens: who else gives pictures", e);
        }
    }

    /**
     * Who asks for pictures (ResourceManager, one for each display) keeps for good the loader it finds the first time.
     * Asked before we came, it had Audi's until the next start: our places with Audi's pictures (0.40 in the car,
     * 2026-12-31, sound and telephone). One that was not asked yet finds ours by itself.
     */
    private static int remembered(Object framework, Object old, Object p) throws Exception {
        Method m = Class.forName("de.audi.atip.base.IFrameworkAccess").getMethod("getHMIService", new Class[0]);
        Object service = m.invoke(framework, new Object[0]);
        return remembered((Object[]) Rings.field(service, "terminalManagers").get(service), old, p);
    }

    private static int remembered(Object[] displays, Object old, Object p) throws Exception {
        int n = 0;
        for (int i = 0; displays != null && i < displays.length; i++) {
            if (displays[i] == null) {
                continue;
            }
            Object asked = Rings.field(displays[i], "resourceManager").get(displays[i]);
            if (asked != null && Rings.field(asked, "imageLoader").get(asked) == old) {
                Rings.field(asked, "imageLoader").set(asked, p);
                n++;
            }
            n += remembered((Object[]) Rings.field(displays[i], "subTerminals").get(displays[i]), old, p);
        }
        return n;
    }

    /** Audi's distances, if they are the known ones. */
    private static int[] distances() throws Exception {
        int[] d = (int[]) Menu.field(VIEW.concat("mibhigh.LayoutMIBHigh"), "distanceConstants").get(null);
        for (int i = 0; i < DISTANCES.length; i++) {
            if (d[DISTANCES[i][0]] != DISTANCES[i][1]) {
                throw new IllegalStateException("distance ".concat(String.valueOf(DISTANCES[i][0])).concat(" is ")
                        .concat(String.valueOf(d[DISTANCES[i][0]])));
            }
        }
        return d;
    }

    private static void colours(Object t) throws Exception {
        Field f = Menu.field(VIEW.concat("HMITerminalImpl"), "redrawContext");
        Object old = f.get(t);
        Colours c = new Colours();
        copy(VIEW.concat("RedrawContext"), old, c);
        f.set(t, c);
        Menu.log("inner screens: our colours");
    }
}
