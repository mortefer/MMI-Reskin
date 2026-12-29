package local.mmireskin;

import de.audi.atip.hmi.view.Screen;
import de.audi.tghu.hmi.view.AbstractWidget;
import de.audi.tghu.hmi.view.ScreenWidget;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * The menus whose entries stand around a ring (sound, phone, the music library, Audi drive select), the large knobs, and
 * the pictures behind lists.
 *
 * A ring gets the car in its middle and turns like the main menu (Turning.java).
 */
final class Rings {
    static final int SOUND = 9997, PHONE = 9998, LIBRARY = 9999, KNOB = 10000, NEEDLE = 10004, HAND = 10005, FACE = 10006, MUSIC = 10001, CALLS = 10002, TONE = 10003,
        ROUTE = 10007, ONLINE = 10008, SETUP = 10009, RADIO = 10010, HANDS = 10011;
    /* The knobs' colours by HANDS and on: red, white, blue, green. */
    private static final int[] LIT = {0xffff4a42, 0xffe6ebf2, 0xff50a0ff, 0xff5adcaa}, PALER = {0xffffb0ac, 0xffffffff, 0xffbcdcff, 0xffb8f2de};
    private static final int SIZE = 112;                /* of our buttons' pictures */
    private static final float GROWN = 1.2f;            /* the small knobs among them, to match */
    /* pictures of Audi's ring buttons that ours are drawn for: from, to */
    private static final int[][] WAS = {
        {108000, 108002}, {108003, 108005}, {108016, 108018}, {108055, 108057},
        {38007, 38009}, {38010, 38012}, {38013, 38015}, {38016, 38018}, {38019, 38021},
        {38022, 38024}, {38081, 38083}, {38084, 38086}, {38088, 38089}, {38090, 38091},
        {28236, 28238}, {28239, 28241}, {28244, 28246}, {28249, 28251}, {28254, 28256},
        {28259, 28263}, {28264, 28266}, {28269, 28273}, {28274, 28276}, {28277, 28279},
        {28282, 28284}, {28287, 28289}, {28290, 28292}, {28295, 28297}, {28313, 28315},
        {28464, 28466}, {28467, 28469}};
    /* The radio's settings, from and to: only they have a picture behind them, the lists of stations have not. */
    private static final int[][] RADIO_SETUP = {{10036, 10045}, {10093, 10093}, {10102, 10110}, {10120, 10121}, {10132, 10132}};
    private static final String[] LOUD = {"DisplayController", "MapController", "PictureNavController", "TMCDetail", "Speller", "Matrix", "KeyPanel", "OSD", "TextEditor", "Recording", "BalanceFader", "3D"};
    private final Screens on;

    Rings(Screens s) {
        on = s;
    }

    void put(Screen s) throws Exception {
        int area = s.getID() / 10000;
        if (area == 10 || area == 3 || area == 2) {
            Object ring = on.find(s, "wizard");
            if (ring != null && ring.getClass().getName().endsWith(".WizardWidgetD4") && on.at(ring, 58, 132, 684, 229)) {
                ring((ScreenWidget) s, ring, area);
            }
        }
        if (area == 6) {
            Object ring = on.find(s, "wizard");
            if (ring != null && ring.getClass().getName().endsWith(".WizardWidget3D") && on.at(ring, 58, 132, 684, 229)) {
                modes(s, ring);
                return;
            }
        }
        Object knob = kind(s, ".RotaryWidgetD4");
        if (knob != null && number(knob, "width") == 300 && number(knob, "height") == 300) {
            if (area == 10 && on.at(knob, 251, 107, 300, 300)) {
                behind(s, KNOB);
                knob(s, knob, HAND, 0xffff9632, 0xffffc489);
                return;
            }
            int c = area == 6 ? 0 : area == 11 ? 1 : area == 4 || area == 5 || area == 23 ? 2 : area == 3 || area == 18 ? 3 : -1;
            if (c >= 0) {
                knob(s, knob, HANDS + c, LIT[c], PALER[c]);
            }
        }
        if (area == 2 && new Playing(on).put(s)) {
            behind(s, MUSIC);
            return;
        }
        Object border = on.find(s, "border");
        int picture = picture(area, s.getID());
        if (picture > 0 && border != null && on.at(border, 0, 0, 800, 396)
                && !s.getClass().getName().endsWith("3D")
                && floor(s) == null && on.find(s, "background") == null && on.find(s, "wizard") == null
                && on.find(s, "tGHUFolderList") == null && quiet(s)) {
            behind(s, picture);
        }
    }

