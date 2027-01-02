import de.audi.atip.hmi.HMIService;
import de.audi.atip.hmi.event.*;
import de.audi.atip.hmi.view.IImageLoader;
import de.audi.atip.hmi.view.Screen;
import de.audi.atip.log.*;
import de.audi.tghu.hmi.view.*;
import de.audi.tghu.hmi.view.d4.*;
import de.audi.tghu.hmi.view.mibhigh.*;
import de.audi.tghu.hmi.view.mibhigh.integration3d.*;
import fi.hybrid.hwg.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import java.util.*;

/**
 * The look of the inner screens, drawn by Audi's own list, frame, corner button and scroll bar classes on our stand-in for the drawing library.
 *   SkinCheck <the unit's images folder> <Audi's fonts> <our skin folder> <out> [screens folder]
 * First Audi's look, compared with real screens if given: that shows that the stand-in draws as the unit does. Then ours.
 */
public final class SkinCheck {
    static int bad; static HMITerminalImplMIBHigh3D terminal; static HWGManager manager; static String images;
    static void check(String what, boolean ok) { System.out.println((ok ? "ok    " : "FAIL  ") + what); if (!ok) bad++; }
    static Field f(Class<?> c, String n) throws Exception { for (; c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f; } catch (NoSuchFieldException e) { } throw new NoSuchFieldException(n); }
    static <T> T blank(Class<T> c) throws Exception { return c.cast(((sun.misc.Unsafe) f(Class.forName("sun.misc.Unsafe"), "theUnsafe").get(null)).allocateInstance(c)); }
    @SuppressWarnings("unchecked") static <T> T stand(Class<T> c, InvocationHandler h) { return (T) Proxy.newProxyInstance(c.getClassLoader(), new Class<?>[] { c }, h); }
    /** For whoever starts a timer: it is taken, and never rings. */
    static Object clock(Object[] w) throws Exception { Object d = blank(de.esolutions.fw.util.commons.job.PooledDispatcher.class); f(d.getClass(), "queue").set(d, w[2]); return d; }
    static Object nothing(Method m) { Class<?> r = m.getReturnType(); return r == boolean.class ? (Object) false : r == int.class ? (Object) 0 : r == long.class ? (Object) 0L : r == float.class ? (Object) 0f : null; }
    static String path(int n) { return "HMI" + (n < 18000 ? "System" : n < 28000 ? "Tuner" : n < 38000 ? "Media" : n < 60000 ? "Phone" : n < 78000 ? "Car" : n < 100000 ? "AddressBook" : n < 118000 ? "Tone" : n < 188000 ? "Settings" : n < 228000 ? "Bluetooth" : "Messaging") + "MIBHigh3D/" + n + ".png"; }

    /** Who gives the interface its pictures: Audi's own ResourceManager, which keeps for good the loader it finds when the first picture is asked for. */
    static Object resources; static de.audi.tghu.fwhmi.FwHMI service;
    static IImageLoader asked() throws Exception { Method m = resources.getClass().getDeclaredMethod("getImageLoader"); m.setAccessible(true); return (IImageLoader) m.invoke(resources); }
    static void resources() throws Exception {
        Class<?> r = Class.forName("de.audi.tghu.fwhmi.ResourceManager"), c = Class.forName("de.audi.tghu.fwhmi.TerminalContext"); resources = blank(r); Object own = blank(c), none = blank(c);
        f(r, "framework").set(resources, stand(de.audi.atip.base.IFrameworkAccess.class, (p, m, v) -> m.getName().equals("getHMITerminalRegistry") ? stand(m.getReturnType(), (q, k, w) -> k.getName().equals("getTerminal") ? terminal : nothing(k)) : nothing(m)));
        f(c, "resourceManager").set(own, resources); Object all = Array.newInstance(c, 3); Array.set(all, 0, own); Array.set(all, 1, none); service = blank(de.audi.tghu.fwhmi.FwHMI.class); f(service.getClass(), "terminalManagers").set(service, all);
        f(HMITerminalImpl.class, "framework").set(terminal, stand(de.audi.atip.base.IFrameworkAccess.class, (p, m, v) -> { if (m.getName().equals("getHMIService")) return service; try { return m.invoke(AbstractWidget.framework, v); } catch (InvocationTargetException e) { throw e.getCause(); } }));
    }

