package local.mmireskin;

import de.audi.atip.hmi.event.JoystickEvent;
import de.audi.atip.hmi.event.KeyEvent;
import de.audi.atip.hmi.event.TouchEvent;
import de.audi.atip.hmi.event.WheelButtonEvent;
import de.audi.tghu.hmi.view.AbstractWidget;
import de.audi.tghu.hmi.view.RedrawContext;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Properties;

/**
 * "My car", our own settings page: which car, its colour and wheels, reflections, the look of the lists, the pop-ups, the 3D menu.
 *
 * It is no screen of the interface: the main menu stays open and mmi3d draws the page in the menu's place. This is a
 * part of the main menu that is never seen. It stands before all others, so knob and keys come here first; while the
 * page is closed it takes only the lower right key, which Audi's menu does not use. While it is open Audi's ring gets
 * nothing, and Audi's title and corner names are not to be seen.
 *
 * What is turned to is shown at once by mmi3d, on the car itself. A press has set.sh write it; the list closes only
 * after that. All of this runs on the menu's thread, set.sh in one of its own.
 */
final class Page extends AbstractWidget {
    static final int OK = 17, BACK = 15, UPPER_LEFT = 9, LOWER_LEFT = 10, UPPER_RIGHT = 11, LOWER_RIGHT = 12;
    /* The numbers mmi3d knows them by (src/live.h). */
    private static final int TOP = 9001, CARS = 9100, COLOURS = 9200, RIMS = 9300, VOLS = 9400, VENTS = 9500, VOL_SIZES = 9600, VENT_SIZES = 9700;
    private static final int CAR = 0, COLOUR = 1, WHEELS = 2, SHINE = 3, SMOOTH = 4, LOOK = 5, MENU = 6, TURN = 7, VOLUME = 8, VENT = 9, VOLUME_SIZE = 10, VENT_SIZE = 11, HINT = 12;
    private static final String[] KEY = {"CAR", "COLOUR", "WHEELS", "SHINE", "SMOOTH", "LOOK", "MENU", "TURN", "VOLUME", "VENT", "VOLUME_SIZE", "VENT_SIZE", "HINT"},
        STANDARD = {"auto", "silver", "auto", "1", "0", "1", "1", "0", "default", "default", "normal", "normal", "0"};
    private static final String[] ROW = {"Car model", "Colour", "Wheels", "Reflections and flares", "Smooth edges", "New look of the lists", "3D menu", "Knob direction", "Volume style", "Ventilation style", "Volume size", "Ventilation size"};
    /* As in common.sh, in the same order: value, name, and what its button says. */
    static final String[][] CAR_LIST = {
        {"auto", "As the car is coded", "Auto"}, {"a6", "A6", "A6"}, {"s6", "S6", "S6"}, {"a6avant", "A6 Avant", "A6 Av"}, {"s6avant", "S6 Avant", "S6 Av"},
        {"rs6avant", "RS 6 Avant", "RS 6"}, {"a6allroad", "A6 allroad", "A6 AR"}, {"a7", "A7", "A7"}, {"s7", "S7", "S7"}, {"rs7", "RS 7", "RS 7"}};
    static final String[][] COLOUR_LIST = {{"silver", "Silver"}, {"white", "White"}, {"black", "Black"}, {"grey", "Grey"}, {"blue", "Blue"}, {"red", "Red"},
        {"brown", "Brown"}, {"green", "Green"}};
    static final String[][] WHEEL_LIST = {{"auto", "As the car has them"}, {"a6", "A6 / allroad"}, {"s6", "S6 / A7 / S7"}, {"rs6", "RS 6"}, {"rs7", "RS 7"}};
    static final String[][] STYLE_LIST = {{"default", "Default", "Default"}, {"subtle", "Subtle", "Subtle"}, {"accent", "Accent", "Accent"}};
    static final String[][] SIZE_LIST = {{"small", "Small", "Small"}, {"normal", "Normal", "Normal"}, {"large", "Large", "Large"}};
    static final String[][] VOLUME_LIST = STYLE_LIST, VENT_LIST = STYLE_LIST, VOLUME_SIZE_LIST = SIZE_LIST, VENT_SIZE_LIST = SIZE_LIST;
    /* Audi's, on the main menu: their names would stand over our page. */
    private static final String[] THEIRS = {"title", "sKNW", "skNWLabel", "skNWLabelRSE", "sKNE", "skNELabel", "skNELabelRSE", "sKSW", "skSWLabelInfo"};

