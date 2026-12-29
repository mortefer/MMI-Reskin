package local.mmireskin;

import de.audi.atip.hmi.view.Screen;
import de.audi.tghu.hmi.view.WidgetRegistry;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Vector;

/**
 * Moves the parts of a screen to where our look wants them.
 *
 * The interface tells its widget registry about every screen just before the
 * screen's parts are drawn. This is that registry; before it passes the word on
 * it looks through the parts:
 *
 * - corner buttons and the title, on every screen: only where they are in
 *   Audi's usual places and hold nothing but a text;
 * - the FM station that plays (screen 10053): the car with the waves, a large
 *   name, title and artist.
 *
 * Only places, sizes, fonts, colours and picture numbers change, no event, key
 * or text. A part that is not as expected is left alone. Every change is noted
 * with what was there before: some parts are shared with another screen and go
 * back for that one, and one fault puts all of them back and ends this for good.
 */
final class Screens extends WidgetRegistry {
    private static final int STATION = 10053, TOP = 134;     /* the screen, and where its texts begin */
    /* Our own numbers, free in Audi's system pictures. */
    static final int BAR_LEFT = 9990, BAR_RIGHT = 9991, CAR = 9992, INFO = 9993;
    private static final int BLACK = 0xff000000, WHITE = 0xffffffff, PALE = 0xffdfe3ea, GREY = 0xffb4bbc7, ORANGE = 0xffff9632, OFF = 0x4dffffff;
    /* corner buttons: x, y, then their text's x, y; ours in the same order, and the picture */
    private static final int[][] CORNERS = {
        {16, 55, 21, 11, 0, 0, 26, 8, BAR_LEFT}, {16, 373, 21, 387, 0, 372, 26, 380, BAR_LEFT},
        {587, 55, 572, 11, 752, 0, 558, 8, BAR_RIGHT}, {587, 373, 572, 387, 752, 372, 558, 380, BAR_RIGHT}};

    private final Object loader;
    private final Hashtable fields = new Hashtable();
    private final Hashtable done = new Hashtable();     /* parts that are ours already */
    private final Vector station = new Vector(), all = new Vector();      /* what was there before: part, field, value */
    private Vector notes = all;
    private boolean off;

    Screens(Object fontLoader) {
        loader = fontLoader;
    }

    public void newScreenConnected(Screen s) {
        if (!off) {
            try {
                boolean now = s.getID() == STATION;
                if (!now) {
                    back(station);
                }
                notes = all;
                walk(s);
                if (now && station.size() == 0) {
                    notes = station;
                    station(s);
                }
            } catch (Throwable e) {
                off = true;
                back(station);
                back(all);
                Menu.log("inner screens: Audi's places again, screen ".concat(String.valueOf(s.getID())), e);
            }
        }
        super.newScreenConnected(s);
    }

    private void walk(Object w) throws Exception {
        List c = (List) get(w, "children");
        if (c == null || done.containsKey(w)) {
            return;
        }
        String is = w.getClass().getName();
        if (is.endsWith(".SoftKeyWidgetD4")) {
            corner(w, c);
        } else if (is.endsWith(".ContainerCellWidget") && at(w, 250, 8, 300, 50) && "title".equals(get(w, "widgetName")) && get(w, "colors") == null) {
            done.put(w, w);
            set(w, "colors", new int[][] {{BLACK, WHITE, OFF, WHITE}});
        } else {
            for (int i = 0; i < c.size(); i++) {
                walk(c.get(i));
            }
        }
    }

    private void corner(Object key, List c) throws Exception {
        for (int i = 0; i < CORNERS.length; i++) {
            int[] k = CORNERS[i];
            if (!at(key, k[0], k[1], 208, 44)) {
                continue;
            }
            for (int j = 0; j < c.size(); j++) {
                if (!label(c.get(j)) || !at(c.get(j), k[2], k[3], 208, 44)) {
                    return;
                }
            }
            done.put(key, key);
            place(key, k[4], k[5], 208, 44);
            set(key, "bitmapIndices", new int[] {k[8], k[8], k[8], k[8], k[8]});
            for (int j = 0; j < c.size(); j++) {
                place(c.get(j), k[6], k[7], 208, 44);
                font(c.get(j), true, 23);
            }
            return;
        }
    }