    static void unit(String fonts) throws Exception {
        LogChannel no = blank(NullLogChannel.class); EventDispatcher ed = stand(EventDispatcher.class, (p, m, v) -> nothing(m));
        AbstractWidget.framework = stand(de.audi.atip.base.IFrameworkAccess.class, (p, m, v) -> { switch (m.getName()) { case "getDispatcherManager": return stand(m.getReturnType(), (q, k, w) -> k.getName().startsWith("create") ? clock(w) : nothing(k)); case "getLogChannel": return no; case "getHMIService": return AbstractWidget.hmiService; case "getLanguageMgr": return stand(m.getReturnType(), (q, k, w) -> k.getName().matches("is(Ltr|LTR|LeftToRight).*") ? (Object) true : k.getName().equals("getTextDirection") ? (Object) 0 : nothing(k)); case "getBundleCxt": return bundle(); case "getMonotonicTimeSource": return stand(m.getReturnType(), (q, k, w) -> k.getReturnType() == long.class ? (Object) (System.nanoTime() / 1000000) : nothing(k)); default: return nothing(m); } });
        de.audi.atip.hmi.view.IDisplayManager windows = stand(de.audi.atip.hmi.view.IDisplayManager.class, (p, m, v) -> { if (m.getName().equals("switchContext")) windows_ = (Integer) v[0]; return nothing(m); });
        AbstractWidget.hmiService = stand(HMIService.class, (p, m, v) -> { switch (m.getName()) { case "getDisplayManager": return windows; case "getEventDispatcher": return ed; case "getHMITerminal": return terminal; case "getModel": return MODELS.containsKey(v[0]) ? MODELS.get(v[0]) : stations;
            case "getImage": { Object got = asked().getHybridImageFromCache((Integer) v[0], (Integer) v[3], 0); if (got != null) return got; return asked().loadHybridImage((Integer) v[0], path((Integer) v[0]), false, true, (Integer) v[2], (Integer) v[3], 0); }
            case "getUncachedImage": return asked().loadHybridImage((Integer) v[0], path((Integer) v[0]), false, false, (Integer) v[2], (Integer) v[3], 0); default: return nothing(m); } });
        for (Field x : AbstractWidget.class.getDeclaredFields()) if (x.getType() == LogChannel.class && Modifier.isStatic(x.getModifiers())) { x.setAccessible(true); x.set(null, no); }
        for (Class<?> c : new Class<?>[] { HWGManager.class, FontLoader.class, CursorBarWidgetD4.class, BorderWidgetD4.class, StatusBarWidgetD4.class }) for (Field x : c.getDeclaredFields()) if (x.getType() == LogChannel.class && Modifier.isStatic(x.getModifiers())) { x.setAccessible(true); if (x.get(null) == null) x.set(null, no); }
        f(de.audi.atip.timer.TimerDispatcher.class, "framework").set(null, AbstractWidget.framework);
        f(HWGManager.class, "hmiService").set(null, AbstractWidget.hmiService);
        f(AbstractWidget.class, "widgetsActivator").set(null, blank(de.audi.tghu.hmi.view.d4.WidgetsActivatorD4.class));
        Graphics.folder(fonts); terminal = blank(HMITerminalImplMIBHigh3D.class); Constructor<HWGManager> hm = HWGManager.class.getDeclaredConstructor(HMITerminalImpl.class); hm.setAccessible(true); manager = hm.newInstance(terminal); Class<?> t = HMITerminalImpl.class;
        f(t, "layout").set(terminal, new LayoutMIBHigh3D()); f(t, "hwgManager").set(terminal, manager); f(t, "framework").set(terminal, AbstractWidget.framework); f(t, "bundleContext").set(terminal, bundle());
        f(t, "widgetPersistence").set(terminal, new WidgetPersistenceManager()); f(t, "redrawContext").set(terminal, new RedrawContext()); f(t, "widgetRegistry").set(terminal, new WidgetRegistry()); Constructor<?> ac = AnimationControllerMIBHigh3D.class.getDeclaredConstructors()[0]; ac.setAccessible(true); AnimationController an = (AnimationController) ac.newInstance(); for (Field x : AnimationController.class.getDeclaredFields()) if (x.getType() == List[].class) { x.setAccessible(true); List[] v = (List[]) x.get(an); if (v != null) for (int i = 0; i < v.length; i++) if (v[i] == null) v[i] = new ArrayList<>(); } f(t, "animationController").set(terminal, an); f(AnimationController.class, "widgetRegistry").set(an, terminal.getWidgetRegistry()); f(t, "imageCacheSizeStandard").setInt(terminal, Integer.getInteger("room", 4000000)); f(t, "imageCacheSizePOI").setInt(terminal, 3500000); f(t, "imageCacheSizeRessourceIcons").setInt(terminal, 500000);       /* the unit's own */
        f(HWGManager.class, "graphicsHWG").set(null, new Graphics()); f(HWGManager.class, "terminal").set(manager, terminal); f(HWGManager.class, "layout").set(manager, terminal.getLayout());
        ImageLoader l = new ImageLoaderMIBHigh(Integer.getInteger("room", 4000000), 3500000, 500000, terminal, ed, bundle()); f(HWGManager.class, "imageLoader").set(manager, l); HMITerminalImpl.imageLoader = l; resources();
        Constructor<FontLoader> k = FontLoader.class.getDeclaredConstructor(HMITerminalImpl.class); k.setAccessible(true); HMITerminalImpl.fontLoader = k.newInstance(terminal); Constructor<?> su = StringUtility.class.getDeclaredConstructors()[0]; su.setAccessible(true); f(t, "stringUtility").set(terminal, su.newInstance(terminal)); Constructor<?> cf = CellFactoryMIBHigh.class.getDeclaredConstructors()[0]; cf.setAccessible(true); f(t, "cellFactory").set(terminal, cf.newInstance(terminal));
    }
    static org.osgi.framework.BundleContext bundle() { return stand(org.osgi.framework.BundleContext.class, (p, m, v) -> m.getName().equals("createFilter") ? stand(m.getReturnType(), (q, k, w) -> nothing(k)) : nothing(m)); }

    static void drop(int n) throws Exception { Map<?, ?> m = (Map<?, ?>) f(HWGManager.class, "permanentBitmaps").get(null); if (m != null) m.remove(n); }

