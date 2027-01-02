package local.mmireskin;

import de.audi.atip.hmi.view.Screen;
import de.audi.tghu.hmi.view.AbstractWidget;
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
 *   name, title and artist, and the station's logo;
 * - the FM list (screen 10024): the logo before each name. Its row gets one more
 *   place for a picture, whose number is the row's frequency: Pictures.java
 *   turns that into the logo;
 * - the bar with the clock, one part that every screen borrows: our font;
 * - drive select (screen 60138): the small picture of the car's height.
 *
 * Only places, sizes, fonts, colours and picture numbers change, no event, key
 * or text. A part that is not as expected is left alone. Every change is noted
 * with what was there before: some parts are shared with another screen and go
 * back for that one, and one fault puts all of them back and ends this for good.
 */
final class Screens extends WidgetRegistry {
    private static final int STATION = 10053, TOP = 100;     /* the screen, and where its texts begin */
    static final int LIST = 10024;
    /* Our own numbers, free in Audi's system pictures. */
    static final int BAR_LEFT = 9990, BAR_RIGHT = 9991, INFO = 9993, NO_LOGO = 9994, PLAYING = 9995, NO_LOGO_LARGE = 9996, LAST = 10017, SHADE = 10017, NOTHING = 8047;
    /* What stays the interface's while our program draws the dark: the rings under the round menus, the station's "FM". */
    private static final int[][] OVER = {{9997, 10040}, {9998, 10041}, {9999, 10042}, {SHADE, 10043}};
    /* The car's height in drive select: the card, five heights, then where it is going: no arrow lit, up, down. */
    private static final int CARD = 10050, HEIGHTS = 10051, STILL = 10056, UP = 10061, DOWN = 10066, LAST_HEIGHT = 10070;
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
    private Logo logo;
    private static Screens one;                         /* the one in use */
    private final Hashtable scenes = new Hashtable();   /* screens with a scene behind them: which windows they want, the part with the shade, its number */
    private Object[] scene;                             /* of the screen that is on, or none */
    private Object[] ofStation;
    private final Rings rings = new Rings(this);
    private boolean off;
    private Object goal;                                /* drive select's part for where the car's height is going, with our pictures */
    private int goes = STILL;

    Screens(Object fontLoader) {
        loader = fontLoader;
        one = this;
    }

    public void newScreenConnected(Screen s) {
        if (!off) {
            try {
                boolean now = s.getID() == STATION;
                if (!now && whole(s)) {
                    back(station);                      /* the screen for storing a station shares its parts; a pop-up does not */
                }
                notes = all;
                walk(s, 0, 0);
                if (s.getID() == Menu.MODES) {
                    levels(s);
                }
                if (s.getID() == LIST && !done.containsKey(s)) {
                    rows(s);
                }
                if (first(s)) {
                    int before = all.size();
                    try {
                        rings.put(s);
                    } catch (Throwable e) {
                        /* Only this screen stays Audi's. */
                        scenes.remove(s);
                        back(all, before);
                        Menu.log("inner screens: as Audi has it, screen ".concat(String.valueOf(s.getID())), e);
                    }
                }
                if (now && station.size() == 0) {
                    notes = station;
                    station(s);
                }
                if (whole(s)) {
                    scene = now ? ofStation : (Object[]) scenes.get(s);
                    background(s);
                }
            } catch (Throwable e) {
                off = true;
                scenes.clear();
                scene = null;
                Menu.behind(0);
                back(station);
                back(all);
                try {
                    if (whole(s)) {
                        solid(s);
                    }
                } catch (Throwable worse) {
                    Menu.log("inner screens: the ground", worse);
                }
                Menu.log("inner screens: Audi's places again, screen ".concat(String.valueOf(s.getID())), e);
            }
        }
        super.newScreenConnected(s);
    }

    public void screenDisconnected(Screen s) {
        Object[] its = s.getID() == STATION ? ofStation : (Object[]) scenes.get(s);
        if (its != null && its == scene) {              /* the next one may be on already */
            scene = null;
            Menu.behind(0);
        }
        if (s.getID() == STATION) {
            back(station);
        }
        super.screenDisconnected(s);
    }

