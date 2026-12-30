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
 * Off: no file ON, or a card in with a file MmiReskin/OFF.
 */
public final class Menu implements Runnable {
    static final int MAIN_MENU = 1, STOCK_CONTEXT = 24, CONTEXT = 99, DARK = 0, LABELS_OFF = 3;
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
    private static int seq, front = -1, shown, pressed, night;
    private static int[] ids = new int[0], states = new int[0];
    private static String[] labels = new String[0];
    private static RandomAccessFile out;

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

    private Menu(int job) {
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
            } else if (this.job >= 4) {
                takeOver(this.job == 4);                /* 5: the menu is about to be drawn anyway */
            } else if ((alive || coming) && view == MAIN_MENU) {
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
        if (lines++ >= 100) {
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
            }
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

    static void enter(int id) {
        view = id;
        if (id != MAIN_MENU) {
            return;
        }
        synchronized (LOCK) {
            pressed = 0;
        }
        if (alive || coming) {
            /* The ring may still talk past us, the first time: read it as soon as the menu is there, before it is drawn. */
            try {
                onHmi(new Menu(5));
            } catch (Throwable t) {
                log("could not look at the menu", t);
            }
        }
    }

    static void exit(int id) {
        if (id != MAIN_MENU) {
            return;
        }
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
        if (view != MAIN_MENU) {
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
            if (alive || coming) {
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

    static boolean hasCar() {
        return car;
    }

    /** A playing station is on the screen, with the program's picture behind it, or no longer. */
    static void station(boolean on) {
        synchronized (LOCK) {
            int now = on ? 2 : shown == 2 ? 0 : shown;
            if (now != shown) {
                shown = now;
                write();
            }
        }
    }

    static void focus(int id) {
        synchronized (LOCK) {
            if (shown != 1 || front == id) {
                return;
            }
            front = id;
            write();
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

    private static void set(Object o, String m, int v) throws Exception {
        call(o, m, INT, new Object[] {new Integer(v)});
    }

    private static Object screen() throws Exception {
        Object hmi = field(WIDGET, "hmiService").get(null);
        Object root = Class.forName("de.audi.atip.hmi.HMIService").getMethod("getRootWindow", INT)
                .invoke(hmi, new Object[] {new Integer(0)});
        return Class.forName("de.audi.atip.hmi.IRootWindow").getMethod("getCurrentScreen", NO).invoke(root, new Object[0]);
    }

    private static boolean isMainMenu(Object s) throws Exception {
        Class kind = Class.forName(VIEW3D.concat("ScreenWidget3D"));
        return kind.isInstance(s) && field(kind.getName(), "id").getInt(s) == MAIN_MENU;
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
        if (!isMainMenu(s)) {
            return;
        }
        if (view != MAIN_MENU || shown != 1) {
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
            view = MAIN_MENU;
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
        if (alive || coming) {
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
        if (!isMainMenu(s)) {
            throw new IllegalStateException("not the main menu");
        }
        Object w = ring(s);
        Object c = call(s, "getDisplayController", NO, new Object[0]);
        if (w == null || c == null) {
            throw new IllegalStateException(w == null ? "no ring in the menu" : "no screen setup in the menu");
        }
        if (ourController == null) {
            stockLabels = ((Integer) call(w, "getTooltipMode", NO, new Object[0])).intValue();
        }
        if (ourController == null) {
            log(alive ? "our picture is on" : "dark until ours is there");
        }
        ourController = c;
        ourWizard = w;
        labels(w, LABELS_OFF);
        set(c, "setStaticContext", alive ? CONTEXT : DARK);
    }

    private static void stock() {
        Object c = ourController, w = ourWizard;
        ourController = null;
        ourWizard = null;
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
    private static void repaint() throws Exception {
        if (view != MAIN_MENU) {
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

    private static void onHmi(Runnable r) throws Exception {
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
     *   MR1 number shown front pressed night entries, then "id usable name"
     * per visible entry, then END number.
     */
    private static void write() {
        if (out == null) {
            return;
        }
        try {
            StringBuffer b = new StringBuffer(512);
            int n = 0;
            for (int i = 0; i < ids.length && n < MOST; i++) {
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
            h.append("MR1 ").append(seq).append(' ').append(shown).append(' ').append(front).append(' ')
                    .append(pressed).append(' ').append(night).append(' ').append(n).append('\n');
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