    private void station(Screen s) throws Exception {
        Object box = named(s, "infoboxD4"), in = box == null ? null : named(box, "container");
        if (in == null || !at(box, 16, 104, 768, 236) || !at(in, 34, 124, 738, 236)) {
            throw new IllegalStateException("another station screen");
        }
        Object[] line = new Object[4];
        for (int i = 0; i < 4; i++) {
            line[i] = named(in, "line".concat(String.valueOf(i + 1)));
            if (!label(line[i])) {
                throw new IllegalStateException("another line");
            }
        }
        Object icon = named(in, "iconTuner"), info = named(in, "iconRadiotext"), more = named(in, "line6");
        if (icon == null || info == null || more == null || !at(icon, 535, 1, 194, 194)) {
            throw new IllegalStateException("another picture");
        }
        /* The box itself: not to be seen. It takes its height from what it holds, so that stays. */
        set(box, "colors", new int[][] {{0, 0, 0, 0}});
        set(box, "bitmapIndices", new int[] {8047, 8047});
        /* The box puts what it holds before the corner buttons, so the picture hangs on the screen itself instead. */
        List with = new ArrayList((List) get(s, "children")), without = new ArrayList((List) get(in, "children"));
        without.remove(icon);
        with.add(icon);
        set(in, "children", without);
        set(s, "children", with);
        place(in, 0, TOP, 796, 236);
        place(icon, 0, 0, 796, 431);
        set(icon, "depth", new Integer(500));
        set(icon, "autoScaleEnabled", Boolean.FALSE);
        set(icon, "bitmapIndices", new int[] {CAR, CAR, CAR, CAR});
        place(info, 38, 312 - TOP, 34, 34);
        set(info, "bitmapIndices", new int[] {INFO, INFO, INFO, INFO});
        text(line[0], 134, 74, 470, true, 52, WHITE);
        /* With the frequency on its own line (a setting of the unit) everything is one line further down. */
        boolean one = Boolean.TRUE.equals(Class.forName("de.audi.tghu.tuner.app.Utilities").getMethod("isSinglePiMode", new Class[0]).invoke(null, new Object[0]));
        if (one) {
            text(line[2], 218, 44, 470, true, 30, WHITE);
            text(line[1], 256, 40, 440, false, 24, GREY);
            text(line[3], 336, 32, 440, false, 22, GREY);
        } else {
            text(line[1], 192, 34, 440, true, 22, ORANGE);
            text(line[3], 230, 44, 470, true, 30, WHITE);
            text(line[2], 268, 40, 440, false, 24, GREY);
        }
        text(more, 336, 32, 440, false, 22, GREY);
    }

    private void text(Object w, int y, int h, int width, boolean bold, int size, int colour) throws Exception {
        place(w, 40, y - TOP, width, h);
        font(w, bold, size);
        set(w, "colors", new int[][] {{BLACK, colour, OFF, colour}});
    }

    private void font(Object w, boolean bold, int size) throws Exception {
        String name = (String) Menu.field(Skin.VIEW.concat("FontLoader"), bold ? "STANDARD_FONT_BOLD" : "STANDARD_FONT_PLAIN").get(null);
        Object f = loader.getClass().getMethod("getFont", new Class[] {name.getClass(), Integer.TYPE, Integer.TYPE})
                .invoke(loader, new Object[] {name, new Integer(bold ? 2 : 0), new Integer(size)});
        if (f == null) {
            throw new IllegalStateException("no font");
        }
        Object few = Array.newInstance(f.getClass(), 4);
        for (int i = 0; i < 4; i++) {
            Array.set(few, i, f);
        }
        set(w, "fonts", few);
    }

    private static boolean label(Object w) {
        for (Class c = w == null ? null : w.getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().endsWith(".view.LabelWidget")) {
                return true;
            }
        }
        return false;
    }

    private Object named(Object w, String name) throws Exception {
        List c = (List) get(w, "children");
        for (int i = 0; c != null && i < c.size(); i++) {
            if (name.equals(get(c.get(i), "widgetName"))) {
                return c.get(i);
            }
        }
        return null;
    }

    private boolean at(Object w, int x, int y, int width, int height) throws Exception {
        return field(w, "x").getInt(w) == x && field(w, "y").getInt(w) == y && field(w, "width").getInt(w) == width && field(w, "height").getInt(w) == height;
    }

    private void place(Object w, int x, int y, int width, int height) throws Exception {
        set(w, "x", new Integer(x));
        set(w, "y", new Integer(y));
        set(w, "width", new Integer(width));
        set(w, "height", new Integer(height));
    }

    private Object get(Object w, String name) throws Exception {
        return field(w, name).get(w);
    }

    private void set(Object w, String name, Object value) throws Exception {
        Field f = field(w, name);
        notes.addElement(new Object[] {w, f, f.get(w)});
        f.set(w, value);
    }

    /** The last change first. */
    private static void back(Vector v) {
        for (int i = v.size() - 1; i >= 0; i--) {
            Object[] n = (Object[]) v.elementAt(i);
            try {
                ((Field) n[1]).set(n[0], n[2]);
            } catch (Exception e) {
                Menu.log("inner screens: could not put back", e);
            }
        }
        v.removeAllElements();
    }

    private Field field(Object w, String name) throws Exception {
        Field f = (Field) fields.get(name);
        if (f == null) {
            f = Menu.field(Skin.VIEW.concat(name.startsWith("autoScale") ? "DecoratorWidget" : "AbstractWidget"), name);
            fields.put(name, f);
        }
        return f;
    }
}
