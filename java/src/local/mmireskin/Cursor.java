package local.mmireskin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Which row of one of Audi's menus is chosen. */
final class Cursor {
    private final Object menu;
    private final Field front, bar;
    private final Method item, line, seen;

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
        return Boolean.TRUE.equals(seen.invoke(bar.get(menu), new Object[0])) ? item.invoke(menu, new Object[] {front.get(menu)}) : null;
    }

    /** The chosen line of that item, for one with several. */
    int line() throws Exception {
        return ((Integer) line.invoke(menu, new Object[] {front.get(menu)})).intValue();
    }
}
