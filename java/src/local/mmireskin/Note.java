package local.mmireskin;

import de.audi.tghu.hmi.view.AbstractWidget;
import de.audi.tghu.hmi.view.HWGManager;
import fi.hybrid.hwg.Composite;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * A message above its answers: on a card, with a large icon beside it, its lines closer together.
 *
 * Text, answers and keys stay Audi's. The message keeps the rows it had in the menu, so the answers stay where they are; its
 * lines are smaller for the icon's place. A line too long for it gets a smaller font, and if that is not enough, or the
 * message has one line only, it is Audi's layout.
 */
final class Note extends Watch {
    static final int CARD = 10020, ICON = 10400, SMALL = 10450, KINDS = 8;
    static final int INFO = 0, HELP = 1, DELETE = 2, WARNING = 3, WAIT = 4, PHONE = 5, NO_PHONE = 6, LOAD = 7;
    private static final int GAP = 100, LINE = 36, ROW = 50;
    private static final int[] SIZES = {24, 22, 20};
    private final Screens on;
    private final Object menu, title;
    private final AbstractWidget text;
    private final int first;                            /* how many lines the first card is for */
    private final Field sheets, parts, id, many, off;
    private final Method again;
    private final Object stockFonts;
    private Field subtitle;
    private Object words;
    private Method wide, subSize;
    private Class subClass;
    private int size, rows, low;
    private boolean stock;
    private Composite card, icon;

    /** Changes nothing on the screen yet, but the parts it is given. title: the line above when it is the message's own. */
    Note(Screens on, Object menu, AbstractWidget text, Object title, int kind, int colour) throws Exception {
        this.on = on;
        this.menu = menu;
        this.text = text;
        this.title = title;
        first = title == null ? 2 : 1;
        String t = text.getClass().getName();
        sheets = Menu.field(Menu.WIDGET, "composites");
        parts = Menu.field(t, "multiLineParts");
        many = Menu.field(t, "numberOfRows");
        off = Menu.field(t, "lineOffset");
        id = Menu.field(menu.getClass().getName(), "menuID");
        again = Menu.method(text, "updateText", new Class[0]);
        stockFonts = on.get(text, "fonts");
        int cards = title == null ? 4 : 5;
        int[] b = new int[2 + cards];
        b[0] = ICON + 5 * kind + colour - 1;
        b[1] = SMALL + 5 * kind + colour - 1;
        for (int i = 0; i < cards; i++) {
            b[2 + i] = CARD + (title == null ? 5 : 0) + i;
        }
        setBitmaps(b);
        on.change(text, Menu.field(t, "borderGap"), new int[] {GAP, 0});
        on.font(text, false, SIZES[0]);
        if (title != null) {
            on.set(title, "bitmapIndices", new int[] {8117, 8047});
        }
    }

    /** The first and the last line that says something; null: none does. */
    private static int[] said(String[] p) {
        int a = 0, b = p == null ? -1 : p.length - 1;
        while (a <= b && blank(p[a])) {
            a++;
        }
        while (b >= a && blank(p[b])) {
            b--;
        }
        return b < a ? null : new int[] {a, b};
    }

    private static boolean blank(String s) {
        return s == null || s.trim().length() == 0;
    }

    /** Audi breaks some texts by hand: such a line has to fit beside the icon. */
    private boolean fits(String[] p) throws Exception {
        Object[] f = (Object[]) on.get(text, "fonts");
        if (words == null) {
            words = terminal.getClass().getMethod("getStringUtility", new Class[0]).invoke(terminal, new Object[0]);
            wide = words.getClass().getMethod("getStringWidth", new Class[] {"".getClass(), f[0].getClass()});
        }
        for (int i = 0; i < p.length; i++) {
            if (!blank(p[i]) && ((Integer) wide.invoke(words, new Object[] {p[i], f[0]})).intValue() > text.getWidth() - GAP) {
                return false;
            }
        }
        return true;
    }