    /* The hint in the main menu, that a colour can be chosen here (the user, 0.40): at each start, until one has been here or chosen a
     * colour, and at five starts at the most. */
    private static final int ASK = 0, SHOW = 1, GONE = 2;
    private static final int STARTS = 5, SEEN = 20;     /* looks of Menu.watch, some 3 s: so long it counts as seen */
    private static final Object SET = new Object();     /* one set.sh at a time: they write the same file */
    private static int hint = ASK, starts, looks;       /* starts: with the hint, before this one */
    private static boolean counted;

    private static String smooth;                       /* as mmi3d started with it: it cannot change while it runs */
    private static String volume, vent, volumeSize, ventSize;     /* as the interface loaded them at its start: a change waits for the next restart */
    private static Page open;                           /* null: closed */
    private final Object menu;
    private final String[] value = new String[KEY.length];
    private int list = -1;                              /* -1 the page itself, else CAR, COLOUR or WHEELS */
    private int at, top;                                /* where the knob is; and where it was on the page itself */
    private int down;                                   /* a key we took: its release is ours as well */
    private boolean sure;                               /* asked once whether the 3D menu is to go */
    private String says;                                /* instead of the line below the name */
    private Save saving;

    private Page(Object menu) {
        this.menu = menu;
        read();
        if (smooth == null) {
            smooth = value[SMOOTH];
        }
        if (volume == null) {
            volume = value[VOLUME];
            vent = value[VENT];
            volumeSize = value[VOLUME_SIZE];
            ventSize = value[VENT_SIZE];
        }
    }

    /** Puts this part into the main menu; false: that key is Audi's here. */
    static boolean put(Object menu) throws Exception {
        List in = (List) Menu.field(Menu.WIDGET, "children").get(menu);
        if (in.size() > 0 && in.get(0) instanceof Page) {
            return free(menu);
        }
        if (!free(menu)) {
            return false;
        }
        in.add(0, new Page(menu));
        return true;
    }

    /* ---------- the hint ---------- */

    /** Whenever the main menu comes: is the hint to be there? Settled once for this start; a colour may be chosen elsewhere meanwhile. */
    static synchronized boolean hint() {
        if (hint == GONE) {
            return false;
        }
        String[] v = choices();
        if (hint == ASK) {
            starts = STARTS;
            for (int i = 0; i < STARTS; i++) {
                if (String.valueOf(i).equals(v[HINT])) {
                    starts = i;
                }
            }
            hint = starts < STARTS ? SHOW : GONE;
        }
        if (!v[COLOUR].equals(STANDARD[COLOUR])) {
            hint = GONE;
        }
        return hint == SHOW;
    }

    /** From Menu's own thread, again and again. */
    static void seen() {
        if (!counted && Menu.hinted() && ++looks >= SEEN) {
            count(false);
        }
    }

    /** One more start with the hint; or one has been here: never again. */
    private static synchronized void count(boolean here) {
        if (here ? starts < STARTS : !counted) {
            starts = here ? STARTS : starts + 1;
            counted = true;
            Thread t = new Thread(new Save(null, HINT, String.valueOf(starts)), "MmiReskin hint");
            t.setDaemon(true);
            t.start();
        }
    }

    private static synchronized void gone() {
        hint = GONE;
        Menu.unhint();
    }

    private boolean isFree() {
        try {
            return free(menu);
        } catch (Exception x) {
            return false;
        }
    }

    private static boolean free(Object menu) throws Exception {
        Object key = Menu.part(menu, "skSE");
        return key != null && !((AbstractWidget) key).isVisible();
    }

    /** Closed. Whoever calls this has the menu drawn anew, unless it is being left. */
    static void shut() {
        Page p = open;
        if (p == null) {
            return;
        }
        open = null;
        p.saving = null;
        Menu.page(null, null, 0, 0);
        p.theirs(true);
    }

    public void render(RedrawContext c) {
        // nothing to be seen
    }

