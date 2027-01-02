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
        ROUTE = 10007, ONLINE = 10008, SETUP = 10009, RADIO = 10010, HANDS = 10011, SMART = 10016;
    /* The knobs' colours by HANDS and on: red, white, blue, green, the settings' pale blue. */
    private static final int[] LIT = {0xffff4a42, 0xffe6ebf2, 0xff50a0ff, 0xff5adcaa, 0xff96bcff}, PALER = {0xffffb0ac, 0xffffffff, 0xffbcdcff, 0xffb8f2de, 0xffd6e4ff};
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
    /* The unit's own notes, by the area they speak of: from, to, picture. Not here: the car's, and what has to stay dark. */
    private static final int[][] SYSTEM = {{5, 5, SETUP}, {6, 6, ROUTE}, {7, 8, CALLS}, {10, 10, RADIO}, {11, 15, MUSIC}, {16, 16, ROUTE}, {17, 17, RADIO},
        {18, 18, CALLS}, {19, 19, ROUTE}, {21, 21, ROUTE}, {24, 24, SETUP}, {26, 26, SETUP}, {28, 29, SETUP}, {37, 37, SETUP}, {38, 38, TONE}, {39, 39, ONLINE},
        {44, 44, ROUTE}, {58, 58, ROUTE}, {64, 65, SETUP}, {66, 66, SMART}, {67, 67, MUSIC}};
    private static final String[] LOUD = {"DisplayController", "MapController", "PictureNavController", "TMCDetail", "Speller", "Matrix", "KeyPanel", "OSD", "TextEditor", "Recording", "BalanceFader", "3D"};
    private final Screens on;

    Rings(Screens s) {
        on = s;
    }

    void put(Screen s) throws Exception {
        int area = s.getID() / 10000;
        if (area == 11) {
            pale(s);
        }
        if (area != 6 && !s.getClass().getName().endsWith("3D")) {
            rows(s, s, area);
        }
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
            int c = area == 6 ? 0 : area == 11 ? 4 : area == 4 || area == 5 || area == 23 ? 2 : area == 3 || area == 18 ? 3 : -1;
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

    /** Audi's settings are white: their frame, bar and corners get a pale blue, the words stay white. */
    private void pale(Object w) throws Exception {
        String is = w.getClass().getName();
        int[][] c = (int[][]) on.get(w, "colors");
        if (c != null && c.length == 1 && c[0].length > 3 && c[0][1] == -1 && (w instanceof Screen || is.endsWith(".CursorBarWidgetD4") || is.endsWith(".ScrollBarWidgetD4"))) {
            int[] n = new int[c[0].length];
            System.arraycopy(c[0], 0, n, 0, n.length);
            n[1] = LIT[4];
            on.set(w, "colors", new int[][] {n});
        }
        List in = (List) on.get(w, "children");
        for (int i = 0; in != null && i < in.size(); i++) {
            pale(in.get(i));
        }
    }

    /** The icons before the rows, and a message on its card, wherever Audi has an ordinary menu. */
    private void rows(Screen s, Object w, int area) throws Exception {
        List in = (List) on.get(w, "children");
        if (in == null) {
            return;
        }
        String is = w.getClass().getName();
        if (!is.endsWith(".MenuWidgetD4") && !is.endsWith(".MenuWidgetSDSD4")) {
            for (int i = 0, n = in.size(); i < n; i++) {
                rows(s, in.get(i), area);
            }
            return;
        }
        if (number(w, "x") != 79 || number(w, "width") != 607 || field(w, "cursorBar").get(w) == null) {
            return;
        }
        int[] icon = new int[in.size()];
        AbstractWidget[] row = new AbstractWidget[icon.length];
        int n = 0, texts = 0, others = 0;
        AbstractWidget text = null;
        for (int i = 0; i < icon.length; i++) {
            AbstractWidget r = (AbstractWidget) in.get(i);
            String kind = r.getClass().getName();
            if (kind.endsWith(".MultilineLabelWidget")) {
                if (++texts == 1 && n == 0 && others == 0) {
                    text = r;
                }
                continue;
            }
            int a = kind.endsWith(".CursorBarWidgetD4") || kind.endsWith(".ScrollBarWidgetD4") ? -2 : label(r);
            if (a >= 0 && (a = Rows.icon(a)) >= 0 && Skin.ours.containsKey(new Integer(Marks.GLYPH + 2 * a + 1))) {
                icon[n] = a;
                row[n++] = r;
            } else if (a != -2) {
                others++;
            }
        }
        if (area == 0) {
            int p = picture(0, s.getID());
            area = p == MUSIC || p == RADIO || p == TONE ? 1 : p == CALLS || p == SMART ? 3 : p == SETUP ? 0 : 5;
        }
        int colour = area == 1 || area == 2 || area == 10 ? 1 : area == 3 || area == 7 || area == 18 || area == 22 || area == 24 ? 4 : area == 11 || area == 0 ? 5 : 3;
        if (n > 0 && ((Integer) enumeration(w)).intValue() == -1) {
            AbstractWidget[] r = new AbstractWidget[n];
            int[] k = new int[n];
            System.arraycopy(row, 0, r, 0, n);
            System.arraycopy(icon, 0, k, 0, n);
            last(s, new Marks(w, r, k, colour));
        }
        if (texts == 1 && others == 0 && text != null && number(text, "alignmentH") == 1 && text.isLtr()
                && on.get(text, "colors") == null && field(s, "displayController").get(s) == null) {
            Object title = on.find(s, "subTitle");
            if (title != null && (!title.getClass().getName().endsWith(".SubtitleWidgetD4") || on.get(title, "children") == null || ((List) on.get(title, "children")).size() != 1)) {
                title = null;
            }
            last(s, new Note(on, w, text, title, kind(label(text), icon, n), colour));
        }
    }

    /** What a message is about, by its words or by the answers one may give. */
    private static int kind(int text, int[] icon, int n) {
        int says = Rows.says(text);
        if (says == Note.WARNING) {
            return says;
        }
        boolean yes = false, no = false;
        for (int i = 0; i < n; i++) {
            String a = Rows.name(icon[i]);
            if (a.equals("delete")) {
                return Note.DELETE;
            }
            if (a.equals("refresh")) {
                return Note.WARNING;
            }
            if (a.equals("download") || a.equals("system_update_alt")) {
                return Note.LOAD;
            }
            yes |= a.equals("check");
            no |= a.equals("close");
        }
        return says >= 0 ? says : yes && no ? Note.HELP : Note.INFO;
    }

    private static Object enumeration(Object menu) throws Exception {
        try {
            return field(menu, "enumerationStyle").get(menu);
        } catch (NoSuchFieldException e) {
            return new Integer(-1);
        }
    }

    /** The number of a row's text; -1: it has none of its own. */
    private static int label(Object row) throws Exception {
        String[] names = {"labelId0", "labelId", "labelTextId", "labelTextId0", "labelID", "textId"};
        for (int i = 0; i < names.length; i++) {
            try {
                return field(row, names[i]).getInt(row);
            } catch (NoSuchFieldException e) {
                // the next one then
            } catch (IllegalArgumentException e) {
                // not a number: a list of them
            }
        }
        return -1;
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
            case 4: case 5: case 12: return ROUTE;
            case 24: return SMART;
            case 0:
                for (int i = 0; i < SYSTEM.length; i++) {
                    if (id >= SYSTEM[i][0] && id <= SYSTEM[i][1]) {
                        return SYSTEM[i][2];
                    }
                }
                return 0;
            /* 6, the car: never. Its live 3D model is drawn below the screen and must be seen. */
            case 10: return TONE;
            case 11: return SETUP;
            case 23: return ONLINE;
            default: return 0;
        }
    }

    /** Audi drive select while it is Audi's (Menu puts our picture there once the program has the car): nothing of ours
     * over its live car. Only the names are written without a box: the one the knob is at clear, the others fainter. The
     * frame round the mode that is set (pictures 7 to 12) stays. */
    private void modes(Screen s, final Object ring) throws Exception {
        int[] was = (int[]) on.get(ring, "bitmapIndices"), few = new int[was.length];
        java.util.Arrays.fill(few, 8047);
        System.arraycopy(was, 7, few, 7, 6);
        on.set(ring, "bitmapIndices", few);
        final Field words = field(ring, "labelTextElements"), front = field(ring, "focusedPosition"), card = field(ring, "infoboxState"), how = field(ring, "tooltipMode");
        final List all = (List) on.get(ring, "children");
        List with = new ArrayList((List) on.get(s, "children"));
        with.add(new Watch() {
            private Class seen;
            private java.lang.reflect.Method setOpacity;

            void look() throws Exception {
                Object[] t = (Object[]) words.get(ring);
                int n = all.size(), now = front.getInt(ring);
                for (int i = 0; t != null && card.getInt(ring) == 0 && how.getInt(ring) != Menu.LABELS_OFF && i < t.length; i++) {
                    if (t[i] != null && ((AbstractWidget) all.get(i % n)).isVisible()) {
                        Class cls = t[i].getClass();
                        if (seen != cls) {
                            setOpacity = cls.getMethod("setOpacity", new Class[] {Float.TYPE});
                            seen = cls;
                        }
                        setOpacity.invoke(t[i], new Object[] {new Float(i % n == now ? 1 : .6f)});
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
            int picture = area == 3 ? PHONE : area == 2 ? LIBRARY : SOUND;
            scene(back, picture);
            if (field(s, "displayController").get(s) == null) {
                on.scene(s, back, picture);
            }
        } else {
            behind(s, area == 3 ? PHONE : area == 2 ? LIBRARY : SOUND);
        }
        Object calls = on.find(s, "callstackCount"), list = on.find(s, "combinedCallstack");
        if (calls != null && list != null) {
            badge(s, (AbstractWidget) calls, (AbstractWidget) list);
        }
        add(s, turning.before);
        before(s, ring, new Flat(ring));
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
        final Field scale = field(list, "scaleFactor");
        add(s, new Watch() {
            void look() throws Exception {
                int w = (int) (SIZE * scale.getFloat(list)), x = list.getX() + w * 6 / 10 - 308, y = list.getY() + w / 20 - 263;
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

    /** One of the menu's scenes behind everything on the screen, and a shade over it. A screen that names a layer of its own (the map, a video, the live 3D
     * car) shows it through what it does not paint: nothing of ours goes there. For all others the interface switches
     * those layers off. */
    void behind(Screen s, int picture) throws Exception {
        if (field(s, "displayController").get(s) == null) {
            Scene shade = new Scene(picture);
            add(s, shade);
            on.scene(s, shade, picture);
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

    /** Right before the part the ring is in: what gets the knob before the ring still does. */
    private void before(Screen s, Object ring, Object part) throws Exception {
        List with = new ArrayList((List) on.get(s, "children"));
        for (int i = 0; i < with.size(); i++) {
            if (holds(with.get(i), ring)) {
                with.add(i, part);
                on.set(s, "children", with);
                return;
            }
        }
    }

    private boolean holds(Object w, Object ring) throws Exception {
        List c = w == ring ? null : (List) on.get(w, "children");
        boolean is = w == ring;
        for (int i = 0; !is && c != null && i < c.size(); i++) {
            is = holds(c.get(i), ring);
        }
        return is;
    }

    /** Drawn after all the others, so what it moves stays where it put it. */
    private void last(Screen s, Object part) throws Exception {
        List with = new ArrayList((List) on.get(s, "children"));
        with.add(part);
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
