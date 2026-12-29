package local.mmireskin;

import de.audi.atip.hmi.view.Screen;
import de.audi.tghu.hmi.view.AbstractWidget;
import de.audi.tghu.hmi.view.ScreenWidget;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * The menus whose entries stand around a ring (sound, phone, the music library) and the large knobs.
 *
 * A ring gets the car in its middle and turns like the main menu (Turning.java).
 */
final class Rings {
    static final int SOUND = 9997, PHONE = 9998, LIBRARY = 9999, KNOB = 10000, NEEDLE = 10004, HAND = 10005, FACE = 10006, MUSIC = 10001, CALLS = 10002, TONE = 10003;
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
    private static final String[] LOUD = {"DisplayController", "Speller", "Matrix", "KeyPanel", "OSD", "TextEditor", "Recording", "BalanceFader", "3D"};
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
        if (area == 10) {
            Object knob = on.find(s, "rotary");
            if (knob != null && knob.getClass().getName().endsWith(".RotaryWidgetD4") && on.at(knob, 251, 107, 300, 300)) {
                knob(s, knob);
                return;
            }
        }
        if (area == 2 && new Playing(on).put(s)) {
            behind(s, MUSIC);
            return;
        }
        Object border = on.find(s, "border");
        if ((area == 2 || area == 3 || area == 7 || area == 10 || area == 22) && border != null && on.at(border, 0, 0, 800, 396)
                && floor(s) == null && on.find(s, "background") == null && on.find(s, "wizard") == null && quiet(s)) {
            behind(s, area == 2 ? MUSIC : area == 10 ? TONE : CALLS);
        }
    }

    /** Lists and notes. Not where a video, a keyboard, a handwriting field or a picture of the car's own is. */
    private boolean quiet(Object w) throws Exception {
        String is = w.getClass().getName();
        for (int i = 0; i < LOUD.length; i++) {
            if (is.indexOf(LOUD[i], is.lastIndexOf('.')) > 0) {
                return false;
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

    /** The middle of every button further from the middle of the ring, more so towards the front, where it is wider. */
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
    private void knob(Screen s, final Object knob) throws Exception {
        behind(s, KNOB);
        on.set(knob, "bitmapIndices", new int[] {FACE, 8047, HAND});
        on.change(knob, field(knob, "scaleInnerRadius"), new Float(116));
        on.change(knob, field(knob, "scaleOuterRadius"), new Float(134));
        on.change(knob, field(knob, "supportsScaleColoring"), Boolean.TRUE);
        on.change(knob, field(knob, "scaleColors"), new int[] {0xffff9632, 0xff4a5160, 0xffffc489});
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

    /** A picture behind everything on the screen. */
    void behind(Screen s, int picture) throws Exception {
        add(s, new Scene(picture));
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