    /** Every screen borrows the same bar with the clock and says so here, before the bar is drawn on it. Audi makes the bar,
     * and its font with it, before ours is there. Should it fail, the bar stays Audi's and nothing else. */
    public void registerWidget(AbstractWidget w, int role, int n, Screen s) {
        if (!off && w != null && w.getClass().getName().endsWith(".StatusBarWidgetD4") && first(w)) {
            Vector before = notes;
            notes = all;
            try {
                font(w, true, 25);
                Object clock = find(w, "clockCell");
                Object[] drawn = (Object[]) get(w, "composites");
                if (clock != null && drawn != null && drawn[1] != null) {       /* drawn already: the text keeps the font it was made with */
                    Menu.method(drawn[1], "clearDrawables", new Class[0]).invoke(drawn[1], new Object[0]);
                    Menu.method(clock, "destroyHWGElements", new Class[0]).invoke(clock, new Object[0]);
                }
                w.setCompositesDirty(true);
                Menu.log("inner screens: our font in the bar with the clock");
            } catch (Throwable e) {
                Menu.log("inner screens: the bar with the clock stays Audi's", e);
            }
            notes = before;
        }
        super.registerWidget(w, role, n, s);
    }

    /** Audi's small picture of the car's height, with our drawings in it. Not as expected: it stays Audi's, all of it. */
    private void levels(Screen s) throws Exception {
        Object card = find(s, "airsuspenionBarsBackground"), now = find(s, "airsuspensionBarsRedFields"), to = find(s, "airsuspensionBarsWhiteFrames");
        if (card == null || done.containsKey(card)) {
            return;
        }
        done.put(card, card);
        boolean fits = now != null && to != null && at(card, 33, 75, 110, 106) && at(now, 71, 88, 44, 60) && at(to, 72, 89, 42, 58)
                && ((int[]) get(now, "bitmapIndices")).length == 6 && ((int[]) get(to, "bitmapIndices")).length == 6;
        for (int i = CARD; fits && i <= LAST_HEIGHT; i++) {
            fits = Skin.ours.containsKey(new Integer(i));
        }
        if (!fits) {
            Menu.log("inner screens: the car's height as Audi draws it");
            return;
        }
        place(now, 33, 75, 110, 106);
        place(to, 33, 75, 110, 106);
        /* Audi paints its bars red on the screen; ours have their colours. */
        change(now, Menu.field(Skin.VIEW.concat("DecoratorWidget"), "modulateColor"), new Integer(WHITE));
        set(card, "bitmapIndices", new int[] {CARD});
        set(now, "bitmapIndices", heights(HEIGHTS));
        set(to, "bitmapIndices", heights(STILL));
        goes = STILL;
        goal = to;
    }

    private static int[] heights(int first) {
        return new int[] {NOTHING, first, first + 1, first + 2, first + 3, first + 4};
    }

    private static int arrow(int way) {
        return way == 3 ? UP : way == 2 ? DOWN : STILL;
    }

    /** Is another arrow to be lit? way: 2 the car goes down, 3 up, else none. */
    static boolean turns(int way) {
        Screens s = one;
        return s != null && !s.off && s.goal != null && s.goes != arrow(way);
    }

    /** On the interface's thread. */
    static void way(int way) throws Exception {
        if (turns(way)) {
            one.goes = arrow(way);
            AbstractWidget w = (AbstractWidget) one.goal;
            Menu.field(Skin.VIEW.concat("AbstractWidget"), "bitmapIndices").set(w, heights(one.goes));
            w.setCompositesDirty(true);
            w.triggerRepaint();
        }
    }

    /** A screen, not a pop-up: those (volume, messages) come here too, are no ScreenWidget and have no ground. The screen
     * below stays on, and what is behind it. 0.27 asked them all the same, and every list was Audi's from the first one on. */
    private static boolean whole(Screen s) throws Exception {
        return Menu.field(Skin.VIEW.concat("ScreenWidget"), "clearColor").getDeclaringClass().isInstance(s);
    }

