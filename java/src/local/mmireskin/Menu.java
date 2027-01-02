package local.mmireskin;

import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.IEngine3D;
import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.IEngine3DWizard;
import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.IEngine3DWizardListener;
import java.io.File;
import java.io.FileInputStream;
import java.io.RandomAccessFile;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * MMI-Reskin: tells our program (mmi3d) what the stock main menu shows, and
 * has the menu put our picture behind it.
 *
 * The stock menu stays in charge of everything: knob, choice, what an entry
 * opens, pop-ups. We stand between it and its 3D engine (Wizard, Engine: they
 * hand every call on unchanged) and note the entries, their names and the one
 * in front in a small file that mmi3d reads.
 *
 * While mmi3d is alive, and only for the main menu, the menu's screen setup is
 * ours (CONTEXT: the menu's own window, below it mmi3d's, below that the stock
 * 3D) and its labels are off, as mmi3d writes them. When mmi3d stops, both are
 * as stock again within about a second.
 *
 * After the unit's start the menu may be open before we or mmi3d are ready: we
 * read its entries from the menu itself then. Until mmi3d is there the menu has
 * nothing behind it (DARK) instead of the stock 3D, for about WAIT ms at the most and
 * only while menu.sh runs. After that it is the stock menu.
 *
 * Audi drive select is the same kind of screen and gets the same, but never the dark: without mmi3d and its car it is
 * Audi's own. There mmi3d is also told which mode is set, and how high the car stands.
 *
 * The menu's lower right key opens our own settings page (Page.java): mmi3d draws it in the menu's place.
 *
 * Off: no file ON, or a card in with a file MmiReskin/OFF.
 */
public final class Menu implements Runnable {
    static final int MAIN_MENU = 1, MODES = 60138;      /* the screens we stand in for; MODES: Audi drive select */
    static final int CAR = 1003;                        /* its entry in the main menu */
    static final int STOCK_CONTEXT = 24, CONTEXT = 99, DARK = 0, LABELS_OFF = 3;
    static final int NOT_YET = 0, NO_MODE = -1;
    static final int VISIBLE = 1, ENABLED = 4, SIZE = 2048, MOST = 16;
    static final String TMP = System.getProperty("mmireskin.tmp", "/tmp/mmi-reskin");
    static final String DIR = System.getProperty("mmireskin.dir", "/mnt/app/mmi-reskin");
    static final String WIDGET = "de.audi.tghu.hmi.view.AbstractWidget";
    static final String VIEW3D = "de.audi.tghu.hmi.view.mibhigh.integration3d.";
    private static boolean started;
    private static int lines;
    private static final long born = System.currentTimeMillis();
    private static final Object LOCK = new Object();

    /* what the menu shows; guarded by LOCK */
    private static int seq, front = -1, shown, pressed, night, active = -1, arrows, level;
    private static int[] ids = new int[0], states = new int[0];
    private static String[] labels = new String[0];
    private static RandomAccessFile out;
    private static boolean key;                         /* the lower right key opens our page */
    private static boolean hint;                        /* and the menu says that a colour can be chosen there */
    private static int[] pageIds;                       /* our page is on instead of the menu; null: it is not */
    private static String[] pageLabels;
    private static int pageFront, pageActive;
    private static int mode = NOT_YET;                  /* the drive mode that is set, for the main menu: its number in drive select */
    private static boolean dark;                        /* the display is off: nobody sees what we draw */

    static int type, line;                              /* the car; 0: not known */
    private static volatile boolean alive;
    private static volatile boolean car;               /* and it has the car: a station may show it */
    private static volatile boolean coming;            /* mmi3d is on its way */
    private static final long WAIT = Long.getLong("mmireskin.dark", 40000L).longValue();
    private static volatile int opened;                 /* looks until the second try */
    private static final int GONE = 7;                  /* looks, 150 ms apart */
    private static int view = -1;                       /* the screen the 3D engine is on; HMI thread */
    private static Object ourController, ourWizard;     /* what we changed, to change it back; HMI thread */
    private static int stockLabels;
    private final int job;

    Menu(int job) {
        this.job = job;
    }

