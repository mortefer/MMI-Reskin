package local.mmireskin;

import de.audi.tghu.hmi.view.AbstractWidget;
import java.lang.reflect.Field;
import java.util.List;

/**
 * A ring menu that turns as the main menu does: the chosen entry comes to the front, large and in its colour, with its
 * name below; the others get smaller and fainter the further they are.
 *
 * Audi's ring stands still and moves a light round it. That movement is kept and drives ours: the light's places are
 * set at equal steps, so where the light is says how far the ring has turned, also half way and with a fast knob.
 */
final class Turning {
    private static final float WIDE = 350, DEEP = 100;                                      /* skin_inner.py, RING: the same */
    private static final int X = 396, Y = 190, NAME = 372, LARGE = 32;
    private static final float[] SIZES = {1, .70f, .60f, .54f, .50f}, SEEN = {1, 1, .7f, .4f, .4f};
    private final Screens on;
    private final Object ring;
    private final List buttons;
    private final int[] size;               /* of each button's picture: they are square */
    private final Field light, places, chosen, words, card, moves;

    Turning(Screens s, Object r, List b, int[] z) throws Exception {
        on = s;
        ring = r;
        buttons = b;
        size = z;
        light = Rings.field(r, "highlightPosition");
        places = Rings.field(r, "highlightPositions");
        chosen = Rings.field(r, "focusedPosition");
        words = Rings.field(r, "labelTextElements");
        card = Rings.field(r, "infoboxState");
        moves = Rings.field(r, "highlightAnimation");
        s.font(r, true, LARGE);
    }

    /** Before the buttons are drawn. */
    final Watch before = new Watch() {
        void look() throws Exception {
            place();
        }
    };

    /** After Audi's ring has put the names where it wants them. */
    final Watch after = new Watch() {
        void look() throws Exception {
            name();
            for (int i = 0; i < buttons.size(); i++) {
                plain(buttons.get(i));
            }
        }
    };

    private static float between(float[] of, float at) {
        int i = (int) at;
        return i >= of.length - 1 ? of[of.length - 1] : of[i] + (of[i + 1] - of[i]) * (at - i);
    }

    private void place() throws Exception {
        int n = buttons.size(), all = 0, now = chosen.getInt(ring);
        float[] step = new float[n];
        for (int i = 0; i < n; i++) {
            if (((AbstractWidget) buttons.get(i)).isVisible()) {
                all++;
            }
        }
        if (all == 0) {
            return;
        }
        for (int i = 0, k = 0; i < n; i++) {
            step[i] = (360 - 360f * k / all) % 360;
            if (((AbstractWidget) buttons.get(i)).isVisible()) {
                k++;
            }
        }
        float[] was = (float[]) places.get(ring);
        boolean same = was != null && was.length == n;
        for (int i = 0; same && i < n; i++) {
            same = was[i] == step[i];
        }
        if (!same) {
            places.set(ring, step);
        }
        Object m = moves.get(ring);
        if (now >= 0 && now < n && (m == null || !Rings.field(m, "isAnimating").getBoolean(m))) {
            light.setFloat(ring, step[now]);
        }
        float turned = (360 - light.getFloat(ring)) * all / 360;
        for (int i = 0, k = 0; i < n; i++) {
            AbstractWidget b = (AbstractWidget) buttons.get(i);
            if (!b.isVisible()) {
                continue;
            }
            float far = k++ - turned;
            while (far > all / 2f) {
                far -= all;
            }
            while (far < -all / 2f) {
                far += all;
            }
            double a = far * 2 * Math.PI / all;
            float z = between(SIZES, Math.abs(far)), o = between(SEEN, Math.abs(far));
            put(b, X + (int) Math.round(WIDE * Math.sin(a) - size[i] * z / 2), Y + (int) Math.round(DEEP * Math.cos(a) - size[i] * z / 2), z);
            faint(b, o);
        }
    }

    private void put(AbstractWidget b, int x, int y, float z) throws Exception {
        Field f = Rings.field(b, "scaleFactor");
        if (b.getX() != x || b.getY() != y || f.getFloat(b) != z) {
            b.setX(x);
            b.setY(y);
            f.setFloat(b, z);
            b.setCompositesDirty(true);
        }
    }

    /** Only the button's outermost layer: what lies in it would be made fainter twice. */
    private void faint(AbstractWidget b, float o) throws Exception {
        Rings.field(b, "opacity").setFloat(b, o);
        Object[] c = (Object[]) Rings.field(b, "composites").get(b);
        if (c != null && c.length > 0 && c[0] != null) {
            opacity(c[0], o);
        }
    }

    private static void opacity(Object layer, float o) throws Exception {
        layer.getClass().getMethod("setOpacity", new Class[] {Float.TYPE}).invoke(layer, new Object[] {new Float(o)});
    }

    /** The small knobs always want a reflection below them; the name stands there. */
    private static void plain(Object b) throws Exception {
        if (!b.getClass().getName().endsWith(".RotaryButtonWidgetD4")) {
            return;
        }
        Object[] c = (Object[]) Rings.field(b, "composites").get(b);
        Object[] in = c == null || c.length < 3 || c[2] == null ? new Object[0] : (Object[]) c[2].getClass().getMethod("getAllDrawables", new Class[0]).invoke(c[2], new Object[0]);
        for (int i = 0; i < in.length; i++) {
            if (in[i] != null) {
                in[i].getClass().getMethod("enableMirror", new Class[] {Boolean.TYPE}).invoke(in[i], new Object[] {Boolean.FALSE});
            }
        }
    }

    private static int width(Object text) throws Exception {
        return text == null ? 0 : ((Integer) text.getClass().getMethod("getWidth", new Class[0]).invoke(text, new Object[0])).intValue();
    }

    /** One name, below the front button. Audi breaks a long one into two lines: here they stand side by side if there is room. */
    private void name() throws Exception {
        Object[] t = (Object[]) words.get(ring);
        int n = buttons.size(), now = chosen.getInt(ring);
        if (t == null || t.length < 2 * n || card.getInt(ring) != 0) {
            return;
        }
        for (int i = 0; i < n; i++) {
            Object one = t[i], two = t[i + n];
            boolean seen = i == now && ((AbstractWidget) buttons.get(i)).isVisible();
            if (one != null) {
                opacity(one, seen ? 1 : 0);
            }
            if (two != null) {
                opacity(two, seen ? 1 : 0);
            }
            if (seen && one != null) {
                int a = width(one), b = width(two), gap = two == null ? 0 : 8;
                if (a + gap + b <= 700) {
                    move(one, X - (a + gap + b) / 2, NAME);
                    move(two, X - (a + gap + b) / 2 + a + gap, NAME);
                } else {
                    move(one, X - a / 2, NAME - 12);
                    move(two, X - b / 2, NAME + 18);
                }
            }
        }
    }

    private static void move(Object text, int x, int y) throws Exception {
        if (text != null) {
            text.getClass().getMethod("setPosition", new Class[] {Integer.TYPE, Integer.TYPE}).invoke(text, new Object[] {new Integer(x), new Integer(y)});
        }
    }
}
