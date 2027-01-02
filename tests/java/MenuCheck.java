import de.audi.atip.hmi.*;
import de.audi.atip.hmi.event.*;
import de.audi.atip.hmi.view.IDisplayManager;
import de.audi.atip.log.*;
import de.audi.tghu.hmi.view.*;
import de.audi.tghu.hmi.view.mibhigh.integration3d.*;
import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.*;
import de.audi.tghu.hmi.view.mibhigh.integration3d.kanzi.*;
import java.io.*;
import java.lang.reflect.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Runs MmiReskin.jar inside Audi's own menu classes: the real 3D engine client, screen, ring and screen switch. Stand-ins: the engine (a socket), the display and the program. */
public final class MenuCheck {
    static final BlockingQueue<Integer> switches = new LinkedBlockingQueue<>();
    static final BlockingQueue<int[]> answers = new LinkedBlockingQueue<>();
    static final ExecutorService hmi = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "HMI"); t.setDaemon(true); return t; });
    static final int[] IDS = { 1003, 1004, 1005, 1012, 1007, 1008, 1009, 1010, 1002 };
    static final String[] NAMES = { "Automobilis", "Telefonas", "Audi connect", "Android Auto", "Navigacija", "Medija", "Radijas", "Garsas ąčę", "no tooltip" };
    static volatile boolean counts;   /* false: right is the entry before, as in the car (the owner, 2027-01-02) */ static volatile int engineDir = -1, engineAt, asked, shown = -1;
    static final List<Integer> engineGot = Collections.synchronizedList(new ArrayList<>());
    static Path tmp; static int bad;
    static HMITerminalImplMIBHigh3D terminal; static ScreenWidget3D screen; static WizardWidget3D wizard; static volatile Object current;

    static void check(String what, boolean ok) { System.out.println((ok ? "ok    " : "FAIL  ") + what); if (!ok) bad++; }
    static Field f(Class<?> c, String n) throws Exception { for (; c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f; } catch (NoSuchFieldException e) { } throw new NoSuchFieldException(n); }
    static <T> T blank(Class<T> c) throws Exception { Field u = f(Class.forName("sun.misc.Unsafe"), "theUnsafe"); return c.cast(((sun.misc.Unsafe) u.get(null)).allocateInstance(c)); }
    @SuppressWarnings("unchecked") static <T> T stand(Class<T> c, InvocationHandler h) { return (T) java.lang.reflect.Proxy.newProxyInstance(c.getClassLoader(), new Class<?>[] { c }, h); }
    static Object nothing(Method m) { Class<?> r = m.getReturnType(); return r == boolean.class ? (Object) false : r == int.class ? (Object) 0 : r == long.class ? (Object) 0L : r == float.class ? (Object) 0f : null; }
    static void onHmi(Callable<Object> c) throws Exception { hmi.submit(c).get(5, TimeUnit.SECONDS); }
    static String[] file() throws Exception { byte[] b = Files.readAllBytes(tmp.resolve("r.menu")); if (b.length != 2048) throw new IllegalStateException("size " + b.length); return new String(b, StandardCharsets.UTF_8).replace("\0", "").split("\n"); }
    static boolean said(String s) throws Exception { return Files.readString(tmp.resolve("r.java.log")).contains(s); }
    static boolean until(Callable<Boolean> c, int ms) throws Exception { long end = System.nanoTime() + ms * 1000000L; do { if (c.call()) return true; Thread.sleep(10); } while (System.nanoTime() < end); return false; }
    /** number shown front pressed night entries active arrows level */
    static int[] head() throws Exception { String[] l = file(); String[] w = l[0].split(" "); if (!l[l.length - 1].equals("END " + w[1])) throw new IllegalStateException("torn"); if (!w[0].equals("MR2")) throw new IllegalStateException(w[0]); int[] r = new int[9]; for (int i = 0; i < 5; i++) r[i] = Integer.parseInt(w[i + 1]); r[5] = Integer.parseInt(w[9]); for (int i = 6; i < 9; i++) r[i] = Integer.parseInt(w[i]); return r; }

    static void engine(ServerSocket ss) {
        try (Socket s = ss.accept()) {
            DataInputStream in = new DataInputStream(s.getInputStream()); DataOutputStream out = new DataOutputStream(s.getOutputStream());
            for (;;) {
                int n = in.readInt(), id = in.readInt(); byte[] b = new byte[n]; in.readFully(b); DataInputStream d = new DataInputStream(new ByteArrayInputStream(b)); engineGot.add(id);
                if (id == 10004) { int dir = d.readInt(), clicks = d.readInt(), ses = d.readInt(); engineDir = dir; engineAt = Math.floorMod(engineAt + ((dir > 0) != counts ? clicks : -clicks), 8); asked = ses; send(out, 20000, IDS[engineAt], ses); }
                if (id == 10005) send(out, 20001, IDS[engineAt]);
                if (id == 10007) send(out, 20002, IDS[engineAt]);
            }
        } catch (IOException e) { }
    }
    static void send(DataOutputStream o, int id, int... v) throws IOException { o.writeInt(v.length * 4); o.writeInt(id); for (int i : v) o.writeInt(i); o.flush(); }

    static volatile boolean beating, hasCar; static int beat;
    static void program(boolean on) throws Exception { beating = on; if (on) Thread.sleep(500); }

    /** What ScreenWidget3D.connected and the ring do when the main menu opens; the switch comes after it, as in HWGManager. */
    static void open(int id) throws Exception {
        onHmi(() -> {
            f(ScreenWidget3D.class, "id").setInt(screen, id); current = null;      /* ScreenManager.connectScreen: first this, then the window gets it */
            IEngine3D e = (IEngine3D) f(ScreenWidget3D.class, "engine3D").get(null);
            e.startViewInitialization(); e.enterView(id);
            int[] st = new int[9]; Arrays.fill(st, 615); st[8] = 614; st[3] = 615 & ~4;
            terminal.get3DWizard().initializeWizard(true, IDS, st, NAMES, IDS[engineAt]);
            e.finishViewInitialization(-1); current = screen; if (paintsAtOnce) screen.getDisplayController().switchToTargetContext(); return null; });
        if (!paintsAtOnce) onHmi(() -> { screen.getDisplayController().switchToTargetContext(); return null; });
    }
    /** As SystemScreenBag1 builds the main menu: the ring is in a frame, not on the screen itself. */
    static Object frame() throws Exception { Object b = blank(de.audi.tghu.hmi.view.d4.BorderWidgetD4.class); f(b.getClass(), "children").set(b, new ArrayList<Object>(List.of(wizard))); return b; }
    static boolean paintsAtOnce; static volatile int onScreen;
    static void close(int id) throws Exception { onHmi(() -> { onScreen = 0; IEngine3D e = (IEngine3D) f(ScreenWidget3D.class, "engine3D").get(null); e.stopRendering(); e.exitView(id); current = null; return null; }); }
    static Integer switched() throws Exception { return switches.poll(2, TimeUnit.SECONDS); }

    public static void main(String[] a) {
        Thread end = new Thread(() -> { try { Thread.sleep(50000); } catch (InterruptedException e) { } System.out.println("FAIL  took too long"); System.exit(1); }); end.setDaemon(true); end.start();
        try { if (a.length > 1 && a[1].equals("modes")) modes(a); else if (a.length > 1 && a[1].equals("car")) car(a); else if (a.length > 1 && (a[1].equals("real") || a[1].startsWith("first"))) real(a); else if (a.length > 1) early(a); else run(a); } catch (Throwable t) { t.printStackTrace(System.out); System.out.println("FAILED"); System.exit(1); }
    }

    /** The car's start: the main menu is open before anybody listens. How the program behaves: a[1]. */
    static void early(String[] a) throws Exception {
        String how = a[1]; System.setProperty("mmireskin.dark", how.equals("never") ? "1500" : "15000");
        KanziApplication app = setup(a, how.equals("fails") ? "sleep 1; exit 1" : "sleep 20");
        wizard = blank(WizardWidget3D.class); AbstractButtonWidget[] bs = new AbstractButtonWidget[9];
        for (int i = 0; i < 9; i++) { final int k = i; bs[i] = blank(ButtonWidget3D.class); f(ButtonWidget3D.class, "functionID").setInt(bs[i], IDS[i]); f(ButtonWidget3D.class, "text").set(bs[i], i == 8 ? null : NAMES[i] + " "); f(ButtonWidget3D.class, "widgetState").setInt(bs[i], i == 3 ? 615 & ~4 : 615); }
        f(WizardWidget3D.class, "buttons").set(wizard, bs); f(WizardWidget3D.class, "buttonCount").setInt(wizard, 9); f(WizardWidget3D.class, "focusedFunction").setInt(wizard, 1007); f(WizardWidget3D.class, "focusedPosition").setInt(wizard, 4); wizard.setTooltipMode(1);
        f(AbstractWidget.class, "children").set(screen, new ArrayList<Object>(List.of(frame(), screen.getDisplayController())));
        Field wz = f(terminal.getClass(), "wizard3d"); app.initializeEngine(41, false, blank(NullLogChannel.class)); wz.set(null, app); f(ScreenWidget3D.class, "engine3D").set(null, app); app.registerWizardListener((IEngine3DWizardListener) Engine3DWizardListener.class.getConstructor(int.class, EventDispatcher.class).newInstance(0, AbstractWidget.hmiService.getEventDispatcher()));
        f(ScreenWidget3D.class, "id").setInt(screen, 1); onHmi(() -> { current = screen; screen.getDisplayController().switchToTargetContext(); return null; });
        check(how + ": the stock menu was open first", switched() == 24);
        Integer s = switched(); check(how + ": nothing behind it while ours comes, labels off", s != null && s == 0 && wizard.getTooltipMode() == 3);
        String[] l = file(); int[] h = head(); check(how + ": its entries are read from the menu itself", h[1] == 1 && h[2] == 1007 && h[5] == 8 && l[1].equals("1003 1 Automobilis") && l[4].equals("1012 0 Android Auto") && l[8].equals("1010 1 Garsas ąčę"));
        if (how.equals("comes")) {
            Thread.sleep(700); beating = true; s = switched(); check("comes: ours takes over the open menu", s != null && s == 99 && wizard.getTooltipMode() == 3);
            engineAt = 4; onHmi(() -> { terminal.get3DWizard().keyTurned(0, 1, 1); return null; }); check("comes: the knob is followed", until(() -> head()[2] == 1008, 1000));
        } else {
            s = switched(); check(how + ": the stock menu is back, with its label", s != null && s == 24 && wizard.getTooltipMode() == 1);
            if (how.equals("never")) { beating = true; s = switched(); check("never: comes after all, ours takes over", s != null && s == 99 && wizard.getTooltipMode() == 3); }
        }
        if (how.equals("comes")) check("the program is told the car of the coding", Files.readString(tmp.resolve("started")).equals("started 573 5\n"));
        close(1); check(how + ": closed", head()[1] == 0); Thread.sleep(400); check(how + ": no switch after that", switches.isEmpty());
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad == 0 ? 0 : 1);
    }

    /** The car's start in the order the unit has it: the engine first, our code, the first screen much later. No stock menu, ever. */
    static void first(String how, KanziApplication app, DisplayControllerWidget dc) throws Exception {
        Field en = f(ScreenWidget3D.class, "engine3D"), wz = f(terminal.getClass(), "wizard3d"); en.set(null, null); wz.set(null, null);
        app.initializeEngine(41, false, blank(NullLogChannel.class)); check(how + ": in place before the first screen", until(() -> en.get(null) != null && en.get(null) != app, 3000));
        if (how.equals("first-ready")) { beating = true; Thread.sleep(800); }
        onScreen = -1; switches.clear();
        for (int round = 1; round <= 3; round++) { final int r = round;
            hmi.submit(() -> {              /* ScreenManager.connectScreen, all in one event; the drawing is another one, posted by it */
                IEngine3D e = (IEngine3D) en.get(null); e.startViewInitialization(); e.enterView(1);
                if (wz.get(null) == null) { wz.set(null, app); app.registerWizardListener((IEngine3DWizardListener) Engine3DWizardListener.class.getConstructor(int.class, EventDispatcher.class).newInstance(0, AbstractWidget.hmiService.getEventDispatcher())); }
                Method m = WizardWidget3D.class.getDeclaredMethod("initialize3DEngine"); m.setAccessible(true); m.invoke(wizard); e.finishViewInitialization(-1); current = screen;
                AbstractWidget.hmiService.getEventDispatcher().postEvent(new RunnableEvent(() -> dc.switchToTargetContext())); return null; }).get(5, TimeUnit.SECONDS);
            Integer s = switched(); int want = how.equals("first-ready") || r > 1 ? 99 : 0; check(how + ": opening " + r + ", the first picture is " + (want == 99 ? "ours" : "dark"), s != null && s == want && wizard.getTooltipMode() == 3);
            check(how + ": its entries are there", until(() -> { int[] h = head(); return h[1] == (older() ? 4 : 1) && h[5] > 5; }, 1000));
            if (want == 0) { beating = true; s = switched(); check(how + ": then ours", s != null && s == 99); }
            Thread.sleep(400); engineAt = 0; check(how + ": the knob is followed", until(() -> { onHmi(() -> { terminal.get3DWizard().keyTurned(0, 1, 7); return null; }); Thread.sleep(50); return head()[2] == IDS[engineAt]; }, 1500));
            onHmi(() -> { ((IEngine3D) en.get(null)).exitView(1); current = null; onScreen = 0; return null; }); if (r == 1 && how.equals("first-ready")) Thread.sleep(300);
            check(how + ": nothing else was ever on the screen", switches.isEmpty()); onScreen = -1; }
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad == 0 ? 0 : 1);
    }

    /** Knob and keys as ScreenWidget gives them on, to its parts in their order until one takes it (AbstractWidget.keyPressed);
     * true: taken. Not through ScreenWidget itself: it wants pop-ups and an idle timer. */
    static void parts(java.util.function.Consumer<AbstractWidget> give, KeyEvent e) throws Exception { onHmi(() -> { List<?> in = (List<?>) f(AbstractWidget.class, "children").get(screen); for (int i = 0, n = in.size(); i < n && !e.isConsumed(); i++) give.accept((AbstractWidget) in.get(i)); return null; }); }
    static boolean key(int code, boolean down) throws Exception { KeyEvent e = blank(KeyEvent.class); f(KeyEvent.class, "keyCode").setInt(e, code); parts(w -> { if (down) w.keyPressed(e); else w.keyReleased(e); }, e); return e.isConsumed(); }
    static boolean press(int code) throws Exception { boolean a = key(code, true), b = key(code, false); return a && b; }
    static boolean turn(int clicks) throws Exception { WheelButtonEvent e = blank(WheelButtonEvent.class); f(WheelButtonEvent.class, "direction").setInt(e, clicks > 0 ? 0 : 1); f(WheelButtonEvent.class, "clickCount").setInt(e, Math.abs(clicks)); parts(w -> w.keyTurned(e), e); return e.isConsumed(); }
    /** The entry in front, as our page tells it: name, line, value, button. */
    static String front() throws Exception { int[] h = head(); for (String l : file()) if (l.startsWith(h[2] + " 1 ")) return l.substring(l.indexOf(" 1 ") + 3); return "?"; }
    static boolean at(int shown, int front, int entries, int set) throws Exception { int[] h = head(); return h[1] == shown && h[2] == front && h[5] == entries && h[6] == set; }
    static void setter(String more) throws Exception { Path c = Path.of(tmp + ".conf"); Files.writeString(tmp.resolve("set.sh"), "echo \"$1 $2\" >> " + tmp + "/asked\n" + more + "\n( grep -v \"^$1=\" " + c + "; echo \"$1=$2\" ) > " + c + ".new\nmv " + c + ".new " + c + "\necho \"$1 is $2\"\n"); }
    static float seen(String name) throws Exception { return f(AbstractWidget.class, "opacity").getFloat(named(screen, !older() ? name : name.equals("skSWLabelInfo") ? "skSELabelAsia" : name.equals("sKSW") ? "title" : name)); }
    /** K2570 and K2589: the key is called skSEAsia and hidden from the start, and there is no corner on the left. */
    static boolean older() throws Exception { try { named(screen, "skSE"); return false; } catch (IllegalStateException e) { return true; } }

    /** What the menu's engine is told when the knob is turned: 0 right, 1 left. */
    static int way(int clicks) throws Exception { engineDir = -1; for (int i = 0; i < 40 && engineDir < 0; i++) { if (i % 10 == 0) turn(clicks); Thread.sleep(25); } return engineDir; }

    /* the touch pad: what the unit is asked to make of a finger (9 Audi's radio presets, 6 movement), through Audi's own screens */
    static volatile int padMode = 9, padIs = 1, presetsOn = -1; static Object padThere, presets;
    static void pad() throws Exception {
        Class<?>[] k2 = { de.audi.atip.hmi.model.HMIModel.class, de.audi.atip.hmi.modelaccess.ChoiceModelGUI.class, de.audi.atip.hmi.modelaccess.ChoiceModelApp.class }; ClassLoader cl = MenuCheck.class.getClassLoader();
        padThere = java.lang.reflect.Proxy.newProxyInstance(cl, k2, (p, m, v) -> m.getName().equals("getValue") ? (Object) padIs : nothing(m)); presets = java.lang.reflect.Proxy.newProxyInstance(cl, k2, (p, m, v) -> { if (m.getName().equals("setValue")) presetsOn = (Integer) v[0]; return nothing(m); });
        Field k = f(ScreenWidget.class, "kbdServices"); k.set(null, new de.audi.atip.hmi.KbdService[] { stand(de.audi.atip.hmi.KbdService.class, (p, m, v) -> { if (m.getName().equals("setRecognizerMode")) { boolean n = padMode != (Integer) v[0]; padMode = (Integer) v[0]; return n; } return m.getName().equals("getRecognizerMode") ? (Object) padMode : nothing(m); }) });
        f(AbstractWidget.class, "initContext").set(screen, blank(InitializationContext.class)); f(ScreenWidget.class, "desiredRecognizerMode").setInt(screen, 9); }
    /** A finger as Audi's distributor gives it on: 10904 down, 10905 up, 10912 moved by so much. */
    static boolean finger(int id, int x, int y) throws Exception { de.audi.atip.hmi.event.TouchEvent e = new de.audi.atip.hmi.event.TouchEvent(null, id, 0L, 0, x, y, 0); onHmi(() -> { List<?> in = (List<?>) f(AbstractWidget.class, "children").get(screen); for (int i = 0; i < in.size() && !e.isConsumed(); i++) { AbstractWidget w = (AbstractWidget) in.get(i); if (id == 10904) w.touchPadPressed(e); else if (id == 10905) w.touchPadReleased(e); else w.touchPadPositionMoved(e); } return null; }); return e.isConsumed(); }
    static String turned() throws Exception { Path p = tmp.resolve("r.turn"); if (!Files.exists(p)) return "none"; byte[] b = Files.readAllBytes(p); String[] w = new String(b, StandardCharsets.UTF_8).replace("\0", "").trim().split(" "); return b.length == 64 && w.length == 7 && w[0].equals("TR1") && w[5].equals("END") && w[1].equals(w[6]) ? w[2] + " " + w[3] + " " + w[4] : "wrong"; }
    static boolean padOn(int m) throws Exception { return until(() -> padMode == m && f(ScreenWidget.class, "desiredRecognizerMode").getInt(screen) == m, 1500); }

    /** Our own page in Audi's own main menu. */
    static void page() throws Exception {
        Path conf = Path.of(tmp + ".conf"); Files.writeString(conf, "MMIRESKIN_MENU=1\nMMIRESKIN_LOOK=1\nMMIRESKIN_CAR=auto\nMMIRESKIN_COLOUR=blue\nMMIRESKIN_SHINE=1\nMMIRESKIN_TURN=1\nMMIRESKIN_HINT=5\n"); setter("");
        AbstractWidget se = named(screen, older() ? "skSEAsia" : "skSE"); Class<?> menu = Class.forName("local.mmireskin.Menu"); int kids = ((List<?>) f(AbstractWidget.class, "children").get(screen)).size();
        check("page: the key is Audi's while it is to be seen", head()[1] == 1 && se.isVisible());
        IEngine3D en = (IEngine3D) f(ScreenWidget3D.class, "engine3D").get(null); DisplayControllerWidget dc = screen.getDisplayController();
        Callable<Object> again = () -> { en.exitView(1); current = null; en.enterView(1); Method m = WizardWidget3D.class.getDeclaredMethod("initialize3DEngine"); m.setAccessible(true); m.invoke(wizard); current = screen; return null; };
        se.setVisible(false); onHmi(again); onHmi(() -> { dc.switchToTargetContext(); return null; }); check("page: free: ours, the program is told", until(() -> head()[1] == 4, 1500));
        check("page: no part of Audi's moved, one more of ours before them", until(() -> ((List<?>) f(AbstractWidget.class, "children").get(screen)).size() == kids + 1, 1000));
        hasCar = false; Thread.sleep(700); check("page: it stays closed until the car is there", !key(12, true) && head()[1] == 4); hasCar = true; Thread.sleep(700);
        pad(); Object menus = Class.forName("local.mmireskin.Menu"); Method goTo = ((Class<?>) menus).getDeclaredMethod("focus", int.class); goTo.setAccessible(true); int first = head()[2];
        onHmi(() -> goTo.invoke(null, 1007)); Thread.sleep(700); check("pad: at Navigation it is Audi's", padMode == 9 && !finger(10904, 9, 9) && turned().equals("none"));
        onHmi(() -> goTo.invoke(null, 1003)); Thread.sleep(60); onHmi(() -> goTo.invoke(null, 1004)); Thread.sleep(500); check("pad: Car only passed: it stays Audi's", turned().equals("none"));
        padIs = 0; onHmi(() -> goTo.invoke(null, 1003)); Thread.sleep(900); check("pad: a unit without a pad: left alone", padMode == 9 && turned().equals("none")); onHmi(() -> goTo.invoke(null, 1004)); padIs = 1; Thread.sleep(300); f(Class.forName("local.mmireskin.Turn"), "pause").setInt(null, 2); /* not 5 s here */ onHmi(() -> goTo.invoke(null, 1003));
        check("pad: at Car it is asked for movement, the presets go", until(() -> padMode == 6, 7000) && presetsOn == 0 && turned().equals("0 0 0")); check("pad: a finger comes down, goes right and up, leaves", finger(10904, 120, 80) && turned().equals("0 0 1") && finger(10912, 20, 250) && finger(10912, 5, 0) && turned().equals("25 -6 1") && finger(10905, 0, 0) && turned().equals("25 -6 0"));
        onHmi(() -> goTo.invoke(null, 1004)); check("pad: another entry: Audi's again", padOn(9) && !finger(10904, 9, 9)); onHmi(() -> goTo.invoke(null, 1003)); check("pad: and back", padOn(6));
        onHmi(() -> { for (Object o : (List<?>) f(AbstractWidget.class, "children").get(screen)) if (o.getClass().getSimpleName().equals("Turn")) ((AbstractWidget) o).disconnecting(); padMode = 10; current = null; en.exitView(1); return null; }); Thread.sleep(500); check("pad: the screen goes: the next one's wish stays, and here it is as it was", padMode == 10 && f(ScreenWidget.class, "desiredRecognizerMode").getInt(screen) == 9); padMode = 9; onHmi(again); onHmi(() -> { dc.switchToTargetContext(); return null; }); until(() -> head()[1] == 4, 1500); onHmi(() -> goTo.invoke(null, first)); Thread.sleep(400);
        int was = head()[2]; engineGot.clear(); check("page: opens, with the release of the key", press(12) && at(3, 9001, 8, -1)); check("page: Audi's title and corners are away", seen("title") == 0f && seen("skSWLabelInfo") == 0f && seen("sKSW") == 0f);
        String[] l = file(); check("page: its eight rows", l.length == 10 && l[1].equals("9001 1 Car model\tAs the car is coded") && l[2].equals("9002 1 Colour\tBlue") && l[3].equals("9003 1 Wheels\tAs the car has them") && l[4].equals("9004 1 Reflections and flares\tOn") && l[5].equals("9005 1 Smooth edges\tOff") && l[7].equals("9007 1 3D menu\tOn") && l[8].equals("9008 1 Knob direction\tReversed"));
        check("page: the knob moves it, round as well", turn(1) && at(3, 9002, 8, -1) && turn(-3) && at(3, 9007, 8, -1) && turn(11) && at(3, 9002, 8, -1));
        check("page: the colours, from the one that is set", press(17) && at(3, 9204, 8, 9204) && front().equals("Blue\tIn use\tblue\t"));
        check("page: another is only looked at", turn(1) && at(3, 9205, 8, 9204) && front().equals("Red\tPress to keep it\tred\t") && !Files.exists(tmp.resolve("asked"))); check("page: back: as it was", press(15) && at(3, 9002, 8, -1) && front().equals("Colour\tBlue"));
        setter("sleep 0.5"); press(17); turn(1); check("page: kept: it says so, and waits", press(17) && at(3, 9205, 8, 9204) && front().startsWith("Red\tSaving\t") && turn(1) && press(17) && at(3, 9205, 8, 9204)); check("page: written, and only then back", until(() -> at(3, 9002, 8, -1), 3000) && front().equals("Colour\tRed") && Files.readString(conf).contains("MMIRESKIN_COLOUR=red") && Files.readString(tmp.resolve("asked")).equals("MMIRESKIN_COLOUR red\n"));
        setter(""); turn(-1); press(17); check("page: the cars, ten of them", at(3, 9100, 10, 9100) && front().equals("As the car is coded\tIn use\tauto\tAuto")); turn(-1); check("page: an RS 7", front().equals("RS 7\tPress to keep it\trs7\tRS 7")); press(17); check("page: kept", until(() -> at(3, 9001, 8, -1), 3000) && front().equals("Car model\tRS 7"));
        turn(2); press(17); check("page: the wheels, five of them", at(3, 9300, 5, 9300) && front().equals("As the car has them\tIn use\tauto\t")); turn(-2); check("page: those of an RS 6", at(3, 9303, 5, 9300) && front().equals("RS 6\tPress to keep it\trs6\t")); press(15); check("page: back: the car's own", at(3, 9003, 8, -1) && front().equals("Wheels\tAs the car has them")); press(17); turn(3); press(17); check("page: kept", until(() -> at(3, 9003, 8, -1), 3000) && front().equals("Wheels\tRS 6") && Files.readString(conf).contains("MMIRESKIN_WHEELS=rs6"));
        turn(1); press(17); check("page: the lamps off", until(() -> front().equals("Reflections and flares\tOff"), 3000)); press(17); check("page: and on", until(() -> front().equals("Reflections and flares\tOn"), 3000));
        turn(1); press(17); check("page: smooth edges on", until(() -> front().equals("Smooth edges\tOn, after the next restart of the MMI"), 3000) && Files.readString(conf).contains("MMIRESKIN_SMOOTH=1")); press(17); check("page: and off", until(() -> front().equals("Smooth edges\tOff"), 3000));
        turn(1); boolean look = Class.forName("local.mmireskin.Skin").getDeclaredField("on") != null; press(17); check("page: the lists: says when", look && until(() -> !front().endsWith("Saving"), 3000)); System.out.println("      " + front()); press(17); until(() -> !front().endsWith("Saving"), 3000);
        setter("echo no; exit 1"); turn(-2); press(17); check("page: refused: it says so", until(() -> front().endsWith("\tCould not be saved"), 3000)); turn(1); turn(-1); check("page: and shows what is true", front().equals("Reflections and flares\tOn")); setter("");
        Files.delete(tmp.resolve("asked")); turn(3); press(17); check("page: the 3D menu goes only when asked twice", at(3, 9007, 8, -1) && front().contains("Press again") && !Files.exists(tmp.resolve("asked"))); press(15); check("page: back takes the question away", at(3, 9007, 8, -1) && front().equals("3D menu\tOn")); press(17); turn(1); turn(-1); check("page: turning too", front().equals("3D menu\tOn"));
        check("page: the other keys do nothing, the car's own go through", press(9) && press(11) && press(12) && at(3, 9007, 8, -1) && !key(2, true)); check("page: Audi's ring got nothing of it", !engineGot.contains(10004) && !engineGot.contains(10005));
        check("page: closed", press(10) && head()[1] == 4 && head()[2] == was && seen("title") == 1f && seen("sKSW") == 1f); check("page: the knob is Audi's again", until(() -> { terminal.get3DWizard(); turn(1); Thread.sleep(50); return engineGot.contains(10004); }, 1500));
        /* the other way round: at once, on our page and in the menu; Audi's own menu never */
        press(12); turn(7); press(17); check("page: the knob the other way round", until(() -> front().equals("Knob direction\tNormal: the rings follow your hand"), 3000) && Files.readString(conf).contains("MMIRESKIN_TURN=0")); check("page: at once, here too", turn(1) && at(3, 9007, 8, -1) && turn(-1) && at(3, 9008, 8, -1)); press(10);
        check("knob: the menu's ring goes with the hand", way(1) == 0 && way(-1) == 1);
        /* the stand-in may count either way: seen by itself, a right turn always brings the entry on the left */
        for (boolean c : new boolean[] { false, true, false }) { counts = c; for (int i = 0; i < 4; i++) { Thread.sleep(450); way(1); } Thread.sleep(450); /* four: 1005 is not in Audi's menu and 1012 has another place there, so up to three steps teach nothing */ boolean y = true; for (int i = 0; i < 3; i++) { int f0 = engineAt; way(1); until(() -> engineAt != f0, 500); y &= engineAt == Math.floorMod(f0 - 1, 8); Thread.sleep(450); } check("knob: right brings the one on the left, whichever way the engine counts", y); }
        Files.writeString(conf, Files.readString(conf).replace("TURN=0", "TURN=1")); Thread.sleep(20); check("knob: put back from outside, at once", way(1) == 1 && way(-1) == 0);
        switches.clear(); beating = false; Integer gone = switches.poll(3, TimeUnit.SECONDS); check("knob: Audi's own menu as ever", gone != null && gone != 99 && way(1) == 0 && way(-1) == 1); beating = true; switches.poll(3, TimeUnit.SECONDS); check("knob: ours again", way(1) == 1);
        press(12); setter("sleep 0.4"); turn(3); press(17); onHmi(again); check("page: the menu left meanwhile: closed, nothing hidden", head()[1] != 3 && seen("title") == 1f); Thread.sleep(700); check("page: what comes back late changes nothing", head()[1] == 4 && Files.readString(conf).contains("MMIRESKIN_SHINE=0")); setter("");
        press(12); setter("sleep 0.4"); press(17); press(17); /* the car that is set */ press(12); turn(3); press(17); press(15); turn(-1); Thread.sleep(900); check("page: did not wait for it: shown all the same", at(3, 9003, 8, -1) && file()[4].endsWith("\tOn")); setter("");
        check("pad: our page", head()[1] == 3 && padOn(6) && finger(10904, 1, 1) && finger(10905, 1, 1)); String t0 = turned(); /* open at the wheels' entry */ press(17); check("pad: at the wheels it does nothing, nor do the presets come", head()[2] >= 9300 && padOn(9) && finger(10912, 9, 9) && turned().equals(t0)); press(15); check("pad: back from them", padOn(6)); press(15); check("pad: the page closed", padOn(head()[2] == 1003 ? 6 : 9)); press(12); check("pad: and open", padOn(6)); switches.clear();
        beating = false; Integer s = switches.poll(3, TimeUnit.SECONDS); check("page: the program dies: closed, nothing of Audi's stays hidden", s != null && until(() -> head()[1] != 3, 1000) && seen("title") == 1f && !key(12, true)); check("pad: the program dies: Audi's again", padOn(9)); beating = true; switches.poll(3, TimeUnit.SECONDS);
        se.setVisible(true); f(AbstractWidget.class, "terminal").set(se, terminal); key(12, true); key(12, false); check("page: Audi wants its key back: it gets it", head()[1] == 4); se.setVisible(false); check("page: and ours again", press(12) && head()[1] == 3 && press(15) && head()[1] == 4);
        /* the hint that a colour can be chosen: each line a new start of the car */
        Class<?> pg = Class.forName("local.mmireskin.Page"); Path asked = tmp.resolve("asked"); setter("");
        java.util.function.BiFunction<String, String, Boolean> car = (colour, n) -> { try { onHmi(() -> { en.exitView(1); current = null; return null; }); Files.writeString(conf, "MMIRESKIN_COLOUR=" + colour + "\n" + (n.isEmpty() ? "" : "MMIRESKIN_HINT=" + n + "\n")); Files.deleteIfExists(asked);
            f(menu, "hint").setBoolean(null, false); f(pg, "hint").setInt(null, 0); f(pg, "looks").setInt(null, 0); f(pg, "counted").setBoolean(null, false); onHmi(again); return until(() -> head()[1] == 5, 1200); } catch (Exception e) { throw new RuntimeException(e); } };
        Callable<String> n = () -> { java.util.regex.Matcher w = java.util.regex.Pattern.compile("HINT=(.*)").matcher(Files.readString(conf)); return w.find() ? w.group(1) : ""; };
        check("hint: never chosen a colour: it is there", car.apply("silver", "")); check("hint: not counted at once", !Files.exists(asked)); check("hint: seen for a while: counted", until(() -> n.call().equals("1"), 6000)); Thread.sleep(3600); check("hint: once for a start, and it stays", Files.readString(asked).equals("MMIRESKIN_HINT 1\n") && head()[1] == 5);
        check("hint: the knob goes on turning the menu", way(1) >= 0 && head()[1] == 5); onHmi(again); check("hint: the menu opened again: still there", until(() -> head()[1] == 5, 1500));
        check("hint: BACK takes it away, and is ours only this once", press(15) && head()[1] == 4 && !key(15, true)); onHmi(again); Thread.sleep(500); check("hint: not again before the next start", head()[1] == 4 && n.call().equals("1"));
        check("hint: at the next start it is back", car.apply("silver", "1")); check("hint: BACK at once: counted all the same", press(15) && until(() -> n.call().equals("2"), 3000));
        check("hint: the fifth start: still", car.apply("silver", "4") && until(() -> n.call().equals("5"), 6000)); onHmi(again); check("hint: all through that start", until(() -> head()[1] == 5, 1500)); check("hint: the sixth: no more", !car.apply("silver", "5") && head()[1] == 4);
        check("hint: another colour: never", !car.apply("black", "0") && head()[1] == 4); check("hint: a number nobody wrote: never", !car.apply("silver", "x"));
        check("hint: our page visited, nothing chosen", car.apply("silver", "0") && press(12) && at(3, 9001, 8, -1) && until(() -> n.call().equals("5"), 3000)); check("hint: gone behind it", press(15) && head()[1] == 4); check("hint: and at the next start", !car.apply("silver", "5"));
        car.apply("silver", "0"); Files.writeString(conf, "MMIRESKIN_COLOUR=red\nMMIRESKIN_HINT=5\n"); onHmi(again); Thread.sleep(500); check("hint: a colour from the green menu meanwhile: gone", head()[1] == 4);
        car.apply("silver", "0"); hasCar = false; Thread.sleep(700); check("hint: no car there, so it is not to be seen: BACK is Audi's", !key(15, true)); hasCar = true; Thread.sleep(700); press(15);
        /* the same names everywhere: here, for set.sh and for the program */
        String common = Files.readString(Path.of(System.getProperty("repo"), "card/MmiReskin/unit/common.sh")), scene = Files.readString(Path.of(System.getProperty("repo"), "src/scene.c"));
        for (String[] w : new String[][] { { "CAR_LIST", "CARS=\"" }, { "COLOUR_LIST", "COLOURS=\"" }, { "WHEEL_LIST", "WHEELS=\"" } }) { StringBuilder b = new StringBuilder(); boolean known = true; for (String[] c : (String[][]) f(Class.forName("local.mmireskin.Page"), w[0]).get(null)) { b.append(b.length() == 0 ? "" : " ").append(c[0]); known &= c[0].equals("auto") || scene.contains("\"" + c[0] + "\""); } check("page: " + w[0] + " as set.sh and the program have it", known && common.contains(w[1] + b + "\"")); }
        hasCar = false; Thread.sleep(500); switches.clear();
    }

    /** The main menu as Audi's own SystemScreenFactory builds it, not a copy of ours: is every part where our code looks for it? */
    static void real(String[] a) throws Exception {
        System.setProperty("mmireskin.dark", "15000"); KanziApplication app = setup(a, "while [ ! -f " + a[0] + "/OFFED ]; do sleep 0.2; done");
        /* without its constructor, which only looks for the car's language */
        de.audi.tghu.system.hmi.mibhigh3d.SystemScreenFactory sf = blank(de.audi.tghu.system.hmi.mibhigh3d.SystemScreenFactory.class); sf.refWidgets = new AbstractWidget[7][33];
        Field fonts = f(Class.forName("de.audi.tghu.system.hmi.mibhigh3d.FontFactory"), "fontArrays"); for (int i = 0, z = Array.getLength(fonts.get(null)); i < z; i++) Array.set(fonts.get(null), i, Array.newInstance(fonts.getType().getComponentType().getComponentType(), 3));
        f(sf.getClass(), "colorArrays").set(sf, new int[57][][]);
        for (Class<?> c = sf.getClass(); c != Object.class; c = c.getSuperclass()) for (Field x : c.getDeclaredFields()) if (x.getType() == de.audi.atip.base.IFrameworkAccess.class) { x.setAccessible(true); x.set(sf, AbstractWidget.framework); }
        for (int i = 0; i < 33; i++) sf.refWidgets[0][i] = blank(LabelWidget.class);        /* temperature, clock and the like: shared with other screens */
        screen = (ScreenWidget3D) de.audi.tghu.system.hmi.mibhigh3d.SystemScreenBag1.mainGroupsWizard(sf, 0); DisplayControllerWidget dc = screen.getDisplayController();
        f(AbstractWidget.class, "terminal").set(screen, terminal); f(AbstractWidget.class, "terminal").set(dc, terminal);
        List<Object> todo = new ArrayList<>(List.of(screen)); int parts = 0;
        while (!todo.isEmpty()) { Object o = todo.remove(0); parts++; if (o instanceof WizardWidget3D) wizard = (WizardWidget3D) o; List<?> in = (List<?>) f(AbstractWidget.class, "children").get(o); if (in != null) todo.addAll(in); }
        AbstractButtonWidget[] bs = (AbstractButtonWidget[]) f(WizardWidget3D.class, "buttons").get(wizard); int n = f(WizardWidget3D.class, "buttonCount").getInt(wizard);
        System.out.println("      Audi's menu: " + parts + " parts, " + n + " buttons, label mode " + wizard.getTooltipMode() + ", screen setup " + dc.getTargetContextID());
        for (int i = 0; i < n; i++) f(bs[i].getClass(), "text").set(bs[i], "Entry " + ((ButtonWidget3D) bs[i]).getFunctionID());
        f(AbstractWidget.class, "terminal").set(wizard, terminal); try { f(WizardWidget3D.class, "terminal").set(wizard, terminal); } catch (NoSuchFieldException e) { }
        f(WizardWidget3D.class, "focusedFunction").setInt(wizard, 1009); int mode = wizard.getTooltipMode();
        if (!a[1].equals("real")) { first(a[1], app, dc); return; }
        if (older()) named(screen, "skSEAsia").setVisible(true);      /* as if Audi showed it: page() hides it */
        Field wz = f(terminal.getClass(), "wizard3d"); app.initializeEngine(41, false, blank(NullLogChannel.class)); wz.set(null, app); f(ScreenWidget3D.class, "engine3D").set(null, app); app.registerWizardListener((IEngine3DWizardListener) Engine3DWizardListener.class.getConstructor(int.class, EventDispatcher.class).newInstance(0, AbstractWidget.hmiService.getEventDispatcher()));
        onHmi(() -> { current = screen; dc.switchToTargetContext(); return null; }); check("real: the stock menu first", switched() == 24);
        Integer s = switched(); check("real: dark while ours comes, labels off", s != null && s == 0 && wizard.getTooltipMode() == 3);
        int[] h = head(); String[] l = file(); check("real: its entries are read", h[1] == 1 && h[2] == 1009 && h[5] > 5 && l[1].equals("1003 1 Entry 1003")); System.out.println("      " + String.join(", ", l));
        beating = true; s = switched(); check("real: ours is on", s != null && s == 99 && wizard.getTooltipMode() == 3);
        page();
        onHmi(() -> { current = null; ((IEngine3D) f(ScreenWidget3D.class, "engine3D").get(null)).exitView(1); onScreen = 0; return null; }); check("real: left", head()[1] == 0);
        /* opened again the way the ring itself does it */
        onHmi(() -> { IEngine3D e = (IEngine3D) f(ScreenWidget3D.class, "engine3D").get(null); e.enterView(1); Method m = WizardWidget3D.class.getDeclaredMethod("initialize3DEngine"); m.setAccessible(true); m.invoke(wizard); current = screen; return null; });
        onHmi(() -> { dc.switchToTargetContext(); return null; }); s = switched(); check("real: opened again, ours at once", s != null && s == 99 && (head()[1] | 5) == 5);
        beating = false; s = switched(); check("real: the program dies, dark while it is started again", s != null && s == 0 && wizard.getTooltipMode() == 3);
        beating = true; s = switched(); check("real: it is back", s != null && s == 99);
        beating = false; s = switched(); check("real: dark again", s != null && s == 0); Files.writeString(tmp.resolve("OFFED"), "1");      /* only now: menu.sh ending first means stock at once */ s = switched(); check("real: turned off, all as Audi had it", s != null && s == 24 && wizard.getTooltipMode() == mode && dc.getTargetContextID() == 24);
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad == 0 ? 0 : 1);
    }

    static volatile int red, white; static volatile boolean barsSeen = true;
    static Object choice(java.util.function.IntSupplier v) throws Exception { return stand(de.audi.atip.hmi.modelaccess.ChoiceModelGUI.class, (p, m, x) -> m.getName().equals("getValue") ? (Object) v.getAsInt() : nothing(m)); }
    static AbstractWidget named(Object in, String name) throws Exception { List<Object> todo = new ArrayList<>(List.of(in)); while (!todo.isEmpty()) { Object o = todo.remove(0); if (name.equals(f(AbstractWidget.class, "widgetName").get(o))) return (AbstractWidget) o; List<?> c = (List<?>) f(AbstractWidget.class, "children").get(o); if (c != null) todo.addAll(c); } throw new IllegalStateException(name); }

    /** Audi drive select, as Audi's own CarScreenFactory builds it: ours only while the program is there with its car; the mode that is set and the car's height are told; and everything back. */
    static void modes(String[] a) throws Exception {
        System.setProperty("mmireskin.dark", "15000"); KanziApplication app = setup(a, "sleep 60");
        de.audi.tghu.car.hmi.mibhigh3d.CarScreenFactory cf = blank(de.audi.tghu.car.hmi.mibhigh3d.CarScreenFactory.class); cf.refWidgets = new AbstractWidget[7][60];
        Field fonts = f(Class.forName("de.audi.tghu.car.hmi.mibhigh3d.FontFactory"), "fontArrays"); for (int i = 0, z = Array.getLength(fonts.get(null)); i < z; i++) Array.set(fonts.get(null), i, Array.newInstance(fonts.getType().getComponentType().getComponentType(), 3));
        f(cf.getClass(), "colorArrays").set(cf, new int[80][][]); for (Class<?> c = cf.getClass(); c != Object.class; c = c.getSuperclass()) for (Field x : c.getDeclaredFields()) if (x.getType() == de.audi.atip.base.IFrameworkAccess.class) { x.setAccessible(true); x.set(cf, AbstractWidget.framework); }
        for (int i = 0; i < 60; i++) cf.refWidgets[0][i] = blank(LabelWidget.class);
        screen = (ScreenWidget3D) de.audi.tghu.car.hmi.mibhigh3d.CarScreenBag9.charismaMain3D(cf, 0); DisplayControllerWidget dc = screen.getDisplayController(); wizard = (WizardWidget3D) named(screen, "wizard"); check("modes: Audi's page has the number we look for", screen.getID() == 60138 && dc.getTargetContextID() == 24);
        for (Object o : new Object[] { screen, dc, wizard }) f(AbstractWidget.class, "terminal").set(o, terminal);
        AbstractWidget lift = named(screen, "charismaLiftModeWidgetD4"), now = named(screen, "airsuspensionBarsRedFields"), goal = named(screen, "airsuspensionBarsWhiteFrames"); f(AbstractWidget.class, "model").set(now, choice(() -> red)); f(AbstractWidget.class, "model").set(goal, choice(() -> white)); lift.setVisible(false);
        AbstractButtonWidget[] bs = (AbstractButtonWidget[]) f(WizardWidget3D.class, "buttons").get(wizard); int n = f(WizardWidget3D.class, "buttonCount").getInt(wizard); int[] ids = new int[n], st = new int[n]; String[] names = new String[n]; for (int i = 0; i < n; i++) { ids[i] = ((ButtonWidget3D) bs[i]).getFunctionID(); names[i] = "Mode " + ids[i]; st[i] = i == 2 ? 615 & ~4 : 615; f(bs[i].getClass(), "text").set(bs[i], names[i]); }
        System.arraycopy(ids, 0, IDS, 0, 7); wizard.setTooltipMode(2); Field sel = f(WizardWidget3D.class, "selectedPosition"), pics = f(AbstractWidget.class, "bitmapIndices"); sel.setInt(wizard, 4); int[] before = ((int[]) pics.get(wizard)).clone(); red = 3; white = 0;
        app.initializeEngine(41, false, blank(NullLogChannel.class)); Field wz = f(terminal.getClass(), "wizard3d"); wz.set(null, app); f(ScreenWidget3D.class, "engine3D").set(null, app); app.registerWizardListener((IEngine3DWizardListener) Engine3DWizardListener.class.getConstructor(int.class, EventDispatcher.class).newInstance(0, AbstractWidget.hmiService.getEventDispatcher()));
        check("modes: we listen", until(() -> wz.get(null) != app && f(ScreenWidget3D.class, "engine3D").get(null) != app, 2000));
        Callable<Object> open = () -> { current = null; IEngine3D e = (IEngine3D) f(ScreenWidget3D.class, "engine3D").get(null); e.startViewInitialization(); e.enterView(60138); terminal.get3DWizard().initializeWizard(true, ids, st, names, ids[engineAt]); e.finishViewInitialization(-1); current = screen; return null; }, paint = () -> { dc.switchToTargetContext(); return null; };
        java.util.function.Predicate<Integer> stock = s -> { try { return s != null && s == 24 && wizard.getTooltipMode() == 2 && Arrays.equals(before, (int[]) pics.get(wizard)) && f(AbstractWidget.class, "opacity").getFloat(lift) == 1f; } catch (Exception e) { throw new RuntimeException(e); } };
        engineAt = 4; onHmi(open); onHmi(paint); check("modes: no program: Audi's own, never dark", stock.test(switched())); close(60138);
        beating = true; Thread.sleep(700); onHmi(open); onHmi(paint); check("modes: a program without its car: Audi's own", stock.test(switched())); Thread.sleep(300); check("modes: and nothing else", switches.isEmpty());
        hasCar = true; Integer s = switched(); check("modes: the car is there: ours, on the open page", s != null && s == 99 && wizard.getTooltipMode() == 3 && ((int[]) pics.get(wizard))[7] == 8047 && f(AbstractWidget.class, "opacity").getFloat(lift) == 0f);
        int[] h = head(); String[] l = file(); check("modes: seven of them, the one that is set, the car's height", until(() -> head()[6] == 60138010 && head()[8] == 3, 1000) && h[1] == 1 && h[2] == 60138010 && h[5] == 7 && head()[7] == 0 && l[1].equals("60138002 1 Mode 60138002") && l[3].equals("60138006 0 Mode 60138006")); System.out.println("      " + String.join(", ", l));
        pad(); check("pad: in drive select", padOn(6) && finger(10904, 1, 1) && finger(10912, 7, 3) && turned().equals("7 3 1"));
        onHmi(() -> { terminal.get3DWizard().keyTurned(0, 1, 1); return null; }); check("modes: the knob is followed, the mode that is set stays", until(() -> head()[2] == ids[5], 1000) && head()[6] == ids[4]);
        onHmi(() -> { sel.setInt(wizard, 5); return null; }); check("modes: pressed and taken by the car: told", until(() -> head()[6] == ids[5], 1000));
        red = 4; white = 5; check("modes: the car rises", until(() -> head()[7] == 3 && head()[8] == 4, 1000)); red = 5; white = 5; check("modes: the last step", until(() -> head()[7] == 3 && head()[8] == 5, 1000)); white = 0; check("modes: it is up", until(() -> head()[7] == 0 && head()[8] == 5, 1000)); red = 5; white = 2; check("modes: it goes down", until(() -> head()[7] == 2, 1000)); red = 2; white = 0;
        onHmi(() -> { now.setVisible(false); goal.setVisible(false); lift.setVisible(true); ((de.audi.tghu.hmi.view.d4.CharismaLiftModeWidgetD4) lift).setLiftMode(3); return null; }); check("modes: a car without levels, only arrows", until(() -> head()[7] == 3 && head()[8] == 0, 1000));
        close(60138); check("modes: closed", head()[1] == 0); check("pad: drive select is left: given back", until(() -> turned().equals("7 3 0"), 1500)); switches.clear(); onHmi(open); onHmi(paint); s = switched(); check("modes: opened again: ours at once", s != null && s == 99); check("modes: Audi's was never on the screen", switches.isEmpty());
        hasCar = false; beating = false; check("modes: the program dies: all as Audi had it, not dark", stock.test(switched())); Thread.sleep(500); check("modes: and it stays so", switches.isEmpty());
        beating = hasCar = true; s = switched(); check("modes: it is back", s != null && s == 99 && ((int[]) pics.get(wizard))[7] == 8047); close(60138);
        String log = Files.readString(tmp.resolve("r.java.log")); String said = log.substring(log.indexOf("listening to the menu")); check("modes: no complaint", !said.contains("Exception") && !said.contains("could not") && !said.contains("stopped"));      /* before that: this stand-in has no graphics and no coding */
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad == 0 ? 0 : 1);
    }

    static void run(String[] a) throws Exception {
        KanziApplication app = setup(a, ":"); DisplayControllerWidget dc = screen.getDisplayController(); LogChannel no = blank(NullLogChannel.class); EventDispatcher ed = AbstractWidget.hmiService.getEventDispatcher();
        run(app, dc, no, ed);
    }

    /* ---------- what the real car does: told through Audi's own dispatcher ---------- */
    static volatile org.osgi.framework.BundleContext bundle;
    static final Map<String, Object> services = new ConcurrentHashMap<>();
    static final Map<String, int[]> askedFor = new ConcurrentHashMap<>();
    static String lights() throws Exception { byte[] b = Files.readAllBytes(tmp.resolve("r.lights")); if (b.length != 48) return "size " + b.length; String[] w = new String(b, StandardCharsets.ISO_8859_1).replace("\0", "").split(" "); return w.length == 6 && w[0].equals("LR1") && w[4].equals("END") && w[5].equals(w[1] + "\n") ? w[2] + " " + w[3] : "torn"; }
    static void lights(String what, String want) throws Exception { boolean ok = until(() -> Files.exists(tmp.resolve("r.lights")) && lights().equals(want), 6000); check(what + (ok ? "" : ": want " + want + ", got " + lights()), ok); }
    static <T> Object service(Class<T> c, de.esolutions.fw.dsi.base.AbstractDispatcher d) { return stand(c, (p, m, v) -> { if (m.getName().equals("setNotification") && v.length == 2) { askedFor.put(c.getName(), (int[]) v[0]); for (int i : (int[]) v[0]) d.addUnconfirmedNotificationListener(i, (org.dsi.ifc.base.DSIListener) v[1]); return null; } return m.getName().equals("equals") ? (Object) (p == v[0]) : m.getName().equals("hashCode") ? (Object) System.identityHashCode(p) : nothing(m); }); }
    static org.dsi.ifc.carvehiclestates.DynamicVehicleInfoMidFrequent mid(boolean day, boolean low, boolean high, int blink, boolean brake, int gear) { org.dsi.ifc.carvehiclestates.DynamicVehicleInfoMidFrequent m = new org.dsi.ifc.carvehiclestates.DynamicVehicleInfoMidFrequent(); m.daytimeRunningLightIsActive = day; m.lowBeamHeadlightIsActive = low; m.highBeamHeadlightIsActive = high; m.blinkingState = blink; m.driverIsBraking = brake; m.automaticGearShiftTransMode = gear; return m; }
    static org.dsi.ifc.carvehiclestates.DynamicVehicleInfoHighFrequent speed(int state, float v, int unit) { org.dsi.ifc.carvehiclestates.DynamicVehicleInfoHighFrequent h = new org.dsi.ifc.carvehiclestates.DynamicVehicleInfoHighFrequent(); h.vehicleSpeed = new org.dsi.ifc.global.CarBCSpeed(state, v, unit); return h; }
    static void car(String[] a) throws Exception {
        KanziApplication app = setup(a, "sleep 30"); app.initializeEngine(41, false, blank(NullLogChannel.class)); hasCar = true; beating = true; int first = 128 | 1;       /* as the other processor marks the answer to a new listener */
        de.esolutions.fw.dsi.carvehiclestates.DSICarVehicleStatesDispatcher d = new de.esolutions.fw.dsi.carvehiclestates.DSICarVehicleStatesDispatcher(0); de.esolutions.fw.dsi.generalvehiclestates.DSIGeneralVehicleStatesDispatcher g = new de.esolutions.fw.dsi.generalvehiclestates.DSIGeneralVehicleStatesDispatcher(0);
        String car = org.dsi.ifc.carvehiclestates.DSICarVehicleStates.class.getName(), more = org.dsi.ifc.generalvehiclestates.DSIGeneralVehicleStates.class.getName(); Map<String, org.osgi.framework.ServiceReference> refs = new HashMap<>(); for (String n : new String[] { car, more }) refs.put(n, stand(org.osgi.framework.ServiceReference.class, (p, m, v) -> m.getName().equals("toString") ? n : nothing(m)));
        final int[] held = { 0 }; org.osgi.framework.BundleContext bc = stand(org.osgi.framework.BundleContext.class, (p, m, v) -> { switch (m.getName()) { case "getServiceReference": return services.containsKey(v[0]) ? refs.get(v[0]) : null; case "getService": held[0]++; return services.get(v[0].toString()); case "ungetService": held[0]--; return true; default: return nothing(m); } });
        check("before Audi's services are there: nothing known", until(() -> Files.exists(tmp.resolve("r.java.log")) && said("the program is there"), 5000)); Thread.sleep(300); check("and no context yet: no fault", !said("cannot be read")); bundle = bc; lights("nothing told yet", "-1 -1");
        services.put(car, service(org.dsi.ifc.carvehiclestates.DSICarVehicleStates.class, d)); services.put(more, service(org.dsi.ifc.generalvehiclestates.DSIGeneralVehicleStates.class, g));
        check("asked for once they are there, and only for what is used", until(() -> askedFor.size() == 2, 9000) && Arrays.equals(askedFor.get(car), new int[] { 13, 14, 15 }) && Arrays.equals(askedFor.get(more), new int[] { 5, 16, 20, 22 }));
        d.updateDynamicVehicleInfoMidFrequent(mid(false, false, false, 0, false, 1), first); d.updateDynamicVehicleInfoHighFrequent(speed(1, 0, 0), first); lights("it stands, and no light was ever on: lights not known", "-1 0");
        g.updateReverseGear(true, first); lights("none of the lights told, but the reverse gear", "4224 0"); g.updateReverseGear(false, 1); lights("and not", "-1 0"); g.updateDimmedHeadlight(false, first); g.updateDisplayDayNightDesign(true, first); lights("the buttons are lit, the low beam's own word is a bare off: low beam", "2 0"); g.updateDisplayDayNightDesign(false, 2); lights("marked as not valid", "2 0"); g.updateDisplayDayNightDesign(false, 1); lights("the buttons go dark: the strip", "1 0");
        g.updateReverseGear(true, 1); lights("the reverse gear", "129 0"); g.updateDimmedHeadlight(true, 1); lights("and the low beam", "130 0"); g.updateReverseGear(false, 1); lights("the low beam alone", "2 0"); g.updateDimmedHeadlight(false, 2); lights("marked as not valid", "2 0"); g.updateDimmedHeadlight(false, 1); lights("off: the strip", "1 0"); g.updateDisplayDayNightDesign(true, 1); Thread.sleep(300); lights("the low beam's own word was heard: the buttons do not count any more", "1 0");
        d.updateDynamicVehicleInfoMidFrequent(mid(true, false, false, 0, false, 1), 1); lights("daytime light", "1 0"); d.updateDynamicVehicleInfoMidFrequent(mid(false, false, false, 0, false, 1), 1); lights("off: now it is known to be off", "0 0");
        d.updateDynamicVehicleInfoMidFrequent(mid(false, true, true, 0, true, 4), 1); lights("low and high beam, brake", "70 0"); d.updateDynamicVehicleInfoMidFrequent(mid(true, false, false, 1, false, 4), 1); lights("left", "9 0"); d.updateDynamicVehicleInfoMidFrequent(mid(true, false, false, 2, false, 4), 1); lights("right", "17 0"); d.updateDynamicVehicleInfoMidFrequent(mid(true, false, false, 3, false, 4), 1); lights("hazards", "25 0");
        d.updateDynamicVehicleInfoMidFrequent(mid(true, false, false, 0, false, 2), 1); lights("lever in R", "129 0"); d.updateDynamicVehicleInfoMidFrequent(mid(true, false, false, 0, false, 4), 2); lights("marked as not valid: not followed", "129 0"); d.updateDynamicVehicleInfoMidFrequent(mid(true, false, false, 0, false, 4), 1); lights("out of R", "1 0");
        float[][] v = { { 1, 4, 0, 1 }, { 1, 12, 0, 2 }, { 1, 49, 0, 5 }, { 1, 50, 0, 6 }, { 1, 210, 0, 6 }, { 1, 20, 1, 4 }, { 1, .4f, 0, 0 }, { 0, 90, 0, -1 } }; for (float[] s : v) { d.updateDynamicVehicleInfoHighFrequent(speed((int) s[0], s[1], (int) s[2]), 1); lights("moves, step " + (int) s[3], "1 " + (int) s[3]); }
        g.updateVehicleStandstill(true, first); lights("no speed: it stands, says the other service", "1 0"); g.updateVehicleStandstill(false, 1); lights("or moves", "1 2"); g.updateReverseGear(true, 1); lights("and backwards", "129 2"); g.updateReverseGear(false, 1); lights("and not", "1 2");
        for (int i = 0; i < 3000; i++) { d.updateDynamicVehicleInfoMidFrequent(mid(true, i % 2 == 0, false, i % 4, false, 4), 1); d.updateDynamicVehicleInfoHighFrequent(speed(1, i % 90, 0), 1); } d.updateDynamicVehicleInfoMidFrequent(mid(true, true, false, 0, false, 4), 1); d.updateDynamicVehicleInfoHighFrequent(speed(1, 0, 0), 1); lights("a flood of messages: the last one counts", "3 0");
        d.clearNotificationListeners(); services.remove(car); g.updateVehicleStandstill(true, 1); lights("the service goes: only the other one's word is left", "1 0"); askedFor.clear(); services.put(car, service(org.dsi.ifc.carvehiclestates.DSICarVehicleStates.class, d)); check("it comes again: asked anew", until(() -> askedFor.containsKey(car), 9000)); d.updateDynamicVehicleInfoMidFrequent(mid(false, true, false, 0, false, 4), first); lights("and followed", "2 0"); Thread.sleep(4000); check("each service is held once", held[0] == 2);
        String log = Files.readString(tmp.resolve("r.java.log")); check("the log says what was seen, and never how fast", log.contains("on for the first time: daytime light") && log.contains("signal on") && log.contains("low beam, by the other service: on") && log.contains("the buttons are lit: night") && log.contains("the buttons are not lit: day") && log.contains("the car tells whether it moves") && !log.contains("km") && !log.contains("210") && !log.contains("stopped")); check("and not too much of it", log.split("\n").length < 60);
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad == 0 ? 0 : 1);
    }

    /** The unit's coding: an S7 in one of the runs, none in the others. */
    static final Map<String, Byte> coding = new HashMap<>();
    static Object sysapp() { return stand(de.audi.atip.sysapp.ISysApp.class, (p, m, v) -> m.getName().equals("getDiagnosisCOD") ? stand(de.audi.atip.sysapp.carcoding.Coding.class, (q, n, w) -> coding.containsKey(n.getName()) ? coding.get(n.getName()) : nothing(n)) : nothing(m)); }

    /** The unit's own keeper of the drive mode, and what it says of its display. */
    static final de.audi.atip.hmi.model.ChoiceModel drive = new de.audi.atip.hmi.model.ChoiceModel(60124);
    static volatile String display = "HMI_STANDBY";
    interface Named { String getCurrentPowerStateName(int n); }     /* only the unit's class has it, not its interface */
    static void drives(int v) throws Exception { f(drive.getClass(), "value").setInt(drive, v); }
    static boolean mode(int id) throws Exception { return until(() -> head()[6] == id, 1500); }

    static KanziApplication setup(String[] a, String script) throws Exception {
        final Object pw = java.lang.reflect.Proxy.newProxyInstance(MenuCheck.class.getClassLoader(), new Class<?>[] { de.audi.atip.power.IPowerManager.class, Named.class }, (p, m, v) -> m.getName().equals("getCurrentPowerStateName") && v[0].equals(0) ? display : nothing(m));
        if (a.length > 1 && a[1].equals("comes")) { coding.put("getCarClass", (byte) 5); coding.put("getCarGeneration", (byte) 7); coding.put("getCarDerivate", (byte) 3); coding.put("getCarDerivateSupplement", (byte) 5); }
        tmp = Path.of(a[0]); Files.writeString(Path.of(tmp + ".conf"), "MMIRESKIN_TURN=1\nMMIRESKIN_HINT=5\n");       /* right is the next one here; the other way: page() */
        ServerSocket ss = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
        System.setProperty("platform", "WIN32"); System.setProperty("tcpPort", "" + ss.getLocalPort());
        System.setProperty("mmireskin.tmp", tmp + "/r"); System.setProperty("mmireskin.dir", tmp.toString()); 
        Files.writeString(tmp.resolve("ON"), "1\n"); Files.writeString(tmp.resolve("menu.sh"), "echo \"started $*\" > " + tmp + "/started\n" + script + "\n");
        Thread t = new Thread(() -> engine(ss)); t.setDaemon(true); t.start();
        Thread b = new Thread(() -> { for (;;) try { if (beating) try (java.nio.channels.FileChannel c = java.nio.channels.FileChannel.open(tmp.resolve("r.alive"), StandardOpenOption.CREATE, StandardOpenOption.WRITE)) { c.write(java.nio.ByteBuffer.wrap((++beat + (hasCar ? "c\n" : " \n")).getBytes()), 0); } Thread.sleep(100); } catch (Exception e) { } }); b.setDaemon(true); b.start();
        LogChannel no = blank(NullLogChannel.class);
        IDisplayManager dm = stand(IDisplayManager.class, (p, m, v) -> { if (m.getName().equals("switchContext") && onScreen != (Integer) v[0]) { onScreen = (Integer) v[0]; switches.add(onScreen); } return m.getName().equals("getCurrentContextID") ? (Object) onScreen : nothing(m); });
        IRootWindow root = stand(IRootWindow.class, (p, m, v) -> m.getName().equals("getCurrentScreen") ? current : nothing(m));
        EventDispatcher ed = stand(EventDispatcher.class, (p, m, v) -> {
            if (m.getName().equals("postEvent")) { if (v[0] instanceof RunnableEvent) hmi.submit(((RunnableEvent) v[0]).getRunnable()); else if (v[0] instanceof Engine3DCallbackEvent) { Engine3DCallbackEvent e = (Engine3DCallbackEvent) v[0]; answers.add(new int[] { e.getCallbackFunction(), e.getParam1(), e.getParam2() }); } }
            return nothing(m); });
        AbstractWidget.framework = stand(de.audi.atip.base.IFrameworkAccess.class, (p, m, v) -> m.getName().equals("getBundleCxt") ? bundle : m.getName().equals("getLogChannel") ? no : m.getName().equals("getSysApp") && !coding.isEmpty() ? sysapp() : m.getName().equals("getPowerMgr") ? pw : m.getName().equals("getMonotonicTime") ? (Object) (System.nanoTime() / 1000000L) : nothing(m));
        AbstractWidget.hmiService = stand(HMIService.class, (p, m, v) -> { switch (m.getName()) { case "getRootWindow": return root; case "getEventDispatcher": return ed; case "getDisplayManager": return dm; case "getModel": return v.length == 1 && v[0].equals(60124) ? drive : v.length == 1 && v[0].equals(281) ? padThere : v.length == 1 && v[0].equals(282) ? presets : null; default: return nothing(m); } });
        f(DisplayControllerWidget.class, "logDisplay").set(null, no);
        terminal = blank(HMITerminalImplMIBHigh3D.class); f(terminal.getClass(), "rootWindow").set(terminal, root);
        screen = blank(ScreenWidget3D.class); wizard = blank(WizardWidget3D.class); DisplayControllerWidget dc = blank(DisplayControllerWidget.class);
        f(DisplayControllerWidget.class, "staticContext").setInt(dc, 24); f(AbstractWidget.class, "terminal").set(dc, terminal); f(AbstractWidget.class, "terminal").set(screen, terminal);
        f(ScreenWidget.class, "displayController").set(screen, dc); f(AbstractWidget.class, "children").set(screen, new ArrayList<Object>(List.of(frame(), dc))); wizard.setTooltipMode(1);

        KanziApplication app = new KanziApplication(); f(terminal.getClass(), "engine3d").set(null, app); return app;
    }

    static void run(KanziApplication app, DisplayControllerWidget dc, LogChannel no, EventDispatcher ed) throws Exception {
        check("nothing is started before the menu connects to its engine", Thread.getAllStackTraces().keySet().stream().noneMatch(x -> x.getName().equals("MmiReskin")));
        app.initializeEngine(41, false, no);
        check("started by the menu's own class", until(() -> Thread.getAllStackTraces().keySet().stream().anyMatch(x -> x.getName().equals("MmiReskin")), 2000));
        /* the menu makes the ring's engine before it gives it a listener: we may not step in between */
        Field wz = f(terminal.getClass(), "wizard3d"); wz.set(null, app); f(ScreenWidget3D.class, "engine3D").set(null, app); Thread.sleep(700);
        check("waits for the menu's own listener", wz.get(null) == app);
        Constructor<?> k = Engine3DWizardListener.class.getConstructor(int.class, EventDispatcher.class);
        app.registerWizardListener((IEngine3DWizardListener) k.newInstance(0, ed));
        check("then stands in for the engine", until(() -> wz.get(null) != app && f(ScreenWidget3D.class, "engine3D").get(null) != app, 1000));
        check("the program is started once", until(() -> Files.exists(tmp.resolve("started")), 2000)); Thread.sleep(200);
        check("no coding: no car is told", Files.readString(tmp.resolve("started")).equals("started \n"));

        open(1); check("program not there: stock screen", switched() == 24 && dc.getTargetContextID() == 24 && wizard.getTooltipMode() == 1);
        close(1); program(true);
        engineAt = 0; open(1); check("program there: our screen, stock labels off", switched() == 99 && wizard.getTooltipMode() == 3);
        String[] l = file(); int[] h = head(); check("the drive mode: not known yet, the display was never on: nothing is held back", h[6] == 0 && h[1] == 1);
        drives(2); Thread.sleep(700); check("a first word may be a guess: it is not taken at once", head()[6] == 0); drives(5); display = "HMI_ON";
        check("entries are told, the hidden one not", h[1] == 1 && h[2] == 1003 && h[5] == 8 && l.length == 10 && l[1].equals("1003 1 Automobilis") && l[4].equals("1012 0 Android Auto") && l[8].equals("1010 1 Garsas ąčę"));
        answers.clear(); int seq = head()[0]; long t0 = System.nanoTime();
        int turns = 200, at = 0, lost = 0; Random r = new Random(4);
        for (int i = 1; i <= turns; i++) { int d = r.nextInt(3) == 0 ? -1 : 1, c = 1 + r.nextInt(4), s = i; at = Math.floorMod(at + d * c, 8); onHmi(() -> { terminal.get3DWizard().keyTurned(d > 0 ? 0 : 1, c, s); return null; }); int[] q = answers.poll(2, TimeUnit.SECONDS); int want = IDS[at];
            if (q == null || q[0] != 20000 || q[1] != want || q[2] != i || head()[2] != want) lost++; }
        System.out.printf("      200 turns in %.0f ms%n", (System.nanoTime() - t0) / 1e6);
        check("200 fast turns: the menu gets every answer, the file follows", lost == 0 && head()[0] > seq);
        onHmi(() -> { terminal.get3DWizard().keyPressed(); return null; }); int[] q = answers.poll(2, TimeUnit.SECONDS); check("pressed", q != null && q[0] == 20001 && head()[3] == 1);
        onHmi(() -> { terminal.get3DWizard().keyReleased(); return null; }); q = answers.poll(2, TimeUnit.SECONDS); check("released", q != null && q[0] == 20002 && head()[3] == 0);
        close(1); check("closed", head()[1] == 0);
        /* Audi's engine fails while the menu closes: nobody calls exitView then, and the program must stop all the same. */
        open(1); check("open again", until(() -> head()[1] == 1, 1500)); { Constructor<?> ec = Class.forName("local.mmireskin.Engine").getDeclaredConstructor(IEngine3D.class); ec.setAccessible(true);
            IEngine3D bad3d = stand(IEngine3D.class, (p, m, v) -> { if (m.getName().equals("stopRendering")) throw blank(Engine3DException.class); return nothing(m); }); boolean thrown = false; try { ((IEngine3D) ec.newInstance(bad3d)).stopRendering(); } catch (Engine3DException e) { thrown = true; }
            check("the engine fails while it closes: ours stops, Audi hears of it", thrown && head()[1] == 0); } close(1); switches.clear();
        int n = head()[0]; dc.setStaticContext(24); open(60000); check("another 3D screen is left alone", switched() == 24 && head()[0] == n && head()[1] == 0); close(60000);

        engineAt = 0; open(1); check("opened again", switched() == 99);
        t0 = System.nanoTime(); program(false); Integer sw = switched(); double ms = (System.nanoTime() - t0) / 1e6;
        System.out.printf("      program dead, stock menu back after %.0f ms%n", ms);
        check("the program dies with the menu open: the stock menu comes back", sw != null && sw == 24 && wizard.getTooltipMode() == 1 && ms > 700 && ms < 1800);
        answers.clear(); onHmi(() -> { terminal.get3DWizard().keyTurned(0, 1, 999); return null; }); q = answers.poll(2, TimeUnit.SECONDS); check("and the knob still works", q != null && q[1] == IDS[7]);
        close(1); program(true); open(1); check("it lives again: ours at the next opening", switched() == 99);
        t0 = System.nanoTime(); beating = false; Thread.sleep(150); Files.deleteIfExists(tmp.resolve("r.alive")); sw = switched(); ms = (System.nanoTime() - t0) / 1e6;
        System.out.printf("      program ended, stock menu back after %.0f ms%n", ms);
        check("the program ends by itself: the stock menu comes back sooner", sw != null && sw == 24 && ms < 700); close(1);
        program(true); paintsAtOnce = true; open(1); Integer s1 = switched(), s2 = switched(); check("drawn before we could switch: put right a moment later", s1 != null && s2 != null && s1 == 24 && s2 == 99 || s1 != null && s1 == 99); close(1); paintsAtOnce = false;
        switches.clear(); onHmi(() -> { IEngine3D e = (IEngine3D) f(ScreenWidget3D.class, "engine3D").get(null); e.enterView(1); int[] st = new int[9]; Arrays.fill(st, 615); terminal.get3DWizard().initializeWizard(true, IDS, st, NAMES, IDS[engineAt]); e.exitView(1); current = null; return null; }); Thread.sleep(500); check("left again at once: nothing is switched", switches.isEmpty());
        open(1);
        Method on = Class.forName("local.mmireskin.Menu").getDeclaredMethod("behind", int.class); on.setAccessible(true); on.invoke(null, 0); check("no station: the open menu stays", head()[1] == 1);
        close(1);
        on.invoke(null, 10017); check("a playing station: the file says so", head()[1] == 2); on.invoke(null, 0); check("and when it is over", head()[1] == 0);
        on.invoke(null, 10017); open(1); on.invoke(null, 0); check("from a station to the menu", head()[1] == 1); close(1);
        /* the interface's thread stands still: said while it lasts, and after it */
        check("no word of a hang before there is one", !said("does not answer"));
        on.invoke(null, 10010); hmi.submit(() -> { Thread.sleep(4500); return null; }); check("the interface hangs: said while it does", until(() -> said("the interface does not answer, for 3 s now, on: a list, 10010"), 4200));
        check("and for how long, after it", until(() -> { java.util.regex.Matcher w = java.util.regex.Pattern.compile("the interface stood still: .* (\\d+) ms, on: a list, 10010").matcher(Files.readString(tmp.resolve("r.java.log"))); return w.find() && Integer.parseInt(w.group(1)) >= 4000; }, 3000)); on.invoke(null, 0);
        /* the car's own menu shows the drive mode that is set */
        open(1); check("the drive mode, after it stayed for a while", until(() -> head()[6] == 60138012, 8000)); drives(1); check("changed while one looks: at once", mode(60138004)); drives(-1); check("none", mode(-1)); drives(3); check("comfort", mode(60138008));
        for (String s : new String[] { "HMI_ON_BLACKSCREEN", "HMI_ON_NO_DISPLAY", "HMI_STANDBY", "HMI_ON_MUTE_BLACKSCREEN" }) { display = s; check(s + ": nothing is drawn", until(() -> head()[1] == 0, 1500)); display = "HMI_ON"; check("and again when it is on", until(() -> head()[1] == 1 && head()[2] == IDS[engineAt], 1500)); }
        display = "HMI_ON_MUTE"; Thread.sleep(400); check("only quiet: goes on", head()[1] == 1); display = "HMI_ON"; close(1);
        on.invoke(null, 10017); display = "HMI_ON_BLACKSCREEN"; check("dark behind a list", until(() -> head()[1] == 0, 1500)); on.invoke(null, 0); on.invoke(null, 10010); check("another list meanwhile: still dark", head()[1] == 0); display = "HMI_ON"; check("then that one", until(() -> head()[1] == 2 && head()[2] == 10010 && head()[6] == -1, 1500)); on.invoke(null, 0);
        Files.delete(tmp.resolve("r.menu")); Files.createDirectory(tmp.resolve("r.menu")); open(1); check("no file to write: the menu goes on", switched() != null); close(1);
        check("the engine got every kind of call", engineGot.containsAll(List.of(1, 3, 4, 5, 7, 14, 10000, 10004, 10005, 10007)));
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad == 0 ? 0 : 1);
    }
}
