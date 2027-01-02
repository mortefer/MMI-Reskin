package local.mmireskin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Which row of one of Audi's menus is chosen. */
final class Cursor {
    private final Object menu;
    private final Field front, bar;
    private final Method item, line, seen;
    private final Object[] no = new Object[0], one = new Object[1];

    Cursor(Object menu) throws Exception {
        this.menu = menu;
        String m = menu.getClass().getName();
        front = Menu.field(m, "focusedDisplayLine");
        bar = Menu.field(m, "cursorBar");
        item = Menu.method(menu, "getMenuItem", new Class[] {Integer.TYPE});
        line = Menu.method(menu, "getMenuItemLine", new Class[] {Integer.TYPE});
        seen = Menu.method(bar.get(menu), "isCursorVisible", new Class[0]);
    }

    /** null: none is. */
    Object item() throws Exception {
        if (!Boolean.TRUE.equals(seen.invoke(bar.get(menu), no))) {
            return null;
        }
        one[0] = new Integer(front.getInt(menu));
        return item.invoke(menu, one);
    }

    /** The chosen line of that item, for one with several. */
    int line() throws Exception {
        one[0] = new Integer(front.getInt(menu));
        return ((Integer) line.invoke(menu, one)).intValue();
    }
}