    void look() throws Exception {
        if (stock) {
            return;
        }
        String[] p = (String[]) parts.get(text);
        int[] line = said(p);
        int now = many.getInt(text);
        HWGManager g = terminal.getHWGManager();
        int m = id.getInt(menu);
        Composite all = g.getMenuScrollComposite(m);
        Composite[] c = (Composite[]) sheets.get(text);
        if (line == null || all == null || c == null || c.length == 0 || c[0] == null || !text.isVisible() || !text.isOnScreen()) {
            gone();
            return;
        }
        if (now < first || now > 5 || !fits(p)) {
            if (now >= first && ++size < SIZES.length) {
                on.font(text, false, SIZES[size]);
            } else {
                stock = true;
                on.set(text, "fonts", stockFonts);
                Menu.field(text.getClass().getName(), "borderGap").set(text, new int[] {0, 0});
                if (title != null) {
                    on.set(title, "bitmapIndices", new int[] {8117, 8118});
                }
                gone();
            }
            again.invoke(text, new Object[0]);
            text.setCompositesDirty(true);
            text.triggerRepaint();
            return;
        }
        int y = text.getY() - g.getMenuClippingY(m);            /* 0, or lower when there is nothing but the message */
        if (now != rows || y != low || card == null) {
            gone();
            rows = now;
            low = y;
            int top = (title == null ? 112 : 68) + (title == null ? y : 0), high = (title == null ? 7 : 48) + ROW * rows, z = high < 145 ? 92 : 132;
            card = put(g, 2 + rows - first, 720, high, 60, top, 480);
            icon = put(g, z == 132 ? 0 : 1, z, z, 150 - z / 2, top + (high - z) / 2, 470);
        }
        int n = line[1] - line[0] + 1, skip = off.getInt(text);
        int at = (title == null ? y : 0) - skip * ROW + (rows * ROW - n * LINE - (ROW - LINE)) / 2 - (title == null ? 0 : 4) - line[0] * LINE;
        for (int i = 0; i < c.length; i++) {
            if (c[i] != null) {
                c[i].setPosition(c[i].getPosX(), at + (i + skip) * LINE);
            }
        }
        float seen = Math.max(0f, 1 - Math.abs(all.getPosY() - skip * ROW) / 100f);       /* it leaves with the text when that is turned away */
        card.setOpacity(seen);
        icon.setOpacity(seen);
        Composite[] h = title == null ? null : (Composite[]) sheets.get(title);
        if (h != null && h.length > 1 && h[1] != null) {
            if (subtitle == null) {
                subtitle = Menu.field(title.getClass().getName(), "subtitleContainer");
            }
            Object in = subtitle.get(title);
            Class cls = in.getClass();
            if (cls != subClass) {
                subClass = cls;
                subSize = cls.getMethod("getSize", new Class[0]);
            }
            int length = ((Integer) subSize.invoke(in, new Object[0])).intValue();
            h[1].setPosition(on.number(title, "x") + 236 - (on.number(title, "width") / 2 - length / 2), on.number(title, "y") + 16);
        }
    }

    private Composite put(HWGManager g, int picture, int w, int h, int x, int y, int depth) {
        Composite c = g.getComposite(w, h);
        c.addDrawable(getBitmap(picture), 1);
        c.setPosition(x, y);
        g.addDrawable(c, depth, getParentCompositeID());
        return c;
    }

    private void gone() {
        HWGManager g = terminal.getHWGManager();
        Composite[] c = {card, icon};
        for (int i = 0; i < 2; i++) {
            if (c[i] != null) {
                c[i].clearDrawables();
                g.releaseDrawable(c[i], getParentCompositeID());
                g.destroyDrawable(c[i]);
            }
        }
        card = null;
        icon = null;
    }

    public void disconnecting() {
        gone();
        super.disconnecting();
    }
}