    private static int picture(int area, int id) {
        switch (area) {
            case 1:
                for (int i = 0; i < RADIO_SETUP.length; i++) {
                    if (id >= RADIO_SETUP[i][0] && id <= RADIO_SETUP[i][1]) {
                        return RADIO;
                    }
                }
                return 0;
            case 2: return MUSIC;
            case 3: case 7: case 18: case 22: return CALLS;
            case 4: case 5: return ROUTE;
            /* 6, the car: never. Its live 3D model is drawn below the screen and must be seen. */
            case 10: return TONE;
            case 11: return SETUP;
            case 23: return ONLINE;
            default: return 0;
        }
    }

    /** Audi drive select: the 3D engine draws the car, the ring and its buttons, and all of that stays as it is, with
     * nothing of ours over it. Only the names are written without a box: the chosen one clear, the others fainter. */
    private void modes(Screen s, final Object ring) throws Exception {
        int[] none = new int[((int[]) on.get(ring, "bitmapIndices")).length];
        java.util.Arrays.fill(none, 8047);
        on.set(ring, "bitmapIndices", none);
        final Field words = field(ring, "labelTextElements"), front = field(ring, "focusedPosition"), card = field(ring, "infoboxState");
        final List all = (List) on.get(ring, "children");
        List with = new ArrayList((List) on.get(s, "children"));
        with.add(new Watch() {
            void look() throws Exception {
                Object[] t = (Object[]) words.get(ring);
                int n = all.size(), now = front.getInt(ring);
                for (int i = 0; t != null && card.getInt(ring) == 0 && i < t.length; i++) {
                    if (t[i] != null && ((AbstractWidget) all.get(i % n)).isVisible()) {
                        t[i].getClass().getMethod("setOpacity", new Class[] {Float.TYPE}).invoke(t[i], new Object[] {new Float(i % n == now ? 1 : .6f)});
                    }
                }
            }
        });
        on.set(s, "children", with);
    }

    /** The first part of a kind. */
    private Object kind(Object w, String name) throws Exception {
        if (w.getClass().getName().endsWith(name)) {
            return w;
        }
        List c = (List) on.get(w, "children");
        Object hit = null;
        for (int i = 0; hit == null && c != null && i < c.size(); i++) {
            hit = kind(c.get(i), name);
        }
        return hit;
    }

    private static int number(Object w, String name) throws Exception {
        return field(w, name).getInt(w);
    }

    /** Lists and notes. Not where a video, a keyboard, a handwriting field or a picture of the car's own is. */
    private boolean quiet(Object w) throws Exception {
        for (Class k = w.getClass(); k != null; k = k.getSuperclass()) {      /* the map's part is a kind of DisplayController */
            String is = k.getName();
            for (int i = 0; i < LOUD.length; i++) {
                if (is.indexOf(LOUD[i], is.lastIndexOf('.')) > 0) {
                    return false;
                }
            }
        }
        List c = (List) on.get(w, "children");
        for (int i = 0; c != null && i < c.size(); i++) {
            if (!quiet(c.get(i))) {
                return false;
            }
        }
        return true;
    }

