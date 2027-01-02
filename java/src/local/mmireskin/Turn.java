package local.mmireskin;

import de.audi.atip.hmi.event.*;
import de.audi.tghu.hmi.view.*;
import java.io.RandomAccessFile;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * The touch pad turns the car (the user, 2027-01-02): at Car in the main menu, on our page, in drive select.
 *
 * A part without a picture in both of those screens. Audi's pad offers the radio presets on any screen that does not ask
 * for something else; while the car can be turned the screen asks for what Audi's map asks for, movement. It is given
 * back as soon as that is over, so the presets are where they always were everywhere else.
 *
 * mmi3d reads it from a small file, one line: TR1 number x y down END number. x and y: the way the finger has gone in all,
 * to the right and down; the pad is some 255 wide. down: it is on the pad.
 */
final class Turn extends AbstractWidget {
    private static final int MOVEMENT = 6, AVAILABLE = 281, SIZE = 64;
    private static final int SURE = 2, LATER = 33;      /* looks of Menu.watch, 150 ms each */
    private static final String SCREEN = "de.audi.tghu.hmi.view.ScreenWidget";
    private static final Class[] NO = new Class[0], ONE = {Integer.TYPE};
    private static volatile Turn on;                    /* the one whose screen has the pad for us; null: it is Audi's */
    private static boolean off, said;
    private static int looks, pause;                    /* Menu's own thread */
    private static volatile boolean none;               /* no pad there, as far as the unit knows by now */

    /* all on the menu's thread */
    private static RandomAccessFile out;
    private static int number, x, y, down;
    private final Object screen;
    private int mode;                                   /* what the screen asked for before */
    private Object settings;

    private Turn(Object screen) {
        this.screen = screen;
    }

    /** Puts this part into a screen, behind our page if that is there. */
    static void put(Object screen) throws Exception {
        List in = (List) Menu.field(Menu.WIDGET, "children").get(screen);
        if (of(in) == null) {
            in.add(in.size() > 0 && in.get(0) instanceof Page ? 1 : 0, new Turn(screen));
        }
    }

    private static Turn of(List in) {
        for (int i = 0; i < 2 && i < in.size(); i++) {
            if (in.get(i) instanceof Turn) {
                return (Turn) in.get(i);
            }
        }
        return null;
    }

    /** Again and again from our own thread. Not for an entry that is only passed. */
    static void look() throws Exception {
        boolean want = Menu.turns();
        if (off || want == (on != null)) {
            looks = 0;
            return;
        }
        if (none) {
            none = false;
            pause = LATER;
        }
        if (want && (pause > 0 && pause-- > 0 || ++looks < SURE)) {
            return;
        }
        looks = 0;
        Menu.onHmi(new Menu(8));
    }

    /** On the menu's thread. */
    static void settle() {
        Turn t = on;
        try {
            if (!Menu.turns()) {
                if (t != null) {
                    t.give(true);
                }
                return;
            }
            Object s = Menu.screen();
            Turn n = of((List) Menu.field(Menu.WIDGET, "children").get(s));
            if (n != null && n != t) {
                if (t != null) {
                    t.give(false);
                }
                n.take();
            }
        } catch (Throwable e) {
            broken(e);
        }
    }

    private void take() throws Exception {
        Object hmi = Menu.field(Menu.WIDGET, "hmiService").get(null);
        Object m = Menu.method(hmi, "getModel", ONE).invoke(hmi, new Object[] {new Integer(AVAILABLE)});
        if (m == null || ((Integer) Menu.method(m, "getValue", NO).invoke(m, new Object[0])).intValue() != 1) {
            none = true;
            return;
        }
        String w = SCREEN;
        mode = Menu.field(w, "desiredRecognizerMode").getInt(screen);
        settings = Menu.field(w, "genericSettings").get(screen);
        on = this;
        down = 0;
        write();
        ask(MOVEMENT, null, true);
        if (!said) {
            said = true;
            Menu.log("the touch pad turns the car");
        }
    }

    /** now: this screen stays. Else the next one asks for its own, and only what this one asks for next time is put right. */
    private void give(boolean now) throws Exception {
        on = null;
        ask(mode, settings, now && Menu.screen() == screen);
        down = 0;
        write();
    }

    private void ask(int what, Object how, boolean now) throws Exception {
        Method[] all = screen.getClass().getMethods();
        for (int i = 0; i < all.length; i++) {
            if (all[i].getName().equals("setDesiredRecognizerMode") && all[i].getParameterTypes().length == 2) {
                all[i].invoke(screen, new Object[] {new Integer(what), how});
                if (now) {
                    Menu.method(screen, "updateRecognizerMode", NO).invoke(screen, new Object[0]);
                }
                return;
            }
        }
        throw new NoSuchMethodException("setDesiredRecognizerMode");
    }

    private static void broken(Throwable e) {
        Turn t = on;
        off = true;
        Menu.log("the touch pad does not turn the car", e instanceof InvocationTargetException ? ((InvocationTargetException) e).getTargetException() : e);
        try {
            if (t != null) {
                t.give(true);
            }
        } catch (Throwable ignored) {
            on = null;
        }
    }

    public void disconnecting() {
        if (on == this) {
            try {
                give(false);
            } catch (Throwable e) {
                broken(e);
            }
        }
        super.disconnecting();
    }

    public void render(RedrawContext c) {
        // nothing to be seen
    }

    /* ---------- the pad ---------- */

    public void touchPadPressed(TouchEvent e) {
        touched(e, 1, false);
    }

    public void touchPadReleased(TouchEvent e) {
        touched(e, 0, false);
    }

    public void touchPadPalmRecognized(TouchEvent e) {
        touched(e, 0, false);
    }

    public void touchPadPositionMoved(TouchEvent e) {
        touched(e, 1, true);
    }

    public void touchPadCharactersRecognized(TouchEvent e) {
        if (!e.isConsumed() && (on == this || Page.isOpen())) {
            e.consume(false);
        }
    }

    private void touched(TouchEvent e, int finger, boolean moved) {
        if (e.isConsumed() || on != this && !Page.isOpen()) {
            return;
        }
        e.consume(false);
        if (on != this) {
            return;
        }
        if (moved) {
            x += way(e.getX());
            y += way(e.getY());
        }
        down = finger;
        write();
    }

    /** A step, as Audi's map reads it: a byte with its sign. */
    private static int way(int n) {
        return n > 127 ? n - 256 : n;
    }

    private static void write() {
        try {
            if (out == null) {
                out = new RandomAccessFile(Menu.TMP.concat(".turn"), "rw");
            }
            String n = String.valueOf(++number);
            byte[] text = "TR1 ".concat(n).concat(" ").concat(String.valueOf(x)).concat(" ").concat(String.valueOf(y)).concat(" ").concat(String.valueOf(down))
                    .concat(" END ").concat(n).concat("\n").getBytes("ISO-8859-1");
            byte[] all = new byte[SIZE];                /* in one go and always as long, so nothing old is left behind it */
            System.arraycopy(text, 0, all, 0, text.length);
            out.seek(0L);
            out.write(all);
        } catch (Throwable t) {
            if (!off) {
                broken(t);
            }
        }
    }
}