    static Composite root; static InitializationContext context;
    static void empty() throws Exception {
        root = new Composite(800, 480); Composite[] c = new Composite[32]; c[0] = root; int[] h = new int[32]; f(HWGManager.class, "rootComposite").set(manager, root); f(HWGManager.class, "containerComposites").set(manager, c); f(HWGManager.class, "containerHierarchy").set(manager, h);
        f(HWGManager.class, "permanentBitmaps").set(null, new Hashtable<>()); Screen s = blank(ScreenWidget.class); f(AbstractWidget.class, "terminal").set(s, terminal); context = new InitializationContext(terminal); context.setScreen(s); context.setCompositeID(0); if (!terminal.getWidgetRegistry().getClass().getName().startsWith("local.")) { f(HMITerminalImpl.class, "widgetRegistry").set(terminal, new WidgetRegistry()); f(AnimationController.class, "widgetRegistry").set(terminal.getAnimationController(), terminal.getWidgetRegistry()); }
        Method r = null; for (Method m : WidgetRegistry.class.getMethods()) if (m.getName().equals("newScreenConnected")) r = m; r.invoke(terminal.getWidgetRegistry(), s);
    }
    static int[] range(int a, int b) { int[] r = new int[b - a + 1]; for (int i = 0; i < r.length; i++) r[i] = a + i; return r; }
    static int[] cat(int[]... p) { int n = 0; for (int[] q : p) n += q.length; int[] r = new int[n]; n = 0; for (int[] q : p) { System.arraycopy(q, 0, r, n, q.length); n += q.length; } return r; }
    static final int[] LIST = cat(range(8081, 8106)), CAR = cat(range(68371, 68381), new int[] { 8092, 8093, 8094, 8095, 8047, 8047, 68358, 68358, 68358, 68358 }, range(8102, 8106));
    static void show(AbstractWidget w, int... colours) throws Exception { w.setColors(new int[][] { colours }); w.connected(context); draw(w); }
    static void draw(AbstractWidget w) throws Exception { RedrawContext c = terminal.getRedrawContext(); c.setColors((int[][]) f(AbstractWidget.class, "colors").get(w)); w.setCompositesDirty(true); w.render(c); }
    /** With our program there, its window is behind the station; without it, nothing. The shade over it is always the same. */
    static void live(ScreenWidget play, ScreenWidget other, String out) throws Exception {
        Field car = f(Class.forName("local.mmireskin.Menu"), "car"); Method say = Class.forName("local.mmireskin.Screens").getDeclaredMethod("live", boolean.class); say.setAccessible(true);
        check("without our program: no window, and it is not told to draw", behind(play).equals("10017 0") && shows().startsWith("0"));
        play.getDisplayController().setTerminal(terminal); windows_ = 0; car.setBoolean(null, true); say.invoke(null, true); check("it comes while the station is on: its window, and it is told what to draw", behind(play).equals("10043 99") && shows().equals("2 10017")); check("and the unit is asked for its window: after a screen's first picture it does not look by itself", windows_ == 99); check("the ground can be seen through from the first time on", Graphics.ground == 0);
        BufferedImage p = screen(play, "station-live", out); check("which can be seen through the picture", (p.getRGB(620, 200) & 0xffffff) == 0 && Graphics.read.stream().anyMatch(x -> x.endsWith("/10043.png")));
        car.setBoolean(null, false); say.invoke(null, false); check("it goes: no window at once", behind(play).equals("10017 0") && shows().startsWith("0")); check("and that is asked for too", windows_ == 0);
        car.setBoolean(null, true); connect(other); check("another screen: no window of ours", play.getDisplayController() == null && shows().startsWith("0")); say.invoke(null, true); check("and none comes there", play.getDisplayController() == null);
        connect(play); check("the station again: with the window from the start", behind(play).equals("10043 99")); terminal.getWidgetRegistry().screenDisconnected(play); check("closed: as Audi has it", play.getDisplayController() == null && shows().startsWith("0")); car.setBoolean(null, false);
        connect(play); }
    static int windows_ = -1;       /* which windows the unit was last asked to show */
    /** As ScreenWidget.connected does it: first the ground the screen wants now, only then the word to the registry. */
    static void connect(ScreenWidget s) throws Exception { f(AbstractWidget.class, "terminal").set(s, terminal); manager.setClearColor(f(ScreenWidget.class, "clearColor").getInt(s)); terminal.getWidgetRegistry().newScreenConnected(s); }
    /** What our program is told: shown, and in front or behind. */
    static String shows() throws Exception { Class<?> m = Class.forName("local.mmireskin.Menu"); return f(m, "shown").getInt(null) + " " + f(m, "front").getInt(null); }
    static String behind(ScreenWidget s) throws Exception { return ((int[]) f(AbstractWidget.class, "bitmapIndices").get(find(s, "iconTuner")))[0] + " " + (s.getDisplayController() == null ? "none" : s.getDisplayController().getTargetContextID()); }
    static CursorBarWidgetD4 bar(int row, int rows, int lines, int accent, boolean car) throws Exception {
        CursorBarWidgetD4 b = new CursorBarWidgetD4(45, 79 - 25 * (lines - 5), 735, 85 + 50 * (lines - 1)); b.setBitmaps(car ? CAR : LIST); if (car) { b.setRenderMode(1); b.setScrollBarLineXOffset(8); }
        b.setColors(new int[][] { { -16777216, accent, 0x4dffffff, -1 } }); b.connected(context); f(b.getClass(), "showCursor").setBoolean(b, true); b.setLineNumbers(lines); b.setPosition(row, rows, false); b.setArrowDown(true); draw(b); return b; }
    static void scroll(int accent, int y, int length, int lines, int pos) throws Exception { ScrollBarWidgetD4 s = new ScrollBarWidgetD4(20, y, 60, lines * 50 + 10); s.setMinimumLength(30); s.setMaximumLength(200); s.setLineNumbers(lines); s.setColors(new int[][] { { -16777216, accent, 0x4dffffff, -1 } }); s.connected(context); s.setLineNumbers(lines); s.setListLength(length); s.setPosition(pos, false); draw(s); }
    static void corner(int x, int y, int n, int accent) throws Exception { SoftKeyWidgetD4 k = new SoftKeyWidgetD4(x + 4, y, 208, 44); k.setBitmaps(new int[] { n, n, n, n, n }); k.setColors(new int[][] { { -16777216, accent, 0x4dffffff, -1 } }); k.connected(context); f(SoftKeyWidgetD4.class, "showLamp").setBoolean(k, true); draw(k); }
    static void corners(int accent) throws Exception { corner(16, 55, 8000, accent); corner(587, 55, 8005, accent); corner(16, 373, 8119, accent); corner(587, 373, 8124, accent); }
    /* Everything stands 4 to the right: so does the screen in the unit. */
    /** align: -1 centre, 0 left, 1 right */
    static void text(int x, int base, String s, boolean bold, int size, int colour, int align) throws Exception {
        fi.hybrid.hwg.Font g = HMITerminalImpl.fontLoader.getFont(bold ? FontLoader.STANDARD_FONT_BOLD : FontLoader.STANDARD_FONT_PLAIN, bold ? 2 : 0, size); RedrawContext c = terminal.getRedrawContext(); c.setColors(new int[][] { { colour } });
        TextElement t = new Graphics().createTextElement(g, s, c.getColor(0)); t.setBaselinePos(align == 0 ? x : align == 1 ? x - t.getWidth() : x - t.getWidth() / 2, base); root.addDrawable(t, 60); }
    static Composite window(int alignment, int skWidth) throws Exception {
        BorderWidgetD4 b = new BorderWidgetD4(4, 0, 800, 396); b.setBitmaps(range(8010, 8045)); b.setAlignment(alignment); Method v = b.getClass().getDeclaredMethod("initLayoutVariables", Layout.class); v.setAccessible(true); v.invoke(b, terminal.getLayout()); f(b.getClass(), "isHelperBorder").setBoolean(b, true); f(b.getClass(), "skContentWidth").setInt(b, skWidth); f(b.getClass(), "openProgress").setFloat(b, 1f);
        f(AbstractWidget.class, "colors").set(b, new int[][] { { -16777216, -1, 0x4dffffff, -1 } }); b.connectForScreenshot(terminal, null, 0); f(b.getClass(), "openProgress").setFloat(b, 1f); draw(b); return root; }
    static void status() throws Exception { Bitmap b = manager.getBitmap(8848, 0, true, 0), t = manager.getBitmap(8849, 0, true, 0); for (int x = 4; x < 800; x++) { Composite c = new Composite(1, 51); c.addDrawable(b, 1); c.addDrawable(t, 0); b.setPosition(0, 4); c.setPosition(x, 429 + 2); root.addDrawable(c, 0); } }

