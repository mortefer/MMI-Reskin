package local.mmireskin;

import de.audi.atip.hmi.view.Screen;
import java.util.ArrayList;
import java.util.List;

/**
 * What plays (jukebox, card, stick, disc and the telephone's player), laid out as the radio's station: the cover on the
 * left, the title large, then the artist and the album, and the bar below. Audi's own parts all of them, only moved.
 */
final class Playing {
    private static final int TOP = 80, X = 254, WIDTH = 520, WHITE = 0xffffffff, ORANGE = 0xffff9632, GREY = 0xffb4bbc7;
    private static final int[] NONE = {8047, 8047, 8047, 8047};
    private final Screens on;

    Playing(Screens s) {
        on = s;
    }

    /** True if it is such a screen. */
    boolean put(Screen s) throws Exception {
        Object box = on.find(s, "infoboxD4"), in = box == null ? null : on.find(box, "container"), cover = on.find(s, "icon1"), frame = on.find(s, "frame");
        if (in == null || cover == null || frame == null || on.find(s, "titleNamei18n") == null || on.find(s, "playBar") == null || on.find(s, "wizard") != null
                || !on.at(box, 16, 86, 768, 256) || !on.at(in, 34, 106, 730, 271)) {
            return false;
        }
        boolean within = on.at(cover, 537, 3, 190, 190);
        if (!within && !on.at(cover, 571, 109, 190, 190)) {
            return false;
        }
        on.set(box, "colors", new int[][] {{0, 0, 0, 0}});
        on.set(box, "bitmapIndices", new int[] {8047, 8047});
        parts((List) on.get(in, "children"), cover, frame);
        on.place(in, 0, TOP, 796, 297);
        int y = within ? 92 - TOP : 92;
        on.place(cover, 40, y, 190, 190);
        on.place(frame, 38, y - 2, 194, 194);
        return true;
    }

    private void parts(List c, Object cover, Object frame) throws Exception {
        for (int i = 0; c != null && i < c.size(); i++) {
            Object w = c.get(i);
            int x = on.number(w, "x"), y = on.number(w, "y"), h = on.number(w, "height");
            if (w == cover || w == frame || w.getClass().getName().endsWith(".PartialPopupWidget")) {
                continue;
            }
            if (h == 35 && x < 10) {
                on.set(w, "bitmapIndices", NONE);
            } else if (h == 36 && x == 50) {
                on.place(w, X, y == 0 ? 104 - TOP : y == 50 ? 158 - TOP : 202 - TOP, WIDTH, y == 0 ? 46 : 38);
                on.font(w, y == 0, y == 0 ? 34 : y == 50 ? 27 : 24);
                int colour = y == 0 ? WHITE : y == 50 ? ORANGE : GREY;
                on.set(w, "colors", new int[][] {{0xff000000, colour, 0x4dffffff, colour}});
            } else {
                /* The bar, the times and what lights up: where they were. */
                on.place(w, x + 34, y + 106 - TOP, on.number(w, "width"), h);
                if (Screens.label(w) && on.get(w, "colors") == null) {
                    on.set(w, "colors", new int[][] {{0xff000000, GREY, 0x4dffffff, GREY}});
                }
                parts((List) on.get(w, "children"), cover, frame);
            }
        }
    }
}
