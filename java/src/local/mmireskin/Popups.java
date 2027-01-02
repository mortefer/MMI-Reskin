package local.mmireskin;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Properties;

/**
 * The sizes of the volume strip and the ventilation/climate pop-ins: Small, Normal and Large (60, 80 and 100 percent),
 * read at the start like their styles. The whole pop-up is drawn through one Composite, so scaling it keeps text, symbols
 * and dial together. The climate pop-ins get a centred, symmetric layout and their pairs sit symmetrically on the screen;
 * the volume strip stays bottom-centre. Only our own pop-ups are touched; all other pop-ups stay as Audi has them.
 */
final class Popups {
    static final String[] SIZES = {"small", "normal", "large"};
    private static final float[] SCALE = {.60f, .80f, 1.00f};
    static String volumeSize = "normal", ventSize = "normal";
    static float volumeScale = .80f, ventScale = .80f;
    private static boolean on, warned;

    private Popups() {
    }

    /** Which sizes were chosen at this start: a change in "My car" waits for the next one. */
    static void read() {
        Properties p = new Properties();
        InputStream f = null;
        try {
            f = new FileInputStream(Menu.DIR.concat(".conf"));
            p.load(f);
        } catch (IOException e) {
            // never chosen: as they come
        } finally {
            try {
                if (f != null) {
                    f.close();
                }
            } catch (IOException ignored) {
                // nothing to do
            }
        }
        int v = index(p.getProperty("MMIRESKIN_VOLUME_SIZE", "normal").trim());
        int a = index(p.getProperty("MMIRESKIN_VENT_SIZE", "normal").trim());
        volumeSize = SIZES[v];
        volumeScale = SCALE[v];
        ventSize = SIZES[a];
        ventScale = SCALE[a];
        on = true;
        Menu.log("inner screens: pop-up size ".concat(volumeSize).concat(" volume, ").concat(ventSize).concat(" ventilation"));
    }

    private static int index(String v) {
        for (int i = 0; i < SIZES.length; i++) {
            if (SIZES[i].equals(v)) {
                return i;
            }
        }
        return 1;                                       /* normal */
    }

    /** Scales one pop-up when it connects. Drawable.setScale scales about the Composite's top-left corner. */
    static void apply(Object w) {
        if (!on) {
            return;
        }
        try {
            String cls = w.getClass().getName();
            boolean volume = cls.endsWith(".PartialPopupWidgetDynamicWidth")
                    && "partialPopupVolume".equals(Menu.field(Skin.VIEW.concat("AbstractWidget"), "widgetName").get(w));
            boolean ventilation = cls.endsWith(".PartialPopupWidgetPopin");
            if (!volume && !ventilation) {
                return;
            }
            if (ventilation && Menu.field(Skin.VIEW.concat("PartialPopupWidgetPopin"), "popinType").getInt(w) == 4) {
                return;                                 /* start-up animation, not a climate pop-in */
            }
            Object[] composites = (Object[]) Menu.field(Skin.VIEW.concat("AbstractWidget"), "composites").get(w);
            if (composites == null || composites.length == 0 || composites[0] == null) {
                return;
            }
            int cw = Menu.field(Skin.VIEW.concat("AbstractWidget"), "width").getInt(w);
            int ch = Menu.field(Skin.VIEW.concat("AbstractWidget"), "height").getInt(w);
            float s = volume ? volumeScale : ventScale;
            if (volume) {
                int[] at = place(true, 0, s, cw, ch);
                Menu.field(Skin.VIEW.concat("AbstractWidget"), "x").setInt(w, at[0]);
                Menu.field(Skin.VIEW.concat("AbstractWidget"), "y").setInt(w, at[1]);
            } else {
                Menu.field(Skin.VIEW.concat("PartialPopupWidgetPopin"), "moveBackgroundImageY").setInt(w, 0);
                if (cw == 330 && ch == 298) {
                    centre(w, cw, ch);
                }
                int type = Menu.field(Skin.VIEW.concat("PartialPopupWidgetPopin"), "popinType").getInt(w);
                int[] at = place(false, type, s, cw, ch);
                Menu.field(Skin.VIEW.concat("PartialPopupWidgetPopin"), "animationPositionShow").setInt(w, at[0]);
                Menu.field(Skin.VIEW.concat("AbstractWidget"), "y").setInt(w, at[1]);
            }
            Object composite = composites[0];
            Method scale = composite.getClass().getMethod("setScale", new Class[] {Float.TYPE, Float.TYPE});
            scale.invoke(composite, new Object[] {new Float(s), new Float(s)});
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                Menu.log("pop-ups: could not set the size", t);
            }
        }
    }

    /** Top-left corner of the scaled pop-up: centred in the screen, the volume strip bottom-docked. */
    static int[] place(boolean volume, int type, float s, int cw, int ch) {
        if (volume) {
            return new int[] {Math.round(400f - cw * s / 2f), Math.round(478f - ch * s)};
        }
        boolean left = type == 0 || type == 2;
        int x = left ? Math.round(400f - 400f * s) : Math.round(400f + (400f - cw) * s);
        return new int[] {x, Math.round(240f - ch * s / 2f)};
    }

    /** Centres the contents of a climate pop-in in its card, with paired high/low labels at equal margins. */
    private static void centre(Object w, int cw, int ch) throws Exception {
        List in = (List) Menu.field(Skin.VIEW.concat("AbstractWidget"), "children").get(w);
        if (in == null) {
            return;
        }
        Field x = Menu.field(Skin.VIEW.concat("AbstractWidget"), "x");
        Field y = Menu.field(Skin.VIEW.concat("AbstractWidget"), "y");
        Field width = Menu.field(Skin.VIEW.concat("AbstractWidget"), "width");
        Field height = Menu.field(Skin.VIEW.concat("AbstractWidget"), "height");
        Field name = Menu.field(Skin.VIEW.concat("AbstractWidget"), "widgetName");
        for (int i = 0; i < in.size(); i++) {
            Object c = in.get(i);
            int w0 = width.getInt(c), h0 = height.getInt(c);
            if (w0 <= 0 || h0 <= 0) {
                continue;
            }
            String cls = c.getClass().getName();
            if (cls.endsWith("RotaryWidgetD4") || cls.endsWith("DecoratorWidget")) {
                x.setInt(c, (cw - w0) / 2);
                y.setInt(c, (ch - h0) / 2);
            } else if (cls.endsWith("LabelWidget")) {
                String n = (String) name.get(c);
                if (n == null) {
                    continue;
                }
                if (n.startsWith("tempText") || n.startsWith("tempHighLow")) {
                    x.setInt(c, (cw - w0) / 2);
                    y.setInt(c, (ch - h0) / 2);
                } else if (n.startsWith("textAuto")) {
                    x.setInt(c, (cw - w0) / 2);
                } else if (n.startsWith("textLow")) {
                    x.setInt(c, 27);
                } else if (n.startsWith("textHigh")) {
                    x.setInt(c, cw - 27 - w0);
                }
            }
        }
    }
}
