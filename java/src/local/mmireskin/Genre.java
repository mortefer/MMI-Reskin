package local.mmireskin;

import fi.hybrid.hwg.TextElement;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** The kind of music in the FM list: grey and at the right edge, white in the chosen row. */
final class Genre extends Watch {
    static final int GREY = 0xff8a919e, PLACE = 620;
    private static final int KIND = 2;                  /* Audi's number for a cell with one of several texts */
    private final Object list;
    private final Field table, line, lines, kinds, words, first;
    private final Method state;
    private final Cursor cursor;
    private static final Object[] NO_ARGS = new Object[0];

    Genre(Object list) throws Exception {
        this.list = list;
        String c = list.getClass().getName();
        table = Menu.field(c, "cellWidgetTable");
        line = Menu.field(c, "lineDescriptionIndex");
        lines = Menu.field(c, "lineDescriptions");
        kinds = Menu.field(Skin.VIEW.concat("ListLineDescription"), "cellTypes");
        words = Menu.field(Skin.VIEW.concat("LabelCellWidget"), "textElement");
        first = Menu.field(c, "lineOffset");
        cursor = new Cursor(Menu.field(Menu.WIDGET, "parent").get(list));
        state = Class.forName(Menu.WIDGET).getDeclaredMethod("getCurrentVisState", new Class[0]);
        state.setAccessible(true);
    }

    void look() throws Exception {
        Object rows = table.get(list), kind = lines.get(list);
        int[] which = (int[]) line.get(list);
        if (rows == null || kind == null || which == null || !isLtr()) {
            return;
        }
        int chosen = cursor.item() == list ? cursor.line() - first.getInt(list) : -1;
        for (int i = 0; i < Array.getLength(rows) && i < which.length; i++) {
            if (which[i] < 0 || which[i] >= Array.getLength(kind)) {
                continue;
            }
            int[] k = (int[]) kinds.get(Array.get(kind, which[i]));
            Object row = Array.get(rows, i);
            for (int j = 0; j < k.length && j < Array.getLength(row); j++) {
                Object cell = Array.get(row, j);
                TextElement t = k[j] != KIND || cell == null ? null : (TextElement) words.get(cell);
                if (t == null) {
                    continue;
                }
                if (((Integer) state.invoke(cell, NO_ARGS)).intValue() != 2) {        /* 2: a row that cannot be chosen */
                    t.setColor(i == chosen ? 0xffffffff : GREY);
                }
                t.setPosition(PLACE - t.getWidth(), t.getPosY());
            }
        }
    }
}
