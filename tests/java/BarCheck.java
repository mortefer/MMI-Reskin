import de.audi.tghu.hmi.view.*;
import fi.hybrid.hwg.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;

/**
 * The bar with the clock and drive select's picture of the car's height: Audi's own classes, made by Audi's factories, before us and with us.
 *   BarCheck <the unit's images folder> <Audi's fonts> <our skin folder> <out>
 */
public final class BarCheck {
    static AbstractWidget bar;
    static void check(String what, boolean ok) { SkinCheck.check(what, ok); }
    static Field f(Class<?> c, String n) throws Exception { return SkinCheck.f(c, n); }
    static void value(String cell, int n) throws Exception { AbstractWidget w = SkinCheck.find(bar, cell); w.getClass().getMethod("setValue", int.class).invoke(w, n); w.setCompositesDirty(true); }
    /** As a screen's StatusBarStub does it. */
    static void connect(ScreenWidget s) throws Exception { SkinCheck.connect(s); SkinCheck.terminal.getWidgetRegistry().registerWidget(bar, 2, -1, s); }
    static Font clock() throws Exception { return ((Font[]) f(AbstractWidget.class, "fonts").get(bar))[0]; }
    static void paint() throws Exception {
        for (Object o : new Object[] { "clockAvailable", "phoneAvailable" }) f(bar.getClass(), (String) o).setBoolean(bar, true); f(bar.getClass(), "isRearSeatUnit").setBoolean(bar, false);
        bar.managePaint(SkinCheck.terminal.getRedrawContext()); Composite c = ((Composite[]) f(AbstractWidget.class, "composites").get(bar))[0]; c.setPosition(0, 431); SkinCheck.root.addDrawable(c, 0); }
    /** Ours, or the empty one. */
    static boolean known(String x, String ours) { return x.startsWith(ours) || x.endsWith("/default.png") || x.endsWith("/8047.png"); }
    static boolean bright(BufferedImage i, int x0, int y0, int x1, int y1, int n) { for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) if ((i.getRGB(x, y) >> 8 & 255) > n) return true; return false; }
    static Object popup() throws Exception { Class<?> c = Class.forName("de.audi.tghu.system.hmi.mibhigh3d.SystemScreenFactory"); Object o = SkinCheck.made(c); f(c, "hmiService").set(null, AbstractWidget.hmiService);
        for (Method m : c.getDeclaredMethods()) if (m.getName().equals("getPartialPopup") && m.getParameterCount() == 3) { m.setAccessible(true); return m.invoke(Modifier.isStatic(m.getModifiers()) ? null : o, 0, 16, o); } return null; }

    static ScreenWidget select() throws Exception { Class<?> k = Class.forName("de.audi.tghu.car.hmi.mibhigh3d.CarScreenFactory"); Object o = SkinCheck.made(k); f(k, "hmiService").set(null, AbstractWidget.hmiService);
        Method m = Class.forName("de.audi.tghu.car.hmi.mibhigh3d.CarScreenBag9").getDeclaredMethod("charismaMain3D", k, int.class); m.setAccessible(true); return (ScreenWidget) m.invoke(null, o, 0); }
    static final String[] PARTS = { "airsuspenionBarsBackground", "airsuspensionBarsRedFields", "airsuspensionBarsWhiteFrames" };
    static BufferedImage height(ScreenWidget s, int now, int goal, String name, String out) throws Exception {
        SkinCheck.empty(); SkinCheck.context.setScreen(s); SkinCheck.context.setScreenID(s.getID()); SkinCheck.context.setCompositeID(1); Composite[] all = (Composite[]) f(HWGManager.class, "containerComposites").get(SkinCheck.manager); all[1] = new Composite(800, 480); SkinCheck.root.addDrawable(all[1], 0);
        for (int i = 0; i < 3; i++) { AbstractWidget w = SkinCheck.find(s, PARTS[i]); w.connected(SkinCheck.context); if (i > 0) ((ChoiceImageWidget) w).setValue(i == 1 ? now : goal); w.setCompositesDirty(true); w.managePaint(SkinCheck.terminal.getRedrawContext()); }
        BufferedImage p = SkinCheck.picture(name, out); for (String n : PARTS) SkinCheck.find(s, n).disconnecting(); return p; }
    static int[] pictures(ScreenWidget s, int i) throws Exception { return ((int[]) f(AbstractWidget.class, "bitmapIndices").get(SkinCheck.find(s, PARTS[i]))).clone(); }
    static void way(int n) throws Exception { Method m = Class.forName("local.mmireskin.Screens").getDeclaredMethod("way", int.class); m.setAccessible(true); m.invoke(null, n); }

    public static void main(String[] a) throws Exception {
        SkinCheck.images = a[0]; System.setProperty("ImageRoot", a[0]); System.setProperty("mmireskin.dir", a[2]); System.setProperty("mmireskin.tmp", a[3] + "/log4"); String out = a[3]; SkinCheck.unit(a[1]);
        bar = (AbstractWidget) ((AbstractWidget) popup()).getChildren().get(0); check("Audi's bar, made before us", bar.getClass().getSimpleName().equals("StatusBarWidgetD4"));
        AbstractWidget time = SkinCheck.find(bar, "clockCell"); Class<?> dm = Class.forName("de.audi.atip.metrics.DateMetric"); Object metric = SkinCheck.blank(dm); Calendar c = new GregorianCalendar(2026, 5, 1, 10, 42);
        for (Class<?> k = dm; k != Object.class; k = k.getSuperclass()) for (Field x : k.getDeclaredFields()) { if (Modifier.isStatic(x.getModifiers())) continue; x.setAccessible(true); if (x.getType() == Date.class) x.set(metric, c.getTime()); if (x.getType() == long.class) x.setLong(metric, c.getTimeInMillis()); }
        f(time.getClass(), "metric").set(time, metric); 
        ScreenWidget first = select(); SkinCheck.empty(); SkinCheck.context.setScreenID(1); bar.connected(SkinCheck.context);
        value("tpMode", 1); value("tmcIcon", 1); value("signalStrengthPhone", 4); value("telephoneIcons", 2); value("bluetoothStatus", 2); paint(); BufferedImage was = SkinCheck.picture("bar-stock", out); Font audis = clock();
        BufferedImage low = height(first, 3, 4, "height-stock", out);

        SkinCheck.terminal.getWidgetRegistry(); Graphics.folder(a[2]); Method put = Class.forName("local.mmireskin.Skin").getDeclaredMethod("put"); put.setAccessible(true); put.invoke(null);
        check("until a screen borrows it, it has Audi's font", clock() == audis);
        ScreenWidget s = select(); connect(s); check("the first screen that borrows it: our font", clock() != audis && clock().getName().startsWith("MMI Reskin Bold"));
        Font ours = clock(); connect(s); check("a second time: nothing new", clock() == ours);
        Graphics.read.clear(); SkinCheck.empty(); SkinCheck.context.setScreenID(1); bar.connected(SkinCheck.context); value("tpMode", 1); paint(); BufferedImage is = SkinCheck.picture("bar-ours", out);
        check("the time is written anew, not in the old font", SkinCheck.differs(was, is, 340, 436, 460, 476) > 3 && bright(is, 360, 440, 440, 472, 220));
        check("all its pictures are ours", Graphics.read.stream().filter(x -> !known(x, a[2])).count() == 0); Graphics.read.stream().filter(x -> !known(x, a[2])).distinct().forEach(System.out::println);
        check("something on the left and on the right", bright(is, 22, 440, 90, 472, 120) && bright(is, 660, 440, 780, 472, 120)); check("no frame round the telephone", !bright(is, 600, 433, 800, 443, 60));
        value("tmcIcon", 2); value("tpMode", 2); value("signalStrengthPhone", 7); value("smsStatus", 1); value("missedCallsStatus", 1); paint(); SkinCheck.picture("bar-more", out);
        value("phoneStatus", 5); value("signalStrengthData", 5); value("datarateNAR", 3); value("signalStrengthPhone", 5); value("frontAudioMute", 1); paint(); SkinCheck.picture("bar-most", out);

        int[] car = pictures(s, 0); check("drive select: our card and bars", car[0] == 10050 && pictures(s, 1)[5] == 10055 && pictures(s, 2)[1] == 10056 && pictures(s, 1)[0] == 8047);
        height(s, 3, 0, "height-stands", out); way(3); check("up: its arrow", pictures(s, 2)[1] == 10061); BufferedImage up = height(s, 4, 4, "height-up", out); way(2); check("down: its arrow", pictures(s, 2)[5] == 10070); BufferedImage down = height(s, 4, 2, "height-down", out); way(0); check("neither", pictures(s, 2)[1] == 10056);
        Class<?> menu = Class.forName("local.mmireskin.Menu"); Constructor<?> job = menu.getDeclaredConstructor(int.class); job.setAccessible(true); f(menu, "arrows").setInt(null, 3); Runnable told = (Runnable) job.newInstance(7);
        told.run(); check("the car rises, but drive select is not ours: no arrow", pictures(s, 2)[1] == 10056); f(menu, "ourLift").set(null, bar); told.run(); check("  it is ours: up", pictures(s, 2)[1] == 10061); f(menu, "arrows").setInt(null, 0); told.run(); check("  it is up: no arrow", pictures(s, 2)[1] == 10056); f(menu, "ourLift").set(null, null);
        check("the arrows differ", SkinCheck.differs(up, down, 46, 76, 66, 92) > 3 && SkinCheck.differs(up, down, 46, 138, 66, 156) > 3); check("no red left", (up.getRGB(100, 150) & 255) > 200);
        ScreenWidget odd = select(); SkinCheck.find(odd, PARTS[1]).setWidth(45); int[] kept = pictures(odd, 0); connect(odd); check("another build's picture of the height stays Audi's, all of it", Arrays.equals(kept, pictures(odd, 0)) && pictures(odd, 1)[1] == 68452);
        String log = new String(Files.readAllBytes(Paths.get(out + "/log4.java.log")), "UTF-8"); for (String l : log.split("\n")) if (l.contains("places again") || l.contains("bar with the clock stays")) check(l, false);
        System.out.println(SkinCheck.bad == 0 ? "ALL OK" : SkinCheck.bad + " FAILED"); System.exit(SkinCheck.bad == 0 ? 0 : 1);
    }
}