    private void ring(ScreenWidget s, Object ring, int area) throws Exception {
        List all = (List) on.get(ring, "children");
        int[] size = new int[all.size()];
        for (int i = 0; i < size.length; i++) {
            Object b = all.get(i);
            int[] p = (int[]) on.get(b, "bitmapIndices");
            if (b.getClass().getName().endsWith(".RotaryButtonWidgetD4")) {
                String[] round = {"baseRadius", "scaleInnerRadius", "scaleOuterRadius"};
                for (int k = 0; k < round.length; k++) {
                    on.change(b, field(b, round[k]), new Float(field(b, round[k]).getFloat(b) * GROWN));
                }
                on.change(b, field(b, "rotationCenterX"), new Integer(Math.round(field(b, "rotationCenterX").getInt(b) * GROWN)));
                on.change(b, field(b, "rotationCenterY"), new Integer(Math.round(field(b, "rotationCenterY").getInt(b) * GROWN)));
                size[i] = (int) (field(b, "scaleOuterRadius").getFloat(b) * 2);
                on.set(b, "bitmapIndices", new int[] {p[0], p[1], p[2], p[3], NEEDLE});
            } else {
                for (int k = 0; k < WAS.length && p != null && p.length > 1; k++) {
                    if (p[1] >= WAS[k][0] && p[1] <= WAS[k][1]) {
                        size[i] = SIZE;
                    }
                }
                if (size[i] == 0) {
                    throw new IllegalStateException("another button");
                }
                on.change(b, field(b, "mirrorEnabled"), Boolean.FALSE);
            }
        }
        /* No light on the ring, no box and no arrow at the name: the place at the front says what is chosen. */
        int[] none = new int[((int[]) on.get(ring, "bitmapIndices")).length];
        java.util.Arrays.fill(none, 8047);
        on.set(ring, "bitmapIndices", none);
        Turning turning = new Turning(on, ring, all, size);
        Object back = floor(s);
        if (back != null) {
            scene(back, area == 3 ? PHONE : area == 2 ? LIBRARY : SOUND);
        } else {
            behind(s, area == 3 ? PHONE : area == 2 ? LIBRARY : SOUND);
        }
        Object calls = on.find(s, "callstackCount"), list = on.find(s, "combinedCallstack");
        if (calls != null && list != null) {
            badge(s, (AbstractWidget) calls, (AbstractWidget) list);
        }
        add(s, turning.before);
        List with = new ArrayList((List) on.get(s, "children"));
        with.add(turning.after);
        on.set(s, "children", with);
    }

    /** The part that draws Audi's own ring, whatever its name. */
    private Object floor(Object w) throws Exception {
        int[] p = (int[]) on.get(w, "bitmapIndices");
        if (p != null && p.length > 0 && p[0] == 8243) {
            return w;
        }
        List c = (List) on.get(w, "children");
        Object hit = null;
        for (int i = 0; hit == null && c != null && i < c.size(); i++) {
            hit = floor(c.get(i));
        }
        return hit;
    }

    /** The number of missed calls stays at the call list's button, wherever that is. */
    private void badge(Screen s, final AbstractWidget calls, final AbstractWidget list) throws Exception {
        add(s, new Watch() {
            void look() throws Exception {
                int w = (int) (SIZE * field(list, "scaleFactor").getFloat(list)), x = list.getX() + w * 6 / 10 - 308, y = list.getY() + w / 20 - 263;
                if (list.isVisible() && list.getX() > 0 && (calls.getX() != x || calls.getY() != y)) {
                    calls.setX(x);
                    calls.setY(y);
                    calls.setCompositesDirty(true);
                }
            }
        });
    }

    /** Its scale is lit up to where the knob stands. */
    private void knob(Screen s, final Object knob, int hand, int lit1, int paler) throws Exception {
        on.set(knob, "bitmapIndices", new int[] {FACE, 8047, hand});
        on.change(knob, field(knob, "scaleInnerRadius"), new Float(116));
        on.change(knob, field(knob, "scaleOuterRadius"), new Float(134));
        on.change(knob, field(knob, "supportsScaleColoring"), Boolean.TRUE);
        on.change(knob, field(knob, "scaleColors"), new int[] {lit1, 0xff4a5160, paler});
        final Field now = field(knob, "currentValue"), lit = field(knob, "scaleColorMedialPosition");
        add(s, new Watch() {
            void look() throws Exception {
                int v = now.getInt(knob);
                if (lit.getInt(knob) != v) {
                    lit.setInt(knob, v);
                    ((AbstractWidget) knob).setCompositesDirty(true);
                }
            }
        });
    }

    /** A picture behind everything on the screen. A screen that names a layer of its own (the map, a video, the live 3D
     * car) shows it through what it does not paint: nothing of ours goes there. For all others the interface switches
     * those layers off. */
    void behind(Screen s, int picture) throws Exception {
        if (field(s, "displayController").get(s) == null) {
            add(s, new Scene(picture));
        }
    }

    private void scene(Object back, int picture) throws Exception {
        on.place(back, 0, 0, 796, 431);
        on.set(back, "bitmapIndices", new int[] {picture, picture, picture, picture});
        on.set(back, "autoScaleEnabled", Boolean.FALSE);
    }

    private void add(Screen s, Object part) throws Exception {
        List with = new ArrayList((List) on.get(s, "children"));
        with.add(0, part);
        on.set(s, "children", with);
    }

    static Field field(Object w, String name) throws Exception {
        for (Class c = w.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                // one further up has it
            }
        }
        throw new NoSuchFieldException(name);
    }
}
