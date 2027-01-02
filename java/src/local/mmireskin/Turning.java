package local.mmireskin;

import de.audi.tghu.hmi.view.AbstractWidget;
import fi.hybrid.hwg.Bitmap;
import fi.hybrid.hwg.Composite;
import fi.hybrid.hwg.Drawable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * A ring menu that turns as the main menu does: the chosen entry comes to the front, large and in its colour, with its
 * name below; the others get smaller and fainter the further they are.
 *
 * Audi's ring stands still and moves a light round it. That movement is kept and drives ours: the light's places are
 * set at equal steps, so where the light is says how far the ring has turned, also half way and with a fast knob.
 *
 * This runs on the interface's thread on every picture. Reflection lookups and the few values that stay the same are
 * kept between calls, so a turn costs the moving parts only (2027-01-01).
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
    private final Field[] scale, opacity, composites;
    private final Method[] outer, wordOpacity, wordMove;
    private final Class[] outerClass, wordOpacityClass, wordMoveClass;
    private final boolean[] visible, rotary;
    private float[] step;
    private Field animating;
    private Class animatingClass;
    private Class widthClass;
    private Method widthMethod;
    private int lastAll = -1;

    Turning(Screens s, Object r, List b, int[] z) throws Exception {
        on = s;
        ring = r;
        buttons = b;
        size = z;
        int n = b.size();
        light = Rings.field(r, "highlightPosition");
        places = Rings.field(r, "highlightPositions");
        chosen = Rings.field(r, "focusedPosition");
        words = Rings.field(r, "labelTextElements");
        card = Rings.field(r, "infoboxState");
        moves = Rings.field(r, "highlightAnimation");
        scale = new Field[n];
        opacity = new Field[n];
        composites = new Field[n];
        outer = new Method[n];
        outerClass = new Class[n];
        visible = new boolean[n];
        rotary = new boolean[n];
        step = new float[n];
        wordOpacity = new Method[2 * n];
        wordMove = new Method[2 * n];
        wordOpacityClass = new Class[2 * n];
        wordMoveClass = new Class[2 * n];
        for (int i = 0; i < n; i++) {
            Object one = b.get(i);
            scale[i] = Rings.field(one, "scaleFactor");
            opacity[i] = Rings.field(one, "opacity");
            composites[i] = Rings.field(one, "composites");
            rotary[i] = one.getClass().getName().endsWith(".RotaryButtonWidgetD4");
        }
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
                plain(i, buttons.get(i));
            }
        }
    };

    private static float between(float[] of, float at) {
        int i = (int) at;
        return i >= of.length - 1 ? of[of.length - 1] : of[i] + (of[i + 1] - of[i]) * (at - i);
    }

    private Field animatingField(Object m) throws Exception {
        if (animating == null || m.getClass() != animatingClass) {
            animating = Rings.field(m, "isAnimating");
            animatingClass = m.getClass();
        }
        return animating;
    }

    private void place() throws Exception {
        int n = buttons.size(), all = 0;
        boolean changed = false;
        for (int i = 0; i < n; i++) {
            boolean on = ((AbstractWidget) buttons.get(i)).isVisible();
            if (on != visible[i]) {
                visible[i] = on;
                changed = true;
            }
            if (on) {
                all++;
            }
        }
        if (all == 0) {
            return;
        }
        if (changed || all != lastAll) {
            lastAll = all;
            float[] next = new float[n];
            for (int i = 0, k = 0; i < n; i++) {
                next[i] = (360 - 360f * k / all) % 360;
                if (visible[i]) {
                    k++;
                }
            }
            float[] was = (float[]) places.get(ring);
            boolean same = was != null && was.length == n;
            for (int i = 0; same && i < n; i++) {
                same = was[i] == next[i];
            }
            if (!same) {
                places.set(ring, next);
            }
            step = next;
        }
        int now = chosen.getInt(ring);
        Object m = moves.get(ring);
        if (now >= 0 && now < n && (m == null || !animatingField(m).getBoolean(m))) {
            light.setFloat(ring, step[now]);
        }
        float turned = (360 - light.getFloat(ring)) * all / 360;
        for (int i = 0, k = 0; i < n; i++) {
            if (!visible[i]) {
                continue;
            }
            AbstractWidget b = (AbstractWidget) buttons.get(i);
            float far = k++ - turned;
            while (far > all / 2f) {
                far -= all;
            }
            while (far < -all / 2f) {
                far += all;
            }
            double a = far * 2 * Math.PI / all;
            float z = between(SIZES, Math.abs(far)), o = between(SEEN, Math.abs(far));
            put(i, b, X + (int) Math.round(WIDE * Math.sin(a) - size[i] * z / 2), Y + (int) Math.round(DEEP * Math.cos(a) - size[i] * z / 2), z);
            faint(i, b, o);
        }
    }

    private void put(int i, AbstractWidget b, int x, int y, float z) throws Exception {
        if (b.getX() != x || b.getY() != y || scale[i].getFloat(b) != z) {
            b.setX(x);
            b.setY(y);
            scale[i].setFloat(b, z);
            b.setCompositesDirty(true);
        }
    }

    /** Only the button's outermost layer: what lies in it would be made fainter twice. */
    private void faint(int i, AbstractWidget b, float o) throws Exception {
        opacity[i].setFloat(b, o);
        Object[] c = (Object[]) composites[i].get(b);
        if (c != null && c.length > 0 && c[0] != null) {
            Object layer = c[0];
            Class cls = layer.getClass();
            Method m = outer[i];
            if (outerClass[i] != cls) {
                m = cls.getMethod("setOpacity", new Class[] {Float.TYPE});
                outer[i] = m;
                outerClass[i] = cls;
            }
            m.invoke(layer, new Object[] {new Float(o)});
        }
    }

    /** The small knobs draw their reflection again every time they are drawn; the name stands where it would be. */
    private void plain(int i, Object b) throws Exception {
        if (!rotary[i]) {
            return;
        }
        Object[] c = (Object[]) composites[i].get(b);
        if (c == null || c.length < 3 || c[2] == null) {
            return;
        }
        Drawable[] in = ((Composite) c[2]).getAllDrawables();
        for (int k = 0; in != null && k < in.length; k++) {
            if (in[k] != null) {
                ((Bitmap) in[k]).enableMirror(false);
            }
        }
    }

    private int width(Object text) throws Exception {
        if (text == null) {
            return 0;
        }
        Class c = text.getClass();
        if (c != widthClass) {
            widthClass = c;
            widthMethod = c.getMethod("getWidth", new Class[0]);
        }
        return ((Integer) widthMethod.invoke(text, new Object[0])).intValue();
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
            opacityWord(i, one, seen ? 1 : 0);
            opacityWord(i + n, two, seen ? 1 : 0);
            if (seen && one != null) {
                int a = width(one), b = width(two), gap = two == null ? 0 : 8;
                if (a + gap + b <= 700) {
                    moveWord(i, one, X - (a + gap + b) / 2, NAME);
                    moveWord(i + n, two, X - (a + gap + b) / 2 + a + gap, NAME);
                } else {
                    moveWord(i, one, X - a / 2, NAME - 12);
                    moveWord(i + n, two, X - b / 2, NAME + 18);
                }
            }
        }
    }

    private void opacityWord(int i, Object text, float o) throws Exception {
        if (text == null) {
            return;
        }
        Class cls = text.getClass();
        Method m = wordOpacity[i];
        if (wordOpacityClass[i] != cls) {
            m = cls.getMethod("setOpacity", new Class[] {Float.TYPE});
            wordOpacity[i] = m;
            wordOpacityClass[i] = cls;
        }
        m.invoke(text, new Object[] {new Float(o)});
    }

    private void moveWord(int i, Object text, int x, int y) throws Exception {
        if (text == null) {
            return;
        }
        Class cls = text.getClass();
        Method m = wordMove[i];
        if (wordMoveClass[i] != cls) {
            m = cls.getMethod("setPosition", new Class[] {Integer.TYPE, Integer.TYPE});
            wordMove[i] = m;
            wordMoveClass[i] = cls;
        }
        m.invoke(text, new Object[] {new Integer(x), new Integer(y)});
    }
}