    static BufferedImage picture(String name, String out) throws Exception {
        Method at = Composite.class.getMethod("at", float.class, float.class); BufferedImage i = new BufferedImage(800, 480, BufferedImage.TYPE_INT_RGB);
        /* -Dscenes=<what tests/station.sh drew>: our program's window below it, for whoever wants to see it whole. */
        byte[] below = null; if (System.getProperty("scenes") != null && shows().startsWith("2")) { byte[] all = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(System.getProperty("scenes"), "cheap-" + shows().substring(2) + ".ppm")); below = Arrays.copyOfRange(all, all.length - 800 * 480 * 3, all.length); }
        for (int y = 0; y < 480; y++) for (int x = 0; x < 800; x++) { float[] c = (float[]) at.invoke(root, x + .5f, y + .5f); float left = c == null ? 1 : 1 - c[3]; int v = 0; for (int k = 0; k < 3; k++) v = v << 8 | Math.min(255, Math.round((c == null ? 0 : c[k] * c[3] * 255) + (below == null ? 0 : left * (below[(y * 800 + x) * 3 + k] & 255)))); i.setRGB(x, y, v); }
        javax.imageio.ImageIO.write(i, "png", new File(out, name + ".png")); return i; }
    /** Average difference, 0..255, in one part of the screen. */
    static double differs(BufferedImage a, BufferedImage b, int x0, int y0, int x1, int y1) { long s = 0; for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) for (int k = 0; k < 24; k += 8) s += Math.abs((a.getRGB(x, y) >> k & 255) - (b.getRGB(x, y) >> k & 255)); return s / 3.0 / ((x1 - x0) * (y1 - y0)); }

    static final int ORANGE = -22010, GREEN = 0xff47e341, WHITE = -1, RED = 0xffff0000;
    static void radio() throws Exception {
        empty(); corners(ORANGE); bar(3, 1, 6, ORANGE, false); scroll(ORANGE, 68, 30, 6, 0); status(); text(404, 43, "Radio FM", true, 28, ORANGE, -1);
        text(26, 43, "Memory", false, 28, -864372, 0); text(784, 43, "Waveband", false, 28, -864372, 1); text(26, 419, "Functions", false, 28, -864372, 0); text(784, 419, "Settings", false, 28, -864372, 1); text(404, 462, "20:59", false, 27, -1, -1);
        String[] n = { "ONE", "HARBOUR", "QUIET FM", "NORTH FM", "98,5MHz", "Lanterns" }, g = { "Info", "", "Pop", "Rock", "Religion", "Pop" }; for (int i = 0; i < 6; i++) { text(136, 107 + 50 * i, n[i], false, 28, -1, 0); text(580, 107 + 50 * i, g[i], false, 28, -1, 0); } }
    static void setup() throws Exception {
        empty(); window(11, 178); bar(0, 1, 6, WHITE, false); scroll(WHITE, 68, 12, 6, 0); status(); text(404, 43, "Menu", true, 28, -1, -1); text(26, 43, "Time", false, 28, -1, 0); text(784, 43, "Setup MMI", false, 28, -1, 1);
        String[] n = { "Language", "Measurement units", "Speech dialogue system", "Audi smartphone interface", "Display brightness", "Factory settings" }; for (int i = 0; i < 6; i++) { text(136, 107 + 50 * i, n[i], false, 28, -1, 0); Bitmap b = Bitmaps.copy(manager.getBitmap(8108, 0, true, 0)); b.setPosition(722, 88 + 50 * i); root.addDrawable(b, 59); } }
    static final class Bitmaps { static Bitmap copy(Bitmap b) throws Exception { return new Graphics().createBitmap(b.getFormat(), b.from, 0); } }

    public static void main(String[] a) throws Exception {
        images = a[0]; System.setProperty("ImageRoot", images); System.setProperty("mmireskin.dir", a[2]); System.setProperty("mmireskin.tmp", a[3] + "/log"); String out = a[3], real = a.length > 4 ? a[4] : null; new File(out).mkdirs();
        unit(a[1]); onAir(new File(a[2], "logos.bin"));
        stations = Proxy.newProxyInstance(SkinCheck.class.getClassLoader(), new Class<?>[] { de.audi.atip.hmi.modelaccess.FolderListModelGUI.class, de.audi.atip.hmi.model.HMIModel.class, de.audi.atip.hmi.modelaccess.ChoiceModelApp.class }, (p, m, v) -> { switch (m.getName()) { case "getLength": case "getMaxRows": return ON_AIR.length; case "getMaxColumns": return 22; case "getSelected": if (v != null) { ((int[]) v[0])[0] = marked; return null; } return marked; case "getModelType": return 12; case "getRowID": case "getRowForID": return v[0];
            case "getCell": return cell((Integer) v[0], (Integer) v[1]); case "getColumnType": return cell(0, (Integer) v[0]).getClass(); case "getRow": for (int i = 0; i < 22; i++) ((Object[]) v[1])[i] = cell((Integer) v[0], i); return true; default: return nothing(m); } });
        radio(); BufferedImage r = picture("radio-stock", out); setup(); BufferedImage s = picture("setup-stock", out);
        if (real != null) {
            BufferedImage x = javax.imageio.ImageIO.read(new File(real, "radio-list.png")), y = javax.imageio.ImageIO.read(new File(real, "setup-mmi.png"));
            double[] d = { (differs(r, x, 300, 200, 570, 293) + differs(r, x, 660, 200, 800, 293)) / 2, differs(r, x, 16, 60, 130, 389), differs(r, x, 0, 50, 800, 72), differs(s, y, 590, 6, 622, 60), differs(s, y, 16, 50, 130, 392), differs(r, x, 130, 80, 330, 370) };
            System.out.printf("      Audi's look, difference from the real screens (of 255): row %.1f, scroll line %.1f, corners %.1f, tab %.1f, frame %.1f, text %.1f%n", d[0], d[1], d[2], d[3], d[4], d[5]);
            check("the stand-in draws Audi's look as the unit does", d[0] < 3 && d[1] < 3 && d[2] < 3 && d[3] < 6 && d[4] < 3); }
        for (int al : new int[] { 9, 10, 12, 13 }) { empty(); window(al, 150); bar(2, 1, 5, WHITE, false); picture("window" + al + "-stock", out); }
        empty(); bar(1, 1, 5, RED, true); picture("car-stock", out); empty(); bar(1, 2.6f, 5, GREEN); picture("tall-stock", out);
        BufferedImage whole = list("stations-stock", out); Arrays.fill((Object[]) f(Class.forName("de.audi.tghu.tuner.hmi.mibhigh3d.FontFactory"), "fontArrays").get(null), null);      /* in the car ours come before the first screen */
        if (real != null) { BufferedImage x = javax.imageio.ImageIO.read(new File(real, "radio-list.png")); System.out.printf("      Audi's whole FM list, difference from the real screen (of 255): %.1f%n", differs(whole, x, 0, 60, 570, 389)); }

        Class<?> k = Class.forName("local.mmireskin.Skin"); Method put = k.getDeclaredMethod("put"), fonts = k.getDeclaredMethod("fonts", Object.class); put.setAccessible(true); fonts.setAccessible(true);
        Object old = HMITerminalImpl.imageLoader; File no = new File(a[2], "NOLOOK"); no.createNewFile(); put.invoke(null); no.delete();
        check("turned off: nothing is exchanged", HMITerminalImpl.imageLoader == old && terminal.getRedrawContext().getClass() == RedrawContext.class);
        drop(8102); check("  before us it has Audi's, and keeps it", manager.getBitmap(8102, 0, true, 0).from.startsWith(images));
        String font = FontLoader.STANDARD_FONT_PLAIN; put.invoke(null); check("our font is not found: Audi's stays, the rest is ours", FontLoader.STANDARD_FONT_PLAIN.equals(font) && HMITerminalImpl.imageLoader != old);
        int[][] groups = { (int[]) f(k, "POPUP_VOLUME").get(null), (int[]) f(k, "POPUP_VENT").get(null) }; String[] styles = { "subtle", "accent" }; boolean sets = true;
        for (int[] g : groups) for (int n : g) for (String st : styles) sets &= new File(a[2], n + "-" + st + ".png").isFile();
        check("pop-up styles: both other sets are in the skin", sets);
        Method popup = k.getDeclaredMethod("popup", Hashtable.class, String.class, String.class, int[].class); popup.setAccessible(true); Hashtable<String, String> mapped = new Hashtable<>(); boolean mappedAll = true;
        for (int g = 0; g < groups.length; g++) { String st = g == 0 ? "subtle" : "accent"; mappedAll &= (Boolean) popup.invoke(null, mapped, a[2], st, groups[g]); for (int n : groups[g]) mappedAll &= new File(mapped.get(String.valueOf(n))).isFile(); }
        check("pop-up styles: a chosen set maps every pop-up picture to its file", mappedAll && mapped.size() == groups[0].length + groups[1].length);
        Graphics.folder(a[2]); fonts.invoke(null, terminal); Graphics.read.clear();
        check("our font", FontLoader.STANDARD_FONT_PLAIN.equals("MMI Reskin") && FontLoader.STANDARD_FONT_BOLD.equals("MMI Reskin Bold"));
        check("our loader and colours are in", HMITerminalImpl.imageLoader.getClass().getName().equals("local.mmireskin.Pictures") && terminal.getRedrawContext().getClass().getName().equals("local.mmireskin.Colours") && f(HWGManager.class, "imageLoader").get(manager) == HMITerminalImpl.imageLoader);
        check("what it had kept for good is ours as well", manager.getBitmap(8102, 0, true, 0).from.startsWith(a[2]));
        check("the interface had asked before us: it has our loader all the same", asked() == HMITerminalImpl.imageLoader); f(resources.getClass(), "imageLoader").set(resources, null); check("it had not asked yet: it finds ours", asked() == HMITerminalImpl.imageLoader);
        radio(); BufferedImage q = picture("radio-ours", out); setup(); picture("setup-ours", out);
        check("every picture of it is ours", Graphics.read.stream().allMatch(p -> p.startsWith(a[2]) || p.endsWith("/default.png"))); if (bad > 0) Graphics.read.stream().filter(p -> !p.startsWith(a[2])).distinct().forEach(System.out::println);
        check("the row is where Audi's is", (q.getRGB(400, 223) >> 16 & 255) > 190 && (q.getRGB(400, 269) >> 16 & 255) > 190 && (q.getRGB(400, 246) >> 16 & 255) > 25 && (q.getRGB(400, 205) >> 16 & 255) < 3 && (q.getRGB(400, 287) >> 16 & 255) < 3);
        for (int al : new int[] { 9, 10, 12, 13 }) { empty(); window(al, 150); bar(2, 1, 5, WHITE, false); picture("window" + al + "-ours", out); }
        empty(); bar(1, 1, 5, RED, true); picture("car-ours", out); empty(); bar(1, 2.6f, 5, GREEN); picture("tall-ours", out);
        Bitmap b = null; for (boolean kept : new boolean[] { true, false }) { drop(8089); HMITerminalImpl.imageLoader.clearImageCache(); Graphics.fail = 8089; b = manager.getBitmap(8089, 0, kept, 0); check("a damaged picture" + (kept ? ", of those kept for good" : "") + ": Audi's instead", b.from.startsWith(images));
        Graphics.fail = -1; check("  and a moment later still, not read anew each time", manager.getBitmap(8089, 0, kept, 0) == b); Field wait = f(Class.forName("local.mmireskin.Pictures"), "wait"); wait.setLong(null, 0); manager.getBitmap(8102, 0, false, 0);     /* as every screen asks for others too */
        b = manager.getBitmap(8089, 0, kept, 0); check("  then ours is tried again, and stays", b.from.startsWith(a[2]) && manager.getBitmap(8089, 0, kept, 0) == b); wait.setLong(null, 10000); }
        Field wait = f(Class.forName("local.mmireskin.Pictures"), "wait"); wait.setLong(null, 0);
        Graphics.fail = 8092; drop(8092); HMITerminalImpl.imageLoader.clearImageCache(); Graphics.read.clear(); for (int i = 0; i < 9; i++) b = manager.getBitmap(8092, 0, false, 0);
        check("  one that never can be read: three tries, then Audi's for good", b.from.startsWith(images) && Graphics.read.stream().filter(p -> p.equals(a[2] + "/8092.png")).count() == 3); Graphics.fail = -1; wait.setLong(null, 10000); ((Map<?, ?>) f(HMITerminalImpl.imageLoader.getClass(), "failed").get(HMITerminalImpl.imageLoader)).clear(); HMITerminalImpl.imageLoader.clearImageCache();
        logos(out); station(out);
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad == 0 ? 0 : 1);
    }
    /* ---- a whole screen, put together by the radio's own code ---- */
    static final Map<Integer, String> TEXTS = new HashMap<>();
    /** What a text without a stand-in says; for looking through many screens. */
    static String any;
    static final class Texts extends de.audi.tghu.tuner.hmi.mibhigh3d.TunerScreenFactory { Texts() { super(null); } public String getText(int n) { return TEXTS.containsKey(n) ? TEXTS.get(n) : any != null ? any : n == 10132 ? "Info" : n == 10045 ? "Pop" : n == 10046 ? "Rock" : n == 10154 ? "Religion" : ""; } }
    static Object factory; static final Map<String, String> SAYS = new HashMap<>();
    static ScreenWidget make(String bag, String screen) throws Exception {
        Class<?> k = Class.forName("de.audi.tghu.tuner.hmi.mibhigh3d.TunerScreenFactory"); if (factory == null) factory = made(k);
        Method m = Class.forName("de.audi.tghu.tuner.hmi.mibhigh3d.TunerScreenBag" + bag).getDeclaredMethod(screen, k, int.class); m.setAccessible(true); return (ScreenWidget) m.invoke(null, factory, 0); }
    static Object made(Class<?> k) throws Exception { Object o = blank(k); f(k, "refWidgets").set(o, new AbstractWidget[30][200]); f(k, "colorArrays").set(o, new int[200][][]); f(k, "framework").set(o, AbstractWidget.framework); return o; }
    /** What happens on the screen before it is drawn. */
    static Runnable before;
    static BufferedImage screen(ScreenWidget s, String name, String out) throws Exception {
        empty(); f(AbstractWidget.class, "terminal").set(s, terminal); context.setScreen(s); context.setScreenID(s.getID()); context.setScreenFactory(blank(Texts.class)); connect(s); context.setCompositeID(1); Composite[] all = (Composite[]) f(HWGManager.class, "containerComposites").get(manager); all[1] = new Composite(796, 480); all[1].setPosition(4, 0); root.addDrawable(all[1], 0);
        RedrawContext c = terminal.getRedrawContext(); List<?> kids = s.getChildren();
        for (Object w : kids) if (!w.getClass().getName().endsWith("StatusBarStub")) ((AbstractWidget) w).connected(context);
        for (Object w : kids) if (!w.getClass().getName().endsWith("StatusBarStub")) shown((AbstractWidget) w);
        c.setColors((int[][]) f(AbstractWidget.class, "colors").get(s)); c.setFonts((fi.hybrid.hwg.Font[]) f(AbstractWidget.class, "fonts").get(s));
        if (before != null) { before.run(); for (Object w : kids) if (!w.getClass().getName().endsWith("StatusBarStub")) shown((AbstractWidget) w); }
        for (Object w : kids) if (!w.getClass().getName().endsWith("StatusBarStub")) ((AbstractWidget) w).managePaint(c);
        status(); text(404, 462, "20:59", false, 27, -1, -1); Graphics.lost.clear(); BufferedImage p = picture(name, out); if (!Graphics.lost.isEmpty()) { lacks++; System.out.println("      " + name + ": thrown out while it is shown: " + Graphics.lost); }
        for (Object w : kids) if (!w.getClass().getName().endsWith("StatusBarStub")) ((AbstractWidget) w).disconnecting(); ((ImageLoader) HMITerminalImpl.imageLoader).screenDisconnected(s.getID(), 0); return p; }
    /** Screens with a picture missing, because the interface's picture memory was full: 0.31 and before, "Please connect a mobile phone". */
    static int lacks;
    static void shown(AbstractWidget w) throws Exception {
        if ("fastScroll".equals(w.getWidgetName())) { w.setVisible(false); return; }
        String t = SAYS.get(w.getWidgetName()); if (t != null) say(w, t); w.setOnScreen(true); w.setCompositesDirty(true); if (w.getChildren() != null) for (Object x : w.getChildren()) shown((AbstractWidget) x); }
    static void say(AbstractWidget w, String t) throws Exception { try { f(w.getClass(), "text").set(w, t); } catch (NoSuchFieldException e) { return; } try { Field e = f(w.getClass(), "textElements"); e.set(w, Array.newInstance(e.getType().getComponentType(), 1)); } catch (NoSuchFieldException e) { w.setCompositesDirty(true); } }
    static String places(AbstractWidget w) throws Exception { StringBuilder b = new StringBuilder(); for (String n : new String[] { "x", "y", "width", "height" }) b.append(f(AbstractWidget.class, n).get(w)).append(' '); b.append(Arrays.toString((int[]) f(AbstractWidget.class, "bitmapIndices").get(w))).append(Arrays.deepToString((int[][]) f(AbstractWidget.class, "colors").get(w))).append(Arrays.toString((Object[]) f(AbstractWidget.class, "fonts").get(w))).append('\n'); if (w.getChildren() != null) for (Object x : w.getChildren()) b.append(places((AbstractWidget) x)); return b.toString(); }
    static AbstractWidget find(AbstractWidget w, String n) { if (n.equals(w.getWidgetName())) return w; if (w.getChildren() != null) for (Object x : w.getChildren()) { AbstractWidget r = find((AbstractWidget) x, n); if (r != null) return r; } return null; }
    /* ---- the radio's FM list. Nobody's own stations: two rows are invented, four are any with a logo that the file knows only once ---- */
    static final Object[][] ON_AIR = { { "Zq One", 0, 88100, 3 }, { "", 0, 0, 0 }, { "", 0, 0, 10 }, { "", 0, 0, 11 }, { "", 0, 98500, 20 }, { "Lanterns", 0, 0, 10 } };
    /** Rows 1 and 3 by code and name, row 2 without a code, row 5 with a song's title for its name. */
    static void onAir(File logos) throws Exception {
        java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(java.nio.file.Files.readAllBytes(logos.toPath())); int n = b.getInt(4), row = 0; int[] rows = { 1, 2, 3, 5 }; Map<Object, Integer> seen = new HashMap<>(); String[] name = new String[n]; int[] code = new int[n];
        for (int i = 0; i < n; i++) { int p = 12 + 16 * i; code[i] = b.getShort(p) & 0xffff; name[i] = new String(b.array(), p + 6, 8, "ISO-8859-1").replace("\0", ""); seen.merge(code[i], 1, Integer::sum); seen.merge(name[i], 1, Integer::sum); }
        for (int i = 0; i < n && row < 4; i++) if (b.getShort(14 + 16 * i) > 881 && b.getShort(14 + 16 * i) != 985 && code[i] != 0 && name[i].length() > 4 && seen.get(code[i]) == 1 && seen.get(name[i]) == 1) { Object[] a = ON_AIR[rows[row]]; a[2] = (b.getShort(14 + 16 * i) & 0xffff) * 100; if (row != 1) a[1] = code[i]; if (row != 3) a[0] = name[i]; row++; }
        check("stations to try with", row == 4); }
    static int marked = 3; static Object stations; static final Map<Object, Object> MODELS = new HashMap<>();
    static de.audi.atip.hmi.model.ListCell cell(int r, int c) throws Exception {
        Object[] a = ON_AIR[r]; switch (c) { case 5: return new de.audi.atip.hmi.model.TextListCell((String) a[0]); case 6: return new de.audi.atip.hmi.model.TextListCell(String.format("%.1fMHz", (Integer) a[2] / 1000f).replace('.', ','));
            case 10: return new de.audi.atip.hmi.model.IntegerListCell((Integer) a[3]); case 7: return new de.audi.atip.hmi.model.IntegerListCell(a[0].equals("") ? 1 : 0); case 0: return new de.audi.atip.hmi.model.IntegerListCell(r + 1); case 8: return new de.audi.atip.hmi.model.IntegerListCell((Integer) a[1]); case 9: return new de.audi.atip.hmi.model.IntegerListCell((Integer) a[2]);
            case 12: org.dsi.ifc.radio.Station s = new org.dsi.ifc.radio.Station(); s.name = (String) a[0]; s.pi = (Integer) a[1]; s.frequency = (Integer) a[2]; return new de.audi.atip.hmi.model.ObjectListCell(s); default: return new de.audi.atip.hmi.model.IntegerListCell(0); } }
    static BufferedImage list(String name, String out) throws Exception { factory = null; SAYS.clear(); String[] t = { "skNWLabel", "Memory", "skNELabel", "Waveband", "skSWLabel", "Functions", "skSELabel", "Settings" }; for (int i = 0; i < t.length; i += 2) SAYS.put(t[i], t[i + 1]);
        f(Class.forName("de.audi.tghu.tuner.hmi.mibhigh3d.TunerScreenFactory"), "hmiService").set(null, AbstractWidget.hmiService);
        ScreenWidget s = make("1", "tunSelectFM"); ((MenuWidgetD4) find(s, "menu")).setToolTipTime(0); AbstractWidget l = find(s, "tGHUFolderList"); l.setModel((de.audi.atip.hmi.modelaccess.HMIModelGUI) stations); return screen(s, name, out); }
    static void logos(String out) throws Exception { list("stations-ours", out); factory = null; SAYS.clear();
        check("the FM list asks for logos", Graphics.read.stream().filter(x -> x.contains(".logo")).count() == 4);
    }
    static void station(String out) throws Exception {
        String[] t = { "skNWLabel", "Memory", "skNELabel", "Waveband", "skSWLabel", "Functions", "skSELabel", "Settings", "line1", (String) ON_AIR[3][0], "line2", "THE EXAMPLES", "line3", "Northern Lights" }; for (int i = 0; i < t.length; i += 2) SAYS.put(t[i], t[i + 1]);
        f(Class.forName("de.audi.tghu.tuner.app.Utilities"), "singlePiMode").setBoolean(null, true);
        ScreenWidget store = make("3", "tunFmNowPlayingScreenStore"), play = make("3", "tunFmNowPlayingScreen"); String was = places(find(store, "infoboxD4"));
        BufferedImage p = screen(play, "station-ours", out); int[] c = (int[]) f(AbstractWidget.class, "bitmapIndices").get(find(play, "iconTuner")); check("the playing station has our car", c[0] == 10017 && Graphics.read.stream().anyMatch(x -> x.endsWith("/10017.png")));
        String ours = places(play); connect(play); check("twice is the same", ours.equals(places(play)));
        connect(store); check("the screen that shares its parts gets them as they were", was.equals(places(find(store, "infoboxD4"))));
        connect(play); check("and ours again after it", ours.equals(places(play)));
        live(play, store, out);
        f(Class.forName("de.audi.tghu.tuner.app.Utilities"), "singlePiMode").setBoolean(null, false); connect(store); SAYS.put("line2", "FM 98,50 MHz"); SAYS.put("line3", "THE EXAMPLES"); SAYS.put("line4", "Northern Lights"); screen(play, "station-frequency", out);
        /* another build of the radio, whose picture has another size: everything goes back and stays there */
        ScreenWidget odd = make("3", "tunFmNowPlayingScreen"); connect(store); AbstractWidget box = find(odd, "infoboxD4"); String before = places(box); AbstractWidget icon = find(odd, "iconTuner"); int w = icon.getWidth(); icon.setWidth(w + 1); String then = places(box);
        connect(odd); check("a station screen that is not as expected stays Audi's", then.equals(places(box)) && !then.equals(before)); AbstractWidget key = find(play, "skNW"); check("and every other part is Audi's again", key == null || f(AbstractWidget.class, "y").getInt(key) == 55);
        icon.setWidth(w); connect(play); check("and nothing is moved any more", before.equals(places(find(play, "infoboxD4"))));
    }
    static CursorBarWidgetD4 bar(int row, float rows, int lines, int accent) throws Exception { CursorBarWidgetD4 b = new CursorBarWidgetD4(45, 79, 735, 285); b.setBitmaps(LIST); b.setColors(new int[][] { { -16777216, accent, 0x4dffffff, -1 } }); b.connected(context); f(b.getClass(), "showCursor").setBoolean(b, true); b.setLineNumbers(lines); b.setPosition(row, rows, false); draw(b); return b; }
}