    /* ---------- knob and keys ---------- */

    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (e.isConsumed()) {
            return;
        }
        if (open != this && k == BACK && Menu.hinted()) {   /* not now: this one press is ours */
            count(false);
            gone();
            down = k;
            e.consume(true);
            return;
        }
        if (open != this) {
            if (k != LOWER_RIGHT || !Menu.ready() || !isFree()) {
                return;
            }
            down = k;
            e.consume(true);
            begin();
            return;
        }
        if (k == OK) {
            if (saving == null) {
                press();
            }
        } else if (k == BACK || k == LOWER_LEFT) {
            back();
        } else if (k != UPPER_LEFT && k != UPPER_RIGHT && k != LOWER_RIGHT) {
            return;                                     /* Radio, Media and so on leave the menu, and so this */
        }
        down = k;
        e.consume(true);
    }

    public void keyReleased(KeyEvent e) {
        if (down != 0 && e.getKeyCode() == down && !e.isConsumed()) {
            down = 0;
            e.consume(true);
        }
    }

    public void keyTurned(WheelButtonEvent e) {
        if (open != this || e.isConsumed()) {
            return;
        }
        e.consume(false);
        if (saving == null) {
            int n = entries();
            at = ((at + ((e.getDirection() == 0) == Knob.reversed() ? 1 : -1) * e.getClickCount()) % n + n) % n;
            sure = false;
            says = null;
            show();
        }
    }

    public void keyMoved(JoystickEvent e) {
        if (open == this && !e.isConsumed()) {
            e.consume(false);
        }
    }

    public void touchPadPressed(TouchEvent e) {
        touched(e);
    }

    public void touchPadReleased(TouchEvent e) {
        touched(e);
    }

    public void touchPadPositionMoved(TouchEvent e) {
        touched(e);
    }

    public void touchPadCharactersRecognized(TouchEvent e) {
        touched(e);
    }

    private void touched(TouchEvent e) {
        if (open == this && !e.isConsumed()) {
            e.consume(false);
        }
    }

    /* ---------- the page ---------- */

    private void begin() {
        read();
        list = -1;
        at = 0;
        sure = false;
        says = null;
        saving = null;
        open = this;
        hint();                                         /* should nobody have asked yet: how many starts there were */
        count(true);
        gone();
        theirs(false);
        show();
        redraw();
        Menu.log("our page is open");
    }

    private void press() {
        if (list >= 0) {
            String to = of(list)[at][0];
            if (to.equals(value[list])) {
                up();
            } else {
                save(list, to);
            }
        } else if (at <= WHEELS || at == VOLUME || at == VENT || at == VOLUME_SIZE || at == VENT_SIZE) {
            top = at;
            list = at;
            at = index(of(list), value[list]);
            says = null;
            show();
        } else if (at != MENU) {
            save(at, value[at].equals("0") ? "1" : "0");
        } else if (sure) {
            save(MENU, "0");
        } else {
            sure = true;
            says = "Press again: Audi's menu, until turned on in the green menu";
            show();
        }
    }

    private void back() {
        if (list >= 0 || saving != null || sure) {
            saving = null;                              /* it is written all the same; read again */
            read();
            if (list >= 0) {
                up();
            } else {
                sure = false;
                says = null;
                show();
            }
        } else {
            shut();
            redraw();
        }
    }

    private void up() {
        list = -1;
        at = top;
        sure = false;
        says = null;
        show();
    }

    private void save(int what, String to) {
        saving = new Save(this, what, to);
        says = "Saving";
        show();
        Thread t = new Thread(saving, "MmiReskin settings");
        t.setDaemon(true);
        t.start();
    }

    private void saved(Save s) {
        if (open != this || saving != null && saving != s) {
            return;
        }
        if (saving == null) {                           /* one did not wait for it */
            read();
            show();
            return;
        }
        saving = null;
        sure = false;
        says = null;
        read();
        if (!s.ok || !value[s.what].equals(s.to)) {
            says = "Could not be saved";
            show();
        } else if (list >= 0) {
            up();
        } else {
            show();
        }
    }

    private static String[][] of(int list) {
        return list == CAR ? CAR_LIST : list == COLOUR ? COLOUR_LIST : list == WHEELS ? WHEEL_LIST : list == VOLUME ? VOLUME_LIST
                : list == VENT ? VENT_LIST : list == VOLUME_SIZE ? VOLUME_SIZE_LIST : VENT_SIZE_LIST;
    }

    private static int index(String[][] in, String value) {
        for (int i = 0; i < in.length; i++) {
            if (in[i][0].equals(value)) {
                return i;
            }
        }
        return 0;
    }

    private int entries() {
        return list < 0 ? ROW.length : of(list).length;
    }

    /** What the entry of the page itself is set to. */
    private String line(int i) {
        if (i <= WHEELS) {
            return of(i)[index(of(i), value[i])][1];
        }
        if (i == VOLUME || i == VENT || i == VOLUME_SIZE || i == VENT_SIZE) {
            String name = of(i)[index(of(i), value[i])][1];
            String was = i == VOLUME ? volume : i == VENT ? vent : i == VOLUME_SIZE ? volumeSize : ventSize;
            return value[i].equals(was) ? name : name.concat(", after the next restart of the MMI");
        }
        boolean on = !value[i].equals("0");
        if (i == TURN) {
            return on ? "Reversed" : "Normal: the rings follow your hand";
        }
        if (i == LOOK && on != Skin.on || i == SMOOTH && on == smooth.equals("0")) {
            return on ? "On, after the next restart of the MMI" : "Off, after the next restart of the MMI";
        }
        return on ? "On" : "Off";
    }

    /** For mmi3d: name, line below it, value, what its button says; tabs between. */
    private void show() {
        int n = entries(), first = list < 0 ? TOP : list == CAR ? CARS : list == COLOUR ? COLOURS : list == WHEELS ? RIMS
                : list == VOLUME ? VOLS : list == VENT ? VENTS : list == VOLUME_SIZE ? VOL_SIZES : VENT_SIZES;
        int[] id = new int[n];
        String[] text = new String[n];
        int set = list < 0 ? -1 : index(of(list), value[list]);
        for (int i = 0; i < n; i++) {
            id[i] = first + i;
            String[] c = list < 0 ? null : of(list)[i];
            String below = i == at && says != null ? says : c == null ? line(i) : i == set ? "In use" : "Press to keep it";
            text[i] = (c == null ? ROW[i] : c[1]).concat("\t").concat(below);
            if (c != null) {
                text[i] = text[i].concat("\t").concat(c[0]).concat("\t").concat(c.length > 2 ? c[2] : "");
            }
        }
        Menu.page(id, text, first + at, set < 0 ? -1 : first + set);
    }

    /** The choices as they are written now. */
    private void read() {
        System.arraycopy(choices(), 0, value, 0, value.length);
    }

    private static String[] choices() {
        String[] value = new String[KEY.length];
        Properties p = new Properties();
        InputStream f = null;
        try {
            f = new FileInputStream(Menu.DIR.concat(".conf"));
            p.load(f);
        } catch (java.io.IOException e) {
            // never chosen: as they come
        } finally {
            close(f);
        }
        for (int i = 0; i < KEY.length; i++) {
            value[i] = p.getProperty("MMIRESKIN_".concat(KEY[i]), STANDARD[i]).trim();
        }
        return value;
    }

    private static void close(InputStream f) {
        try {
            if (f != null) {
                f.close();
            }
        } catch (java.io.IOException ignored) {
            // nothing to do
        }
    }

    /** Audi's title and corner names on or off the menu. */
    private void theirs(boolean seen) {
        for (int i = 0; i < THEIRS.length; i++) {
            try {
                Object w = Menu.part(menu, THEIRS[i]);
                if (w != null) {
                    Menu.faint(w, seen ? 1 : 0);
                }
            } catch (Throwable t) {
                Menu.log("our page: Audi's ".concat(THEIRS[i]), t);
            }
        }
    }

    private static void redraw() {
        try {
            Menu.repaint();
        } catch (Throwable t) {
            Menu.log("our page: could not draw anew", t);
        }
    }

    /** One choice on its way into the unit, first on a thread of its own, then on the menu's. */
    private static final class Save implements Runnable {
        final int what;
        final String to;
        boolean ok;
        private final Page page;
        private boolean done;

        Save(Page page, int what, String to) {
            this.page = page;
            this.what = what;
            this.to = to;
        }

        public void run() {
            if (done) {
                page.saved(this);
                return;
            }
            synchronized (SET) {
                set();
            }
            Menu.log("our page: ".concat(KEY[what]).concat(" ").concat(to).concat(ok ? "" : " was refused"));
            done = true;
            if (page == null) {
                return;
            }
            try {
                Menu.onHmi(this);
            } catch (Throwable t) {
                Menu.log("our page: could not go on", t);
            }
        }

        private void set() {
            InputStream in = null;
            try {
                Process p = Runtime.getRuntime().exec(new String[] {"/bin/sh", Menu.DIR.concat("/set.sh"), "MMIRESKIN_".concat(KEY[what]), to});
                in = p.getInputStream();
                byte[] b = new byte[256];
                while (in.read(b) > 0) {
                    // it would wait for us with a full pipe
                }
                ok = p.waitFor() == 0;
            } catch (Throwable t) {
                Menu.log("our page: could not save", t);
            } finally {
                close(in);
            }
        }
    }
}
