import de.audi.tghu.hmi.view.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;

/**
 * Every screen of every area, as the interface builds it, handed to our registry (nothing is drawn). A screen that names
 * a layer of its own shows the map, a video or the live 3D car through what it leaves unpainted: we must put nothing
 * behind its parts. And no screen may make us fall back to Audi's look.
 *   EveryCheck <images> <fonts> <skin> <out>
 */
public final class EveryCheck {
    static final String[] AREAS = { "AddressBook", "Bluetooth", "Car", "Info", "Media", "Messaging", "Navi", "Online", "Phone", "PictureNav", "Settings", "System", "TerminalMode", "Tone", "Tuner" };

    static boolean scene(AbstractWidget w) {
        if (w.getClass().getName().equals("local.mmireskin.Scene")) return true;
        if (w.getChildren() != null) for (Object x : w.getChildren()) if (scene((AbstractWidget) x)) return true;
        return false; }

    public static void main(String[] a) throws Exception {
        SkinCheck.images = a[0]; System.setProperty("ImageRoot", a[0]); System.setProperty("mmireskin.dir", a[2]); System.setProperty("mmireskin.tmp", a[3] + "/log3"); System.setProperty("PCSIM_NO3D", "true"); SkinCheck.unit(a[1]);
        fi.hybrid.hwg.Graphics.folder(a[2]); Method put = Class.forName("local.mmireskin.Skin").getDeclaredMethod("put"); put.setAccessible(true); put.invoke(null); int all = 0, live = 0, behind = 0, car = 0; List<String> not = new ArrayList<>();
        for (String area : AREAS) { String at = "de.audi.tghu." + area.toLowerCase() + ".hmi.mibhigh3d." + area + "Screen"; Class<?> k = Class.forName(at + "Factory"); int n = 0, b = 0;
            for (int i = 1; i < 40; i++) { Class<?> bag; try { bag = Class.forName(at + "Bag" + i); } catch (ClassNotFoundException e) { continue; }
                for (Method m : bag.getDeclaredMethods()) { if (m.getParameterCount() != 2 || m.getParameterTypes()[0] != k || !de.audi.atip.hmi.view.Screen.class.isAssignableFrom(m.getReturnType())) continue;
                    m.setAccessible(true); Object o = SkinCheck.made(k); SkinCheck.f(k, "hmiService").set(null, AbstractWidget.hmiService); ScreenWidget s; try { s = (ScreenWidget) m.invoke(null, o, 0); } catch (InvocationTargetException e) { not.add(m.getName()); continue; } n++;
                    boolean before = scene(s), own = s.getDisplayController() != null; SkinCheck.terminal.getWidgetRegistry().newScreenConnected(s); if (own) live++; if (own && area.equals("Car")) car++;
                    if (scene(s)) { b++; if (own || area.equals("Car") || before) SkinCheck.check(m.getName() + " " + s.getID() + ": what is alive below it is covered", false); } } }
            System.out.printf("      %-13s %4d screens, %4d with a picture of ours%n", area, n, b); all += n; behind += b; }
        SkinCheck.check("opened: " + all + " screens, " + live + " with something alive below them, " + car + " of those the car's", all > 1000 && live > 200 && car > 100 && behind > 300);
        System.out.println("      could not be opened here (" + not.size() + "): " + not); SkinCheck.check("few of those", not.size() < all / 20);
        String log = new String(Files.readAllBytes(Paths.get(a[3] + "/log3.java.log")), "UTF-8"); for (String l : log.split("\n")) if (l.contains("as Audi has it") || l.contains("Audi's places again")) SkinCheck.check(l, false);
        System.out.println(SkinCheck.bad == 0 ? "ALL OK" : SkinCheck.bad + " FAILED"); System.exit(SkinCheck.bad == 0 ? 0 : 1); }
}
