package local.mmireskin;

import de.audi.tghu.hmi.view.AbstractWidget;
import de.audi.tghu.hmi.view.HWGManager;
import fi.hybrid.hwg.Composite;
import java.lang.reflect.Field;

/**
 * An icon before each row of a menu, in the free place where Audi shows numbers while one speaks to the car.
 *
 * The icons are on the same sheet as the rows, so they move with them. The chosen row's is lit in the area's colour. While
 * the numbers are shown there are none.
 */
final class Marks extends Watch {
    static final int DISC = 10030, GLYPH = 10100;
    private static final int LEFT = 3, SIZE = 36, FRONT = 59;
    private final Object menu;
    private final AbstractWidget[] row;
    private final Composite[] mark;
    private final int[] said;                           /* how each is drawn now: 0 not, 1 plain, 2 chosen */
    private final int[] putY;
    private final float[] putOpacity;
    private final Composite[] sheet;                    /* the menu's own sheet each one is on */
    private final Field sheets, id, numbers;
    private final Cursor cursor;

    /** icon: one for each row, -1 for none; colour: 1 orange, 2 red, 3 blue, 4 green, 5 the settings' pale blue. */
    Marks(Object menu, AbstractWidget[] row, int[] icon, int colour) throws Exception {
        this.menu = menu;
        this.row = row;
        mark = new Composite[row.length];
        sheet = new Composite[row.length];
        said = new int[row.length];
        putY = new int[row.length];
        putOpacity = new float[row.length];
        for (int i = 0; i < row.length; i++) {
            putY[i] = Integer.MIN_VALUE;
            putOpacity[i] = -1;
        }
        int[] b = new int[2 + 2 * row.length];
        b[0] = DISC;
        b[1] = DISC + colour;
        for (int i = 0; i < row.length; i++) {
            b[2 + 2 * i] = GLYPH + 2 * icon[i];
            b[3 + 2 * i] = GLYPH + 2 * icon[i] + 1;
        }
        setBitmaps(b);
        String m = menu.getClass().getName();
        sheets = Menu.field(Menu.WIDGET, "composites");
        id = Menu.field(m, "menuID");
        Field f = null;
        try {
            f = Menu.field(m, "showSDSSymbol");
        } catch (NoSuchFieldException e) {
            // a menu without numbers
        }
        numbers = f;
        cursor = new Cursor(menu);
    }

    void look() throws Exception {
        HWGManager g = terminal.getHWGManager();
        Composite all = g.getMenuScrollComposite(id.getInt(menu));
        boolean none = all == null || !isLtr() || numbers != null && numbers.getBoolean(menu);
        Object chosen = none ? null : cursor.item();
        for (int i = 0; i < row.length; i++) {
            Composite[] c = (Composite[]) sheets.get(row[i]);
            if (none || c == null || c.length == 0 || c[0] == null || !row[i].isVisible() || !row[i].isOnScreen()) {
                gone(g, i);
                continue;
            }
            if (mark[i] == null || sheet[i] != all) {
                gone(g, i);
                mark[i] = g.getComposite(SIZE, SIZE);
                sheet[i] = all;
                all.addDrawable(mark[i], FRONT);
            }
            int now = row[i] == chosen ? 2 : 1;
            if (said[i] != now) {
                said[i] = now;
                mark[i].clearDrawables();
                mark[i].addDrawable(getBitmap(now - 1), 2);
                mark[i].addDrawable(getBitmap(1 + 2 * i + now), 1);
            }
            int y = c[0].getPosY() + 5;
            if (putY[i] != y) {
                putY[i] = y;
                mark[i].setPosition(LEFT, y);
            }
            float o = row[i].isEnabled() ? 1f : .35f;
            if (putOpacity[i] != o) {
                putOpacity[i] = o;
                mark[i].setOpacity(o);
            }
        }
    }

    private void gone(HWGManager g, int i) {
        if (mark[i] != null) {
            sheet[i].removeDrawable(mark[i]);
            mark[i].clearDrawables();
            g.destroyDrawable(mark[i]);
            mark[i] = null;
            sheet[i] = null;
            said[i] = 0;
            putY[i] = Integer.MIN_VALUE;
            putOpacity[i] = -1;
        }
    }

    /** The menu has thrown its sheet away by now; ours go as well. */
    public void disconnecting() {
        for (int i = 0; i < mark.length; i++) {
            if (mark[i] != null) {
                mark[i].clearDrawables();
                terminal.getHWGManager().destroyDrawable(mark[i]);
                mark[i] = null;
                sheet[i] = null;
                said[i] = 0;
                putY[i] = Integer.MIN_VALUE;
                putOpacity[i] = -1;
            }
        }
        super.disconnecting();
    }
}