    /** Called with every line the stock class writes: only the first call counts. */
    public static void start() {
        synchronized (LOCK) {
            if (started) {
                return;
            }
            started = true;
        }
        if (!new File(DIR.concat("/ON")).exists()) {
            return;
        }
        if (!cardSaysOff()) {
            try {
                coded();
            } catch (Throwable e) {
                log("the unit does not say which car it is in", e);
            }
            try {
                Skin.put();                             /* here and now: before the first screen, on the graphics' thread */
            } catch (Throwable e) {
                log("inner screens: Audi's look", e);
            }
        }
        Thread t = new Thread(new Menu(0), "MmiReskin");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY);            /* less once the program is there */
        t.start();
    }

    /** Which car, as the unit is coded; Audi's 3D engine is told the same two numbers right after this. */
    private static void coded() throws Exception {
        Object f = field(WIDGET, "framework").get(null), a = method(f, "getSysApp", new Class[0]).invoke(f, new Object[0]);
        Object c = method(a, "getDiagnosisCOD", new Class[0]).invoke(a, new Object[0]);
        int t = coded(c, "getCarClass") * 100 + coded(c, "getCarGeneration") * 10 + coded(c, "getCarDerivate");
        line = coded(c, "getCarDerivateSupplement");
        type = t;
        log("the car: ".concat(String.valueOf(type)).concat(" ").concat(String.valueOf(line)));
    }

    private static int coded(Object c, String name) throws Exception {
        return ((Number) method(c, name, new Class[0]).invoke(c, new Object[0])).intValue();
    }

    public void run() {
        try {
            if (this.job == 0) {
                watch();
            } else if (this.job == 1) {
                stock();
                repaint();
            } else if (this.job == 6) {
                Screens.live(car);
            } else if (this.job == 8) {
                Turn.settle();
            } else if (this.job == 7) {
                Screens.way(ourLift == null ? 0 : arrows);
            } else if (this.job >= 4) {
                takeOver(this.job == 4);                /* 5: the menu is about to be drawn anyway */
            } else if (wanted(view)) {
                ours();
                if (this.job == 3) {
                    repaint();                          /* switches only if it is not on the screen already */
                    said();
                }
            }
        } catch (Throwable t) {
            log("stopped", t);
            if (this.job > 1 && this.job < 6) {
                stock();                                /* not half of it */
            }
        }
    }

    /* The unit's Java is an old one: no StringBuilder, so no "a" + b in here. */
    static synchronized void log(String s) {
        System.out.println("MmiReskin: ".concat(s));
        if (lines++ >= 170) {                           /* 40 of them are for Pulse, 30 for Real */
            return;
        }
        RandomAccessFile f = null;
        try {                                           /* to be read in the car */
            f = new RandomAccessFile(TMP.concat(".java.log"), "rw");
            f.seek(lines == 1 ? 0 : f.length());
            if (lines == 1) {
                f.setLength(0L);
            }
            f.write(String.valueOf(System.currentTimeMillis() - born).concat(" ").concat(s).concat("\n").getBytes("UTF-8"));
        } catch (java.io.IOException ignored) {
            // no log then
        } finally {
            try {
                if (f != null) {
                    f.close();
                }
            } catch (java.io.IOException ignored) {
                // nothing to do
            }
        }
    }

    static void log(String s, Throwable t) {
        log(s.concat(": ").concat(String.valueOf(t)));
    }

    private static int[] copy(int[] a) {
        int[] b = new int[a.length];
        System.arraycopy(a, 0, b, 0, a.length);
        return b;
    }

    /* ---------- our own thread ---------- */

    private static void watch() throws Exception {
        if (cardSaysOff()) {
            log("off, the card says so");
            return;
        }
        out = new RandomAccessFile(TMP.concat(".menu"), "rw");
        write();
        Process script = null;
        Field wizard = field(VIEW3D.concat("HMITerminalImplMIBHigh3D"), "wizard3d");
        Field first = field(VIEW3D.concat("HMITerminalImplMIBHigh3D"), "engine3d");
        Field engine = field(VIEW3D.concat("ScreenWidget3D"), "engine3D");
        coming = new File(DIR.concat("/menu.sh")).exists();
        /* The interface makes its 3D engine as it starts, long before its first screen. In our place by then, the
         * stock menu is not even drawn once. */
        if (engine.get(null) == null && first.get(null) != null) {
            engine.set(null, new Engine((IEngine3D) first.get(null)));
            log("in place before the first screen");
        }
        if (new File(DIR.concat("/menu.sh")).exists()) {
            script = Runtime.getRuntime().exec(type == 0 ? new String[] {"/bin/sh", DIR.concat("/menu.sh")}
                    : new String[] {"/bin/sh", DIR.concat("/menu.sh"), String.valueOf(type), String.valueOf(line)});
        }
        long looks = WAIT / 150L;                       /* not by the clock: the unit sets it while it starts */
        boolean hooked = false;
        String last = "";
        int same = 0;
        for (;;) {
            /* The menu makes both when it first needs them, and may make them anew. */
            Object w = wizard.get(null), e = engine.get(null);
            if (w != null && !(w instanceof Wizard)) {
                /* Only once the menu's own listener is there: it must never be lost. */
                IEngine3DWizardListener l = (IEngine3DWizardListener) field(w.getClass().getName(), "wizardListener").get(w);
                if (l != null) {
                    Wizard mine = new Wizard((IEngine3DWizard) w);
                    mine.registerWizardListener(l);
                    wizard.set(null, mine);
                    log("listening to the menu");
                }
            }
            if (e != null && !(e instanceof Engine)) {
                engine.set(null, new Engine((IEngine3D) e));
            }
            String now = read(TMP.concat(".alive"));
            /* The file goes when the program ends. One that only stopped counting gets a second: the unit may be busy. */
            if (now.length() == 0 && alive && new File(TMP.concat(".alive")).exists()) {
                now = last;                             /* read in the middle of a write */
            }
            same = now.length() == 0 || last.length() == 0 ? GONE : now.equals(last) ? same + 1 : 0;
            last = now;
            boolean ok = same < GONE && !cardSaysOff(), news = ok && !alive;
            boolean there = ok && now.indexOf('c') > 0;
            if (there != car) {
                car = there;
                onHmi(new Menu(6));
                if (view == MODES) {
                    onHmi(new Menu(there ? 4 : 1));
                }
            }
            if (view == MODES) {
                try {
                    modes();
                } catch (Throwable t) {
                    log("drive select", t);
                }
            }
            state();
            if (ok != alive) {
                alive = ok;
                log(ok ? "the program is there" : "the program is gone");
                if (!ok && runs(script)) {              /* menu.sh starts it again */
                    coming = true;
                    looks = WAIT / 150L;
                    onHmi(new Menu(4));
                }
                if (ok) {
                    Thread.currentThread().setPriority(Thread.MIN_PRIORITY + 1);
                }
            }
            boolean waiting = coming && !ok && runs(script) && looks-- > 0 && !cardSaysOff();
            if (coming && !waiting) {
                coming = false;
                if (!ok) {
                    log("the program did not come in time, stock menu until it does");
                }
            }
            if (!ok && !coming && ourController != null) {
                onHmi(new Menu(1));
            }
            boolean both = wizard.get(null) instanceof Wizard && engine.get(null) instanceof Engine;
            if (both && (!hooked || news)) {
                onHmi(new Menu(4));                     /* a menu that is open already */
            }
            hooked = both;
            if (opened > 0 && --opened == 0 && ok) {
                onHmi(new Menu(3));
            }
            Pulse.look(ok);
            Real.look(ok && car);
            Page.seen();
            Turn.look();
            Thread.sleep(150L);
        }
    }

    private static boolean runs(Process p) {
        if (p == null) {
            return false;
        }
        try {
            p.exitValue();
            return false;
        } catch (IllegalThreadStateException e) {
            return true;
        }
    }

    private static boolean cardSaysOff() {
        return new File("/fs/sda0/MmiReskin/OFF").exists() || new File("/fs/sdb0/MmiReskin/OFF").exists();
    }

    private static String read(String name) {
        FileInputStream f = null;
        try {
            f = new FileInputStream(name);
            byte[] b = new byte[32];
            int n = f.read(b);
            return n > 0 ? new String(b, 0, n, "ISO-8859-1") : "";
        } catch (java.io.IOException e) {
            return "";
        } finally {
            try {
                if (f != null) {
                    f.close();
                }
            } catch (java.io.IOException ignored) {
                // nothing to do
            }
        }
    }

    static Field field(String cls, String name) throws Exception {
        for (Class c = Class.forName(cls); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                // the class above it may have it
            }
        }
        throw new NoSuchFieldException(name);
    }

    /* ---------- called by Engine and Wizard, on the menu's thread ---------- */

    /** Is the picture on this screen to be ours? */
    private static boolean wanted(int id) {
        return id == MAIN_MENU ? alive || coming : id == MODES && alive && car && Skin.on;
    }

    static void enter(int id) {
        Page.shut();
        view = id;
        if (id != MAIN_MENU && id != MODES) {
            return;
        }
        synchronized (LOCK) {
            pressed = 0;
            active = -1;
            arrows = 0;
            level = 0;
        }
        if (wanted(id)) {
            /* The ring may still talk past us, the first time: read it as soon as the menu is there, before it is drawn. */
            try {
                onHmi(new Menu(5));
            } catch (Throwable t) {
                log("could not look at the menu", t);
            }
        }
    }

    /** Whichever menu was on is not any more. */
    static void left() {
        try {
            exit(view);
        } catch (Throwable ignored) {
            // the menu comes first
        }
    }

    static void exit(int id) {
        if (id != MAIN_MENU && id != MODES) {
            return;
        }
        Page.shut();
        view = -1;
        synchronized (LOCK) {
            if (shown == 1) {
                shown = 0;
                write();
            }
        }
    }

    /** The menu is being set up: its picture has not changed yet. */
    static void entries(int[] id, int[] state, String[] label, int focused) {
        if (view != MAIN_MENU && view != MODES) {
            return;
        }
        synchronized (LOCK) {
            ids = copy(id);
            states = copy(state);
            labels = new String[label.length];
            System.arraycopy(label, 0, labels, 0, label.length);
            front = focused;
            shown = 1;
            write();
        }
        try {
            if (wanted(view)) {
                /* The interface makes the menu its current screen only after this call, and draws it after that:
                 * our turn is in between. watch() looks once more, should it have drawn first. */
                onHmi(new Menu(2));
                opened = 2;
            } else {
                stock();
            }
        } catch (Throwable t) {
            log("could not change the screen", t);
            stock();
        }
    }

    /** What of ours is on, for the log. */
    static String on() {
        synchronized (LOCK) {
            return dark ? "display off" : shown == 2 ? "a list, ".concat(String.valueOf(front)) : shown == 0 ? "nothing of ours" : pageIds != null ? "our page" : "the menu";
        }
    }

    static boolean hasCar() {
        return car;
    }

    /** One of the unit's own screens is on, with the scene of this number behind it (Rings, Screens); 0: none. */
    static void behind(int number) {
        synchronized (LOCK) {
            if (number == 0 ? shown != 2 : shown == 2 && front == number) {
                return;
            }
            shown = number == 0 ? 0 : 2;
            if (number != 0) {
                front = number;
            }
            write();
        }
    }

    /** Our page, as it is to be shown; null: closed. */
    static void page(int[] id, String[] label, int focused, int set) {
        synchronized (LOCK) {
            pageIds = id;
            pageLabels = label;
            pageFront = focused;
            pageActive = set;
            write();
        }
    }

    /** Our picture is on, not Audi's; for the menu's thread. */
    static boolean isOurs() {
        return ourController != null && alive;
    }

    /** Can the car in front be turned by the touch pad? mmi3d decides the same (live.c). */
    static boolean turns() {
        synchronized (LOCK) {
            return shown == 1 && !dark && isOurs() && car && (pageIds != null ? pageFront < Page.RIMS : view == MODES || front == CAR);
        }
    }

    /** May our page open? */
    static boolean ready() {
        return view == MAIN_MENU && key && alive && car && ourController != null && shown == 1;
    }

    static void focus(int id) {
        synchronized (LOCK) {
            if (shown != 1 || front == id) {
                return;
            }
            turned(front, id);
            front = id;
            write();
        }
    }

    /** How far that was, among the entries that are to be seen. */
    private static void turned(int from, int to) {
        int n = 0, a = -1, b = -1;
        for (int i = 0; ids != null && i < ids.length; i++) {
            if ((states[i] & VISIBLE) != 0) {
                a = ids[i] == from ? n : a;
                b = ids[i] == to ? n : b;
                n++;
            }
        }
        if (a >= 0 && b >= 0) {
            Knob.went((b - a + n) % n, n);
        }
    }

    static void press(boolean down) {
        synchronized (LOCK) {
            pressed = down ? 1 : 0;
            if (shown == 1) {
                write();
            }
        }
    }

    static void night(boolean on) {
        synchronized (LOCK) {
            night = on ? 1 : 0;
            write();
        }
    }

    static void state(int id, int s) {
        synchronized (LOCK) {
            for (int i = 0; i < ids.length; i++) {
                if (ids[i] == id && states[i] != s) {
                    states[i] = s;
                    if (shown == 1) {
                        write();
                    }
                }
            }
        }
    }

    /* ---------- the screen, on the menu's thread ---------- */

    private static Object call(Object o, String m, Class[] t, Object[] a) throws Exception {
        return o.getClass().getMethod(m, t).invoke(o, a);
    }

    private static final Class[] NO = new Class[0], INT = new Class[] {Integer.TYPE};
    private static final Object[] NO_ARGS = new Object[0];

    private static void set(Object o, String m, int v) throws Exception {
        call(o, m, INT, new Object[] {new Integer(v)});
    }

    static Object screen() throws Exception {
        Object hmi = field(WIDGET, "hmiService").get(null);
        Object root = Class.forName("de.audi.atip.hmi.HMIService").getMethod("getRootWindow", INT)
                .invoke(hmi, new Object[] {new Integer(0)});
        return Class.forName("de.audi.atip.hmi.IRootWindow").getMethod("getCurrentScreen", NO).invoke(root, new Object[0]);
    }

    /** MAIN_MENU, MODES or 0. */
    private static int which(Object s) throws Exception {
        Class kind = Class.forName(VIEW3D.concat("ScreenWidget3D"));
        int id = kind.isInstance(s) ? field(kind.getName(), "id").getInt(s) : 0;
        return id == MAIN_MENU || id == MODES ? id : 0;
    }

    /** The ring of entries: in the main menu it is not on the screen itself but in a frame on it. */
    private static Object ring(Object parent) throws Exception {
        Class widget = Class.forName(WIDGET), wizard = Class.forName(VIEW3D.concat("WizardWidget3D"));
        List all = widget.isInstance(parent) ? (List) field(WIDGET, "children").get(parent) : null;
        for (int i = 0; all != null && i < all.size(); i++) {
            Object o = all.get(i), in = wizard.isInstance(o) ? o : ring(o);
            if (in != null) {
                return in;
            }
        }
        return null;
    }

    /** A menu that opened before we listened, or before the program was there. */
    private static void takeOver(boolean draw) throws Exception {
        Object s = screen();
        int which = which(s);
        if (which == 0) {
            return;
        }
        if (view != which || shown != 1) {
            Object w = ring(s);
            if (w == null) {
                throw new IllegalStateException("no ring in the menu");
            }
            Object[] b = (Object[]) field(w.getClass().getName(), "buttons").get(w);
            int all = field(w.getClass().getName(), "buttonCount").getInt(w), n = 0;
            int[] id = new int[all], state = new int[all];
            String[] label = new String[all];
            for (int i = 0; i < all; i++) {
                int f = ((Integer) call(b[i], "getFunctionID", NO, new Object[0])).intValue();
                if (f == 1002) {                        /* the menu leaves it out as well */
                    continue;
                }
                id[n] = f;
                state[n] = ((Integer) call(b[i], "getFunctionState", NO, new Object[0])).intValue();
                String t = (String) call(b[i], "getText", NO, new Object[0]);
                label[n++] = t == null ? "" : t.trim();
            }
            view = which;
            synchronized (LOCK) {
                ids = new int[n];
                states = new int[n];
                labels = new String[n];
                System.arraycopy(id, 0, ids, 0, n);
                System.arraycopy(state, 0, states, 0, n);
                System.arraycopy(label, 0, labels, 0, n);
                front = field(w.getClass().getName(), "focusedFunction").getInt(w);
                shown = 1;
                write();
            }
            log("read the menu's entries");
        }
        if (wanted(view)) {
            ours();
            if (draw) {
                repaint();
                said();
            }
        }
    }

    /** The labels follow the mode at the next drawing only if told; the one in front stays off if not put back. */
    private static void labels(Object w, int mode) throws Exception {
        set(w, "setTooltipMode", mode);
        if (mode != LABELS_OFF) {
            method(w, "setLabelOpacity", new Class[] {Integer.TYPE, Float.TYPE}).invoke(w, new Object[] {
                field(w.getClass().getName(), "focusedPosition").get(w), new Float(1.0f)});
        }
        method(w, "setCompositesDirty", new Class[] {Boolean.TYPE}).invoke(w, new Object[] {Boolean.TRUE});
    }

    static Method method(Object o, String name, Class[] t) throws Exception {
        for (Class c = o.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod(name, t);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException e) {
                // the class above it may have it
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static void ours() throws Exception {
        Object s = screen();
        int id = which(s);
        if (id == 0 || id != view) {
            throw new IllegalStateException("not a menu of ours");
        }
        Object w = ring(s);
        Object c = call(s, "getDisplayController", NO, new Object[0]);
        if (w == null || c == null) {
            throw new IllegalStateException(w == null ? "no ring in the menu" : "no screen setup in the menu");
        }
        if (ourController != null && ourController != c) {
            stock();                                    /* the other one of the two */
        }
        if (ourController == null) {
            stockLabels = ((Integer) call(w, "getTooltipMode", NO, new Object[0])).intValue();
        }
        if (ourController == null) {
            log(alive ? "our picture is on" : "dark until ours is there");
        }
        ourController = c;
        ourWizard = w;
        if (id == MODES && ourLift == null) {
            dressed(s, w);
        }
        if (!alive) {
            Page.shut();
        }
        if (id == MAIN_MENU) {
            page(s);
        }
        try {
            Turn.put(s);
        } catch (Throwable t) {
            log("no touch pad for the car", t);
        }
        labels(w, LABELS_OFF);
        set(c, "setStaticContext", alive ? CONTEXT : DARK);
        if (id == MODES) {
            modes();
        }
    }

    private static void page(Object menu) {
        boolean can = false;
        try {
            can = Page.put(menu);
        } catch (Throwable t) {
            log("no key for our page", t);
        }
        boolean say = can && Page.hint();
        synchronized (LOCK) {
            if (key != can || hint != say) {
                key = can;
                hint = say;
                write();
            }
        }
    }

    /** Is the hint to be seen just now? */
    static boolean hinted() {
        return hint && !dark && ready();
    }

    static void unhint() {
        synchronized (LOCK) {
            if (hint) {
                hint = false;
                write();
            }
        }
    }

    private static void stock() {
        Page.shut();
        synchronized (LOCK) {
            if (key) {
                key = false;
                hint = false;
                write();
            }
        }
        Object c = ourController, w = ourWizard;
        ourController = null;
        ourWizard = null;
        try {
            undressed(w);
        } catch (Throwable t) {
            log("could not put drive select back", t);
        }
        try {
            if (c != null) {
                set(c, "setStaticContext", STOCK_CONTEXT);
            }
            if (w != null) {
                labels(w, stockLabels);
            }
        } catch (Throwable t) {
            log("could not put the stock menu back", t);
        }
    }

    /** The program went away while the menu is on: the stock picture at once. */
    static void repaint() throws Exception {
        if (view != MAIN_MENU && view != MODES) {
            return;
        }
        Object s = screen();
        Object c = call(s, "getDisplayController", NO, new Object[0]);
        call(c, "switchToTargetContext", NO, new Object[0]);
        call(s, "triggerRepaint", NO, new Object[0]);
    }

    /** For the log: the screen setup the interface believes in. */
    private static void said() throws Exception {
        Object d = Class.forName("de.audi.atip.hmi.HMIService").getMethod("getDisplayManager", NO)
                .invoke(field(WIDGET, "hmiService").get(null), new Object[0]);
        log("screen setup ".concat(String.valueOf(Class.forName("de.audi.atip.hmi.view.IDisplayManager")
                .getMethod("getCurrentContextID", INT).invoke(d, new Object[] {new Integer(0)}))));
    }

    /* ---------- Audi drive select ---------- */

    private static Object ourLift, bars, frames;        /* Audi's arrows at the wheels, and its small bars: the car's height */
    private static Object marks;                        /* the pictures of the frame round the mode that is set */

    static Object part(Object parent, String name) throws Exception {
        List all = (List) field(WIDGET, "children").get(parent);
        for (int i = 0; all != null && i < all.size(); i++) {
            Object o = all.get(i), in = name.equals(field(WIDGET, "widgetName").get(o)) ? o : part(o, name);
            if (in != null) {
                return in;
            }
        }
        return null;
    }

    /** Audi's frame round the mode that is set, and its arrows, stand where its own car and names are: not to be seen
     * while ours are. The small bars and all buttons and messages stay. */
    private static void dressed(Object s, Object w) throws Exception {
        Object lift = part(s, "charismaLiftModeWidgetD4"), now = part(s, "airsuspensionBarsRedFields"), goal = part(s, "airsuspensionBarsWhiteFrames");
        if (lift == null || now == null || goal == null) {
            throw new IllegalStateException("another drive select");
        }
        Field p = field(WIDGET, "bitmapIndices");
        int[] none = new int[((int[]) p.get(w)).length];
        java.util.Arrays.fill(none, 8047);
        marks = p.get(w);
        ourLift = lift;
        bars = now;
        frames = goal;
        p.set(w, none);
        faint(lift, 0);
    }

    private static void undressed(Object w) throws Exception {
        Object lift = ourLift;
        ourLift = null;
        bars = null;
        frames = null;
        if (lift != null) {
            field(WIDGET, "bitmapIndices").set(w, marks);
            faint(lift, 1);
            Screens.way(0);                             /* nobody asks for the direction any more */
        }
    }

    static void faint(Object w, float o) throws Exception {
        field(WIDGET, "opacity").setFloat(w, o);
        Object[] c = (Object[]) field(WIDGET, "composites").get(w);
        for (int i = 0; c != null && i < c.length; i++) {
            if (c[i] != null) {
                call(c[i], "setOpacity", new Class[] {Float.TYPE}, new Object[] {new Float(o)});
            }
        }
    }

    private static int value(Object w) throws Exception {
        Object m = ((de.audi.tghu.hmi.view.AbstractWidget) w).isVisible() ? field(WIDGET, "model").get(w) : null;
        return m == null ? 0 : ((Integer) method(m, "getValue", NO).invoke(m, new Object[0])).intValue();
    }

    /** Which mode is set, and how high the car stands: read again and again, nobody tells us. */
    private static void modes() throws Exception {
        Object w = ourWizard, lift = ourLift, now = bars, goal = frames;
        if (w == null || lift == null || now == null || goal == null) {
            return;
        }
        int at = field(w.getClass().getName(), "selectedPosition").getInt(w), on = -1, l = value(now), g = value(goal), a = 0;
        Object[] b = (Object[]) field(w.getClass().getName(), "buttons").get(w);
        if (at >= 0 && at < b.length) {
            on = ((Integer) call(b[at], "getFunctionID", NO, new Object[0])).intValue();
        }
        l = l < 0 || l > 5 ? 0 : l;
        if (l > 0 && g > 0) {                           /* Audi shows the next step already while the car rises */
            a = g >= l ? 3 : 2;
        } else if (((de.audi.tghu.hmi.view.AbstractWidget) lift).isVisible()) {
            a = field(lift.getClass().getName(), "currentMode").getInt(lift) & 3;
        }
        synchronized (LOCK) {
            if (active != on || arrows != a || level != l) {
                active = on;
                arrows = a;
                level = l;
                write();
            }
        }
        if (Screens.turns(a)) {
            onHmi(new Menu(7));
        }
    }

    /* ---------- the drive mode for the main menu, and whether the display is on ---------- */

    /* Where the unit keeps the mode: 0 offroad, 1 allroad, 2 efficiency, 3 comfort, 4 auto, 5 dynamic, 6 individual, -1 none. The car
     * tells it by itself, from the start and whatever screen is on (CharismaProcessor.updateCharismaActiveProfile). */
    private static final int MODE_MODEL = 60124, FIRST_MODE = 60138002;
    private static final int SURE = 34, WAITED = 200;   /* looks: some 5 s, some 30 s */
    private static Object modeModel, power;
    private static Method modeValue, powerName;
    private static int modeLooks, modeSame, modeLast = -2;
    private static boolean modeSure, modeOff, powerOff, wasOn;

    private static void state() {
        int now = modeOff ? NO_MODE : NOT_YET;
        if (!modeOff) {
            try {
                now = chosen();
            } catch (Throwable t) {
                modeOff = true;
                now = NO_MODE;
                log("the drive mode cannot be read", t);
            }
        }
        boolean off = false;
        if (!powerOff) {
            try {
                off = black();
            } catch (Throwable t) {
                powerOff = true;
                log("whether the display is on cannot be read", t);
            }
        }
        synchronized (LOCK) {
            if (now != mode || off != dark) {
                if (off != dark) {
                    log(off ? "the display is off: nothing is drawn" : "the display is on again");
                }
                if (now != mode) {
                    log("drive mode ".concat(String.valueOf(now)));
                }
                mode = now;
                dark = off;
                write();
            }
        }
    }

    /** Before the car has told its mode Audi's code puts in a guess, the first one the car has: a value counts once it stayed for
     * a while, and from then on every one at once. No word for long: a car without drive select. */
    private static int chosen() throws Exception {
        if (modeModel == null) {
            Object hmi = field(WIDGET, "hmiService").get(null);
            Object m = hmi == null ? null : method(hmi, "getModel", INT).invoke(hmi, new Object[] {new Integer(MODE_MODEL)});
            if (m != null) {
                modeValue = method(m, "getValue", NO);
                modeModel = m;
            }
        }
        int v = modeModel == null ? 0 : ((Integer) modeValue.invoke(modeModel, NO_ARGS)).intValue();
        if (v < 0 || v > 6) {
            return NO_MODE;
        }
        modeSame = v == modeLast ? modeSame + 1 : 0;
        modeLast = v;
        if (!modeSure && v > 0 && modeSame >= SURE) {
            modeSure = true;
        }
        if (modeSure) {
            return FIRST_MODE + 2 * v;
        }
        if (modeLooks < WAITED) {
            modeLooks++;
            return NOT_YET;
        }
        modeOff = modeModel == null;                    /* nothing to be asked: not again and again */
        return NO_MODE;
    }

    /** Is the display dark? Only after it was on: before that the unit is starting. */
    private static boolean black() throws Exception {
        if (power == null) {
            Object f = field(WIDGET, "framework").get(null), p = f == null ? null : method(f, "getPowerMgr", NO).invoke(f, NO_ARGS);
            if (p == null) {
                return false;
            }
            powerName = method(p, "getCurrentPowerStateName", INT);
            power = p;
        }
        String s = (String) powerName.invoke(power, new Object[] {new Integer(0)});
        if ("HMI_ON".equals(s) || "HMI_ON_MUTE".equals(s)) {
            wasOn = true;
            return false;
        }
        return wasOn && s != null && (s.indexOf("BLACKSCREEN") > 0 || s.indexOf("NO_DISPLAY") > 0 || "HMI_STANDBY".equals(s));
    }

    static void onHmi(Runnable r) throws Exception {
        Object hmi = field(WIDGET, "hmiService").get(null);
        Object d = Class.forName("de.audi.atip.hmi.HMIService").getMethod("getEventDispatcher", NO).invoke(hmi, new Object[0]);
        Object e = Class.forName("de.audi.atip.hmi.event.RunnableEvent")
                .getConstructor(new Class[] {Class.forName("java.lang.Runnable")}).newInstance(new Object[] {r});
        Class.forName("de.audi.atip.hmi.event.EventDispatcher")
                .getMethod("postEvent", new Class[] {Class.forName("de.audi.atip.hmi.event.ATIPEvent")})
                .invoke(d, new Object[] {e});
    }

    /* ---------- the file for mmi3d ---------- */

    /**
     * One record of a fixed size, written in one go, its number first and last,
     * so that a half-written one is seen:
     *   MR2 number shown front pressed night active arrows level entries, then "id usable name"
     * per visible entry, then END number. shown: 0 no, 1 the menu, 4 the menu with a key to our page, 5 the same with the hint over it, 3 our page, 2 a
     * screen of the unit with a scene behind it. While the display is off it is 0. active: in the main menu the drive mode, 0 not known yet.
     */
    private static void write() {
        if (out == null) {
            return;
        }
        try {
            StringBuffer b = new StringBuffer(512);
            int n = 0;
            boolean page = shown == 1 && pageIds != null;
            for (int i = 0; page && i < pageIds.length && n < MOST; i++, n++) {
                b.append(pageIds[i]).append(" 1 ").append(pageLabels[i]).append('\n');
            }
            for (int i = 0; !page && i < ids.length && n < MOST; i++) {
                if ((states[i] & VISIBLE) != 0) {
                    String s = labels[i] == null || labels[i].equals("no tooltip") ? "" : labels[i];
                    if (s.length() > 40) {
                        s = s.substring(0, 40);
                    }
                    b.append(ids[i]).append(' ').append((states[i] & ENABLED) != 0 ? 1 : 0).append(' ')
                            .append(s.replace('\n', ' ').replace('\r', ' ')).append('\n');
                    n++;
                }
            }
            seq++;
            StringBuffer h = new StringBuffer(64);
            h.append("MR2 ").append(seq).append(' ').append(dark ? 0 : page ? 3 : shown == 1 && key && view == MAIN_MENU ? hint ? 5 : 4 : shown).append(' ').append(page ? pageFront : front).append(' ')
                    .append(pressed).append(' ').append(night).append(' ').append(page ? pageActive : shown == 1 && view == MAIN_MENU ? mode : active).append(' ').append(arrows).append(' ').append(level).append(' ').append(n).append('\n');
            byte[] text = h.append(b.toString()).append("END ").append(seq).append('\n').toString().getBytes("UTF-8");
            byte[] all = new byte[SIZE];
            System.arraycopy(text, 0, all, 0, Math.min(text.length, SIZE));
            out.seek(0L);
            out.write(all);
        } catch (Throwable t) {
            log("could not write", t);
        }
    }

    static IEngine3DWizardListener listen(IEngine3DWizardListener l) {
        return l == null || l instanceof Focus ? l : new Focus(l);
    }

    /** What the 3D engine answers: which entry is in front after a turn. */
    private static final class Focus implements IEngine3DWizardListener {
        private final IEngine3DWizardListener next;

        Focus(IEngine3DWizardListener next) {
            this.next = next;
        }

        public void updateFocusedFunction(int id, int session) {
            try {
                focus(id);
            } catch (Throwable ignored) {
                // the menu comes first
            }
            this.next.updateFocusedFunction(id, session);
        }

        public void functionPressed(int id) {
            press(true);
            this.next.functionPressed(id);
        }

        public void functionReleased(int id) {
            press(false);
            this.next.functionReleased(id);
        }
    }
}