    /** What is behind the screen. Should it fail, only that is missing: the look of the lists has nothing to do with it. */
    private void background(Screen s) {
        try {
            behind(Menu.hasCar());
            if (scene != null) {
                solid(s);
            }
        } catch (Throwable e) {
            scene = null;
            Menu.behind(0);
            Menu.log("inner screens: nothing behind screen ".concat(String.valueOf(s.getID())), e);
        }
    }

    private static int ground(Screen s) throws Exception {
        return Menu.field(Skin.VIEW.concat("ScreenWidget"), "clearColor").getInt(s);
    }

    /** What the unit clears the screen with: it asked the screen before we heard of it, so what we changed is said again.
     * Without this the car is there and a black ground before it (0.22 to 0.26 in the car). */
    private static void solid(Screen s) throws Exception {
        Object terminal = Menu.field(Skin.VIEW.concat("AbstractWidget"), "terminal").get(s);
        Object graphics = terminal.getClass().getMethod("getHWGManager", new Class[0]).invoke(terminal, new Object[0]);
        graphics.getClass().getMethod("setClearColor", new Class[] {Integer.TYPE}).invoke(graphics, new Object[] {new Integer(ground(s))});
    }

    /** The program with the car has come or gone while the interface runs; on the interface's thread. */
    static void live(boolean on) throws Exception {
        Screens s = one;
        if (s != null && s.scene != null) {
            s.behind(on);
            /* The unit looks which windows a screen wants at its first picture only. */
            s.scene[0].getClass().getMethod("switchToTargetContext", new Class[0]).invoke(s.scene[0], new Object[0]);
            Object shade = s.scene[1];
            shade.getClass().getMethod("setCompositesDirty", new Class[] {Boolean.TYPE}).invoke(shade, new Object[] {Boolean.TRUE});
            ((de.audi.tghu.hmi.view.AbstractWidget) shade).triggerRepaint();
        }
    }

    /** What is behind the screen: our program's window, or nothing. The interface looks which windows the screen wants
     * at the screen's first picture; later it has to be told (live). */
    private void behind(boolean live) throws Exception {
        if (scene == null) {
            Menu.behind(0);
            return;
        }
        scene[0].getClass().getMethod("setStaticContext", new Class[] {Integer.TYPE}).invoke(scene[0], new Object[] {new Integer(live ? Menu.CONTEXT : Menu.DARK)});
        int number = ((Integer) scene[2]).intValue();
        shade(scene[1], live ? over(number) : number);
        Menu.behind(live ? number : 0);
    }

    /** Our program draws the dark over its scene itself: a part of the screen is gone before the next screen is there, and
     * such a picture fills a third of the interface's picture memory, which throws out what is in use when it is full.
     * Without our program it is a picture as before. */
    private static int over(int number) {
        for (int i = 0; i < OVER.length; i++) {
            if (OVER[i][0] == number) {
                return OVER[i][1];
            }
        }
        return NOTHING;
    }

    /** Not noted: what was there before us is noted already (Rings.scene, station), or the part is our own. */
    private static void shade(Object part, int picture) throws Exception {
        Menu.field(Skin.VIEW.concat("AbstractWidget"), "bitmapIndices").set(part, new int[] {picture, picture, picture, picture});
    }

    /** From now on this screen has one of the menu's scenes behind it. It must not have windows of its own. */
    void scene(Screen s, Object shade, int number) throws Exception {
        scenes.put(s, window(s, shade, number));
    }

    private Object[] window(Screen s, Object shade, int number) throws Exception {
        String screen = Skin.VIEW.concat("ScreenWidget");
        Field windows = Menu.field(screen, "displayController");
        if (windows.get(s) != null) {
            throw new IllegalStateException("a screen with windows of its own");
        }
        Object own = Class.forName(Skin.VIEW.concat("DisplayControllerWidget")).newInstance();
        set(own, "parent", s);
        List with = new ArrayList((List) get(s, "children"));
        with.add(own);
        set(s, "children", with);
        change(s, windows, own);
        change(s, Menu.field(screen, "clearColor"), new Integer(0));
        return new Object[] {own, shade, new Integer(number)};
    }

