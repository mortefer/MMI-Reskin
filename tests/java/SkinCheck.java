import de.audi.atip.hmi.HMIService;
import de.audi.atip.hmi.event.*;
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
    static Object nothing(Method m) { Class<?> r = m.getReturnType(); return r == boolean.class ? (Object) false : r == int.class ? (Object) 0 : r == long.class ? (Object) 0L : r == float.class ? (Object) 0f : null; }
    static String path(int n) { return (n >= 60000 ? "HMICarMIBHigh3D/" : "HMISystemMIBHigh3D/") + n + ".png"; }

    static void unit(String fonts) throws Exception {
        LogChannel no = blank(NullLogChannel.class); EventDispatcher ed = stand(EventDispatcher.class, (p, m, v) -> nothing(m));
        AbstractWidget.framework = stand(de.audi.atip.base.IFrameworkAccess.class, (p, m, v) -> { switch (m.getName()) { case "getLogChannel": return no; case "getHMIService": return AbstractWidget.hmiService; case "getLanguageMgr": return stand(m.getReturnType(), (q, k, w) -> k.getName().matches("is(Ltr|LTR|LeftToRight).*") ? (Object) true : k.getName().equals("getTextDirection") ? (Object) 0 : nothing(k)); case "getBundleCxt": return bundle(); default: return nothing(m); } });
        AbstractWidget.hmiService = stand(HMIService.class, (p, m, v) -> { switch (m.getName()) { case "getEventDispatcher": return ed;
            case "getUncachedImage": return HMITerminalImpl.imageLoader.loadHybridImage((Integer) v[0], path((Integer) v[0]), false, false, (Integer) v[2], (Integer) v[3], 0); default: return nothing(m); } });
        for (Field x : AbstractWidget.class.getDeclaredFields()) if (x.getType() == LogChannel.class && Modifier.isStatic(x.getModifiers())) { x.setAccessible(true); x.set(null, no); }
        for (Class<?> c : new Class<?>[] { HWGManager.class, FontLoader.class, CursorBarWidgetD4.class, BorderWidgetD4.class, StatusBarWidgetD4.class }) for (Field x : c.getDeclaredFields()) if (x.getType() == LogChannel.class && Modifier.isStatic(x.getModifiers())) { x.setAccessible(true); if (x.get(null) == null) x.set(null, no); }
        f(HWGManager.class, "hmiService").set(null, AbstractWidget.hmiService);
        f(AbstractWidget.class, "widgetsActivator").set(null, blank(de.audi.tghu.hmi.view.d4.WidgetsActivatorD4.class));
        Graphics.folder(fonts); terminal = blank(HMITerminalImplMIBHigh3D.class); manager = blank(HWGManager.class); Class<?> t = HMITerminalImpl.class;
        f(t, "layout").set(terminal, new LayoutMIBHigh3D()); f(t, "hwgManager").set(terminal, manager); f(t, "framework").set(terminal, AbstractWidget.framework); f(t, "bundleContext").set(terminal, bundle());
        f(t, "redrawContext").set(terminal, new RedrawContext()); f(t, "widgetRegistry").set(terminal, new WidgetRegistry()); for (String s : new String[] { "Standard", "POI", "RessourceIcons" }) f(t, "imageCacheSize" + s).setInt(terminal, 1000000);
        f(HWGManager.class, "graphicsHWG").set(null, new Graphics()); f(HWGManager.class, "terminal").set(manager, terminal); f(HWGManager.class, "layout").set(manager, terminal.getLayout());
        ImageLoader l = new ImageLoaderMIBHigh(1000000, 1000000, 1000000, terminal, ed, bundle()); f(HWGManager.class, "imageLoader").set(manager, l); HMITerminalImpl.imageLoader = l;
        Constructor<FontLoader> k = FontLoader.class.getDeclaredConstructor(HMITerminalImpl.class); k.setAccessible(true); HMITerminalImpl.fontLoader = k.newInstance(terminal);
    }
    static org.osgi.framework.BundleContext bundle() { return stand(org.osgi.framework.BundleContext.class, (p, m, v) -> m.getName().equals("createFilter") ? stand(m.getReturnType(), (q, k, w) -> nothing(k)) : nothing(m)); }

    static Composite root; static InitializationContext context;
    static void empty() throws Exception {
        root = new Composite(800, 480); Composite[] c = new Composite[32]; c[0] = root; int[] h = new int[32]; f(HWGManager.class, "rootComposite").set(manager, root); f(HWGManager.class, "containerComposites").set(manager, c); f(HWGManager.class, "containerHierarchy").set(manager, h);
        f(HWGManager.class, "permanentBitmaps").set(null, new Hashtable<>()); Screen s = blank(ScreenWidget.class); f(AbstractWidget.class, "terminal").set(s, terminal); context = new InitializationContext(terminal); context.setScreen(s); context.setCompositeID(0); f(HMITerminalImpl.class, "widgetRegistry").set(terminal, new WidgetRegistry());
        Method r = null; for (Method m : WidgetRegistry.class.getMethods()) if (m.getName().equals("newScreenConnected")) r = m; r.invoke(terminal.getWidgetRegistry(), s);
    }
    static int[] range(int a, int b) { int[] r = new int[b - a + 1]; for (int i = 0; i < r.length; i++) r[i] = a + i; return r; }
    static int[] cat(int[]... p) { int n = 0; for (int[] q : p) n += q.length; int[] r = new int[n]; n = 0; for (int[] q : p) { System.arraycopy(q, 0, r, n, q.length); n += q.length; } return r; }
    static final int[] LIST = cat(range(8081, 8106)), CAR = cat(range(68371, 68381), new int[] { 8092, 8093, 8094, 8095, 8047, 8047, 68358, 68358, 68358, 68358 }, range(8102, 8106));
    static void show(AbstractWidget w, int... colours) throws Exception { w.setColors(new int[][] { colours }); w.connected(context); draw(w); }
    static void draw(AbstractWidget w) throws Exception { RedrawContext c = terminal.getRedrawContext(); c.setColors((int[][]) f(AbstractWidget.class, "colors").get(w)); w.setCompositesDirty(true); w.render(c); }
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
        TextElement t = new Graphics().createTextElement(g, s, c.getColor(0)); t.setBaselinePos(align == 0 ? x : align == 1 ? x - t.getWidth() : x - t.getWidth() / 2, base); root.addDrawable(t, 90); }
    static Composite window(int alignment, int skWidth) throws Exception {
        BorderWidgetD4 b = new BorderWidgetD4(4, 0, 800, 396); b.setBitmaps(range(8010, 8045)); b.setAlignment(alignment); Method v = b.getClass().getDeclaredMethod("initLayoutVariables", Layout.class); v.setAccessible(true); v.invoke(b, terminal.getLayout()); f(b.getClass(), "isHelperBorder").setBoolean(b, true); f(b.getClass(), "skContentWidth").setInt(b, skWidth); f(b.getClass(), "openProgress").setFloat(b, 1f);
        f(AbstractWidget.class, "colors").set(b, new int[][] { { -16777216, -1, 0x4dffffff, -1 } }); b.connectForScreenshot(terminal, null, 0); f(b.getClass(), "openProgress").setFloat(b, 1f); draw(b); return root; }
    static void status() throws Exception { Bitmap b = manager.getBitmap(8848, 0, true, 0), t = manager.getBitmap(8849, 0, true, 0); for (int x = 4; x < 800; x++) { Composite c = new Composite(1, 51); c.addDrawable(b, 0); c.addDrawable(t, 1); b.setPosition(0, 4); c.setPosition(x, 429 + 2); root.addDrawable(c, 0); } }

    static BufferedImage picture(String name, String out) throws Exception {
        Method at = Composite.class.getMethod("at", float.class, float.class); BufferedImage i = new BufferedImage(800, 480, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 480; y++) for (int x = 0; x < 800; x++) { float[] c = (float[]) at.invoke(root, x + .5f, y + .5f); if (c != null) { int v = 0; for (int k = 0; k < 3; k++) v = v << 8 | Math.round(c[k] * c[3] * 255); i.setRGB(x, y, v); } }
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
        String[] n = { "Language", "Measurement units", "Speech dialogue system", "Audi smartphone interface", "Display brightness", "Factory settings" }; for (int i = 0; i < 6; i++) { text(136, 107 + 50 * i, n[i], false, 28, -1, 0); Bitmap b = Bitmaps.copy(manager.getBitmap(8108, 0, true, 0)); b.setPosition(722, 88 + 50 * i); root.addDrawable(b, 80); } }
    static final class Bitmaps { static Bitmap copy(Bitmap b) throws Exception { return new Graphics().createBitmap(b.getFormat(), b.from, 0); } }

    public static void main(String[] a) throws Exception {
        images = a[0]; System.setProperty("ImageRoot", images); System.setProperty("mmireskin.dir", a[2]); System.setProperty("mmireskin.tmp", a[3] + "/log"); String out = a[3], real = a.length > 4 ? a[4] : null; new File(out).mkdirs();
        unit(a[1]);
        radio(); BufferedImage r = picture("radio-stock", out); setup(); BufferedImage s = picture("setup-stock", out);
        if (real != null) {
            BufferedImage x = javax.imageio.ImageIO.read(new File(real, "radio-list.png")), y = javax.imageio.ImageIO.read(new File(real, "setup-mmi.png"));
            double[] d = { (differs(r, x, 300, 200, 570, 293) + differs(r, x, 660, 200, 800, 293)) / 2, differs(r, x, 16, 60, 130, 389), differs(r, x, 0, 50, 800, 72), differs(s, y, 590, 6, 622, 60), differs(s, y, 16, 50, 130, 392), differs(r, x, 130, 80, 330, 370) };
            System.out.printf("      Audi's look, difference from the real screens (of 255): row %.1f, scroll line %.1f, corners %.1f, tab %.1f, frame %.1f, text %.1f%n", d[0], d[1], d[2], d[3], d[4], d[5]);
            check("the stand-in draws Audi's look as the unit does", d[0] < 3 && d[1] < 3 && d[2] < 3 && d[3] < 6 && d[4] < 3); }
        for (int al : new int[] { 9, 10, 12, 13 }) { empty(); window(al, 150); bar(2, 1, 5, WHITE, false); picture("window" + al + "-stock", out); }
        empty(); bar(1, 1, 5, RED, true); picture("car-stock", out); empty(); bar(1, 2.6f, 5, GREEN); picture("tall-stock", out);

        Class<?> k = Class.forName("local.mmireskin.Skin"); Method put = k.getDeclaredMethod("put"), fonts = k.getDeclaredMethod("fonts", Object.class); put.setAccessible(true); fonts.setAccessible(true);
        Object old = HMITerminalImpl.imageLoader; File no = new File(a[2], "NOLOOK"); no.createNewFile(); put.invoke(null); no.delete();
        check("turned off: nothing is exchanged", HMITerminalImpl.imageLoader == old && terminal.getRedrawContext().getClass() == RedrawContext.class);
        String font = FontLoader.STANDARD_FONT_PLAIN; put.invoke(null); check("our font is not found: Audi's stays, the rest is ours", FontLoader.STANDARD_FONT_PLAIN.equals(font) && HMITerminalImpl.imageLoader != old);
        Graphics.folder(a[2]); fonts.invoke(null, terminal); Graphics.read.clear();
        check("our font", FontLoader.STANDARD_FONT_PLAIN.equals("MMI Reskin") && FontLoader.STANDARD_FONT_BOLD.equals("MMI Reskin Bold"));
        check("our loader and colours are in", HMITerminalImpl.imageLoader.getClass().getName().equals("local.mmireskin.Pictures") && terminal.getRedrawContext().getClass().getName().equals("local.mmireskin.Colours") && f(HWGManager.class, "imageLoader").get(manager) == HMITerminalImpl.imageLoader);
        radio(); BufferedImage q = picture("radio-ours", out); setup(); picture("setup-ours", out);
        check("every picture of it is ours", Graphics.read.stream().allMatch(p -> p.startsWith(a[2]) || p.endsWith("/default.png"))); if (bad > 0) Graphics.read.stream().filter(p -> !p.startsWith(a[2])).distinct().forEach(System.out::println);
        check("the row is where Audi's is", (q.getRGB(400, 223) >> 16 & 255) > 190 && (q.getRGB(400, 269) >> 16 & 255) > 190 && (q.getRGB(400, 246) >> 16 & 255) > 25 && (q.getRGB(400, 205) >> 16 & 255) < 3 && (q.getRGB(400, 287) >> 16 & 255) < 3);
        for (int al : new int[] { 9, 10, 12, 13 }) { empty(); window(al, 150); bar(2, 1, 5, WHITE, false); picture("window" + al + "-ours", out); }
        empty(); bar(1, 1, 5, RED, true); picture("car-ours", out); empty(); bar(1, 2.6f, 5, GREEN); picture("tall-ours", out);
        Graphics.fail = 8089; radio(); Bitmap b = manager.getBitmap(8089, 0, true, 0); check("a damaged picture: Audi's instead", b.from.startsWith(images)); Graphics.fail = -1;
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad == 0 ? 0 : 1);
    }
    static CursorBarWidgetD4 bar(int row, float rows, int lines, int accent) throws Exception { CursorBarWidgetD4 b = new CursorBarWidgetD4(45, 79, 735, 285); b.setBitmaps(LIST); b.setColors(new int[][] { { -16777216, accent, 0x4dffffff, -1 } }); b.connected(context); f(b.getClass(), "showCursor").setBoolean(b, true); b.setLineNumbers(lines); b.setPosition(row, rows, false); draw(b); return b; }
}