    /** dx, dy: where the part it is in begins. */
    private void walk(Object w, int dx, int dy) throws Exception {
        String is = w.getClass().getName();
        List c = (List) get(w, "children");
        if (done.containsKey(w)) {
            return;
        }
        if (is.endsWith(".SoftKeyWidgetD4")) {
            corner(w, c, dx, dy);
        } else if (c != null && title(w) && get(w, "colors") == null) {
            done.put(w, w);
            set(w, "colors", new int[][] {{BLACK, WHITE, OFF, WHITE}});
        } else if (c == null && title(w) && label(w)) {
            done.put(w, w);
            set(w, "colors", new int[][] {{BLACK, WHITE, OFF, WHITE}});
        } else if (c != null) {
            boolean group = is.endsWith(".view.ContainerWidget");
            int x = group ? dx + field(w, "x").getInt(w) : dx, y = group ? dy + field(w, "y").getInt(w) : dy;
            for (int i = 0; i < c.size(); i++) {
                walk(c.get(i), x, y);
            }
        }
    }

    private boolean title(Object w) throws Exception {
        String name = (String) get(w, "widgetName");
        return name != null && name.startsWith("title") && (at(w, 250, 8, 300, 50) || at(w, 236, 8, 328, 50));
    }

    private void corner(Object key, List c, int dx, int dy) throws Exception {
        for (int i = 0; i < CORNERS.length; i++) {
            int[] k = CORNERS[i];
            if (!at(key, k[0] - dx, k[1] - dy, 208, 44)) {
                continue;
            }
            if (c == null || c.size() == 0) {
                /* A key that says nothing: no line for it. */
                done.put(key, key);
                set(key, "bitmapIndices", new int[] {8047, 8047, 8047, 8047, 8047});
                return;
            }
            for (int j = 0; j < c.size(); j++) {
                if (!label(c.get(j)) && !c.get(j).getClass().getName().endsWith(".ContainerCellWidget") || !at(c.get(j), k[2] - dx, k[3] - dy, 208, 44)) {
                    return;
                }
            }
            done.put(key, key);
            place(key, k[4] - dx, k[5] - dy, 208, 44);
            set(key, "bitmapIndices", new int[] {k[8], k[8], k[8], k[8], k[8]});
            for (int j = 0; j < c.size(); j++) {
                place(c.get(j), k[6] - dx, k[7] - dy, 208, 44);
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
        if (logo == null || with.contains(logo)) {
            logo = new Logo(40, 88, 112, line[0], Menu.field(Skin.VIEW.concat("AbstractLabelWidget"), "text"));
        }
        with.add(logo);
        set(in, "children", without);
        place(in, 0, TOP, 796, 236);
        place(icon, 0, 0, 796, 431);
        set(icon, "depth", new Integer(500));
        set(icon, "autoScaleEnabled", Boolean.FALSE);
        set(icon, "bitmapIndices", new int[] {SHADE, SHADE, SHADE, SHADE});
        set(s, "children", with);
        ofStation = window(s, icon, SHADE);
        place(info, 38, 306 - TOP, 34, 34);
        set(info, "bitmapIndices", new int[] {INFO, INFO, INFO, INFO});
        /* With the frequency on its own line (a setting of the unit) everything is one line further down. */
        boolean one = Boolean.TRUE.equals(Class.forName("de.audi.tghu.tuner.app.Utilities").getMethod("isSinglePiMode", new Class[0]).invoke(null, new Object[0]));
        text(line[0], 172, one ? 116 : 108, 66, 340, true, 46, WHITE);
        if (one) {
            text(line[2], 40, 216, 44, 470, true, 30, WHITE);
            text(line[1], 40, 256, 40, 440, false, 24, GREY);
            text(line[3], 84, 306, 30, 400, false, 22, GREY);
        } else {
            text(line[1], 172, 166, 34, 330, true, 22, ORANGE);
            text(line[3], 40, 216, 44, 470, true, 30, WHITE);
            text(line[2], 40, 256, 40, 440, false, 24, GREY);
        }
        text(more, 84, 306, 30, 400, false, 22, GREY);
    }

    /** One more place in front of a row that begins with the station's name or frequency; the texts stay where they are. */
    private void rows(Screen s) throws Exception {
        Object list = find(s, "tGHUFolderList");
        Object[] kinds = list == null ? null : (Object[]) part("FolderListWidget", "lineDescriptions").get(list);
        if (kinds == null) {
            throw new IllegalStateException("another list");
        }
        for (int i = 0; i < kinds.length; i++) {
            int[] type = (int[]) of(kinds[i], "cellTypes"), column = (int[]) of(kinds[i], "columnMapping"), space = (int[]) of(kinds[i], "cellSpaces");
            int[][] at = (int[][]) of(kinds[i], "cellAttributes"), side = (int[][]) of(kinds[i], "alignment");
            if (type[0] != 1 || column[0] != 5 && column[0] != 6 || at[0][0] != 52 || at[0][1] != 0) {
                continue;
            }
            put(kinds[i], "cellTypes", front(type, 3));
            put(kinds[i], "columnMapping", front(column, 9));
            put(kinds[i], "cellSpaces", front(space, 0));
            put(kinds[i], "cellAttributes", front(at, new int[] {0, 0, 44, 0, -1, 1, 0, 0}));
            put(kinds[i], "alignment", front(side, new int[] {1, 0, 0, -1}));
        }
        List with = new java.util.ArrayList((List) get(s, "children"));
        with.add(new Genre(list));
        set(s, "children", with);
    }

    private static int[] front(int[] a, int first) {
        int[] b = new int[a.length + 1];
        b[0] = first;
        System.arraycopy(a, 0, b, 1, a.length);
        return b;
    }

    private static int[][] front(int[][] a, int[] first) {
        int[][] b = new int[a.length + 1][];
        b[0] = first;
        System.arraycopy(a, 0, b, 1, a.length);
        return b;
    }

    private static Field part(String cls, String name) throws Exception {
        return Menu.field(Skin.VIEW.concat(cls), name);
    }

    private static Object of(Object row, String name) throws Exception {
        return part("ListLineDescription", name).get(row);
    }

    private void put(Object row, String name, Object value) throws Exception {
        Field f = part("ListLineDescription", name);
        notes.addElement(new Object[] {row, f, f.get(row)});
        f.set(row, value);
    }

    Object find(Object w, String name) throws Exception {
        List c = (List) get(w, "children");
        Object hit = named(w, name);
        for (int i = 0; hit == null && c != null && i < c.size(); i++) {
            hit = find(c.get(i), name);
        }
        return hit;
    }

    private void text(Object w, int x, int y, int h, int width, boolean bold, int size, int colour) throws Exception {
        place(w, x, y - TOP, width, h);
        font(w, bold, size);
        set(w, "colors", new int[][] {{BLACK, colour, OFF, colour}});
    }

    void font(Object w, boolean bold, int size) throws Exception {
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

    static boolean label(Object w) {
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

    boolean at(Object w, int x, int y, int width, int height) throws Exception {
        return field(w, "x").getInt(w) == x && field(w, "y").getInt(w) == y && field(w, "width").getInt(w) == width && field(w, "height").getInt(w) == height;
    }

    void place(Object w, int x, int y, int width, int height) throws Exception {
        set(w, "x", new Integer(x));
        set(w, "y", new Integer(y));
        set(w, "width", new Integer(width));
        set(w, "height", new Integer(height));
    }

    Object get(Object w, String name) throws Exception {
        return field(w, name).get(w);
    }

    void set(Object w, String name, Object value) throws Exception {
        Field f = field(w, name);
        notes.addElement(new Object[] {w, f, f.get(w)});
        f.set(w, value);
    }

    int number(Object w, String name) throws Exception {
        return field(w, name).getInt(w);
    }

    void change(Object w, Field f, Object value) throws Exception {
        notes.addElement(new Object[] {w, f, f.get(w)});
        f.set(w, value);
    }

    /** Not seen before. */
    boolean first(Object part) {
        return done.put(part, part) == null;
    }

    /** The last change first. */
    private static void back(Vector v) {
        back(v, 0);
    }

    private static void back(Vector v, int to) {
        for (int i = v.size() - 1; i >= to; i--) {
            Object[] n = (Object[]) v.elementAt(i);
            try {
                ((Field) n[1]).set(n[0], n[2]);
            } catch (Exception e) {
                Menu.log("inner screens: could not put back", e);
            }
        }
        v.setSize(to);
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
