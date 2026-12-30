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

    /* what the unit shows while it is off, asleep or in a workshop's hands */
    static final Set<Integer> DARK = new HashSet<>(Arrays.asList(1, 2, 3, 4, 27, 36, 61));
    static int part(AbstractWidget w, String name) { int n = w.getClass().getName().equals("local.mmireskin." + name) ? 1 : 0; if (w.getChildren() != null) for (Object x : w.getChildren()) n += part((AbstractWidget) x, name); return n; }

    static int[] frame(AbstractWidget w) throws Exception { if (w.getClass().getName().endsWith(".WizardWidget3D")) return (int[]) SkinCheck.f(AbstractWidget.class, "bitmapIndices").get(w); if (w.getChildren() != null) for (Object x : w.getChildren()) { int[] p = frame((AbstractWidget) x); if (p != null) return p; } return null; }

    /* the scenes the program knows: BEHIND in src/scene.c */
    static final Set<Integer> SCENES = new HashSet<>(Arrays.asList(9997, 9998, 9999, 10000, 10001, 10002, 10003, 10007, 10008, 10009, 10010, 10016));
    static int shade(AbstractWidget w) throws Exception { int[] p = (int[]) SkinCheck.f(AbstractWidget.class, "bitmapIndices").get(w); if (p != null && p.length > 0 && SCENES.contains(p[0]) && w.getWidth() == 796) return p[0]; int n = 0; if (w.getChildren() != null) for (Object x : w.getChildren()) if ((n = shade((AbstractWidget) x)) > 0) return n; return 0; }

    /** With our program there: nothing on the part for the shade, or only the rings of a round menu. */
    static boolean over(AbstractWidget w, int number) throws Exception { int want = number < 10000 ? number + 43 : 8047; int[] p = (int[]) SkinCheck.f(AbstractWidget.class, "bitmapIndices").get(w); if (w.getWidth() == 796 && w.getHeight() == 431 && p != null && p.length == 4 && p[0] == want) return true; if (w.getChildren() != null) for (Object x : w.getChildren()) if (over((AbstractWidget) x, number)) return true; return false; }

    /* A solid ground hides the car, as in the user's car with 0.26: Audi sets it before we hear of the screen. */
    static int black, type; static void black(ScreenWidget s) throws Exception { int own = SkinCheck.f(ScreenWidget.class, "clearColor").getInt(s); if (fi.hybrid.hwg.Graphics.ground != own || shade(s) > 0 && own != 0) black++; if (shade(s) > 0 && (s.getScreenType() == 4 || s.getScreenType() == 8)) type++; }

    static boolean scene(AbstractWidget w) {
        if (w.getClass().getName().equals("local.mmireskin.Scene")) return true;
        if (w.getChildren() != null) for (Object x : w.getChildren()) if (scene((AbstractWidget) x)) return true;
        return false; }

    /* Pop-ups (volume, messages) come to the same registry but are no ScreenWidget. 0.27 fell over the first one, and every list was Audi's again.
     * All of them here, over an open list with the car behind it: it stays ours, and the car goes on. */
    static void popups() throws Exception {
        Class<?> k = Class.forName("de.audi.tghu.tuner.hmi.mibhigh3d.TunerScreenFactory"); ScreenWidget list = null; Object o = SkinCheck.made(k); SkinCheck.f(k, "hmiService").set(null, AbstractWidget.hmiService);
        for (int i = 1; i < 40 && list == null; i++) { Class<?> bag; try { bag = Class.forName("de.audi.tghu.tuner.hmi.mibhigh3d.TunerScreenBag" + i); } catch (ClassNotFoundException e) { continue; }
            for (Method m : bag.getDeclaredMethods()) if (m.getParameterCount() == 2 && m.getParameterTypes()[0] == k && ScreenWidget.class.isAssignableFrom(m.getReturnType()) | de.audi.atip.hmi.view.Screen.class.isAssignableFrom(m.getReturnType())) { m.setAccessible(true); ScreenWidget x; try { x = (ScreenWidget) m.invoke(null, o, 0); } catch (InvocationTargetException e) { continue; } Field car = SkinCheck.f(Class.forName("local.mmireskin.Menu"), "car"); car.setBoolean(null, false); SkinCheck.connect(x); int number = shade(x); car.setBoolean(null, true); SkinCheck.connect(x); if (number > 0) { list = x; break; } } }
        SkinCheck.check("pop-ups: a radio list with the car behind it", list != null); over(list, "the list"); ScreenWidget play = null;
        for (int i = 1; i < 40 && play == null; i++) { Class<?> bag; try { bag = Class.forName("de.audi.tghu.tuner.hmi.mibhigh3d.TunerScreenBag" + i); } catch (ClassNotFoundException e) { continue; }
            for (Method m : bag.getDeclaredMethods()) if (play == null && m.getParameterCount() == 2 && m.getParameterTypes()[0] == k && de.audi.atip.hmi.view.Screen.class.isAssignableFrom(m.getReturnType())) { m.setAccessible(true); ScreenWidget x; try { x = (ScreenWidget) m.invoke(null, o, 0); } catch (InvocationTargetException e) { continue; } if (x.getID() == 10053) play = x; } }
        String audi = SkinCheck.places(play); SkinCheck.connect(play); SkinCheck.check("pop-ups: the playing station, with our places", !SkinCheck.places(play).equals(audi) && SkinCheck.shows().equals("2 10017")); over(play, "the playing station"); }
    /* 0.32 and before: a pop-up over the playing station gave its texts back to Audi, with the car still behind them. */
    static void over(ScreenWidget list, String what) throws Exception { String was = SkinCheck.places(list); String told = SkinCheck.shows(); int n = 0, kinds = 0, wrong = 0; Set<String> seen = new TreeSet<>(); StringBuilder not = new StringBuilder();
        for (String area : AREAS) { Class<?> c; try { c = Class.forName("de.audi.tghu." + area.toLowerCase() + ".hmi.mibhigh3d." + area + "ScreenFactory"); } catch (ClassNotFoundException e) { continue; }
            Method get = null; for (Method m : c.getDeclaredMethods()) if (m.getName().equals("getPartialPopup") && m.getParameterCount() == 3) get = m; if (get == null) continue; get.setAccessible(true); Object of = SkinCheck.made(c); SkinCheck.f(c, "hmiService").set(null, AbstractWidget.hmiService);
            for (int i = 0; i < 200; i++) { Object p; try { p = get.invoke(Modifier.isStatic(get.getModifiers()) ? null : of, 0, i, of); } catch (InvocationTargetException e) { not.append(area).append(i).append(' '); continue; } if (p == null) continue; n++; seen.add(p.getClass().getSimpleName());
                de.audi.atip.hmi.view.Screen q = (de.audi.atip.hmi.view.Screen) p; SkinCheck.terminal.getWidgetRegistry().newScreenConnected(q); boolean ok = SkinCheck.shows().equals(told) && fi.hybrid.hwg.Graphics.ground == 0; SkinCheck.terminal.getWidgetRegistry().screenDisconnected(q); ok &= SkinCheck.shows().equals(told) && told.startsWith("2 ") && SkinCheck.places(list).equals(was); if (!ok) wrong++; } }
        System.out.println("      " + n + " pop-ups, " + seen + ", could not be made here: " + not); SkinCheck.check("pop-ups: " + what + " below stays ours and the car goes on (" + wrong + " wrong)", n > 25 && wrong == 0); }

    public static void main(String[] a) throws Exception {
        SkinCheck.images = a[0]; System.setProperty("ImageRoot", a[0]); System.setProperty("mmireskin.dir", a[2]); System.setProperty("mmireskin.tmp", a[3] + "/log3"); System.setProperty("PCSIM_NO3D", "true"); SkinCheck.unit(a[1]);
        fi.hybrid.hwg.Graphics.folder(a[2]); Method put = Class.forName("local.mmireskin.Skin").getDeclaredMethod("put"); put.setAccessible(true); put.invoke(null); Field there = SkinCheck.f(Class.forName("local.mmireskin.Menu"), "car"); int wrong = 0; ScreenWidget last = null; int all = 0, live = 0, behind = 0, car = 0; List<String> not = new ArrayList<>(); int marks = 0, notes = 0;
        for (String area : AREAS) { String at = "de.audi.tghu." + area.toLowerCase() + ".hmi.mibhigh3d." + area + "Screen"; Class<?> k; try { k = Class.forName(at + "Factory"); } catch (ClassNotFoundException e) { System.out.println("      " + area + ": this unit has no such area"); continue; } int n = 0, b = 0;
            for (int i = 1; i < 40; i++) { Class<?> bag; try { bag = Class.forName(at + "Bag" + i); } catch (ClassNotFoundException e) { continue; }
                for (Method m : bag.getDeclaredMethods()) { if (m.getParameterCount() != 2 || m.getParameterTypes()[0] != k || !de.audi.atip.hmi.view.Screen.class.isAssignableFrom(m.getReturnType())) continue;
                    m.setAccessible(true); Object o = SkinCheck.made(k); SkinCheck.f(k, "hmiService").set(null, AbstractWidget.hmiService); ScreenWidget s; try { s = (ScreenWidget) m.invoke(null, o, 0); } catch (InvocationTargetException e) { not.add(m.getName()); continue; } n++;
                    there.setBoolean(null, false); boolean before = scene(s), own = s.getDisplayController() != null; SkinCheck.connect(s); black(s); if (s.getID() == 60138) { int[] p = frame(s); SkinCheck.check("drive select: Audi's frame round the mode that is set is still there", p != null && p[7] == 8236 && p[12] == 8241 && p[0] == 8047); } if (own) live++; if (own && area.equals("Car")) car++;
                    int r = part(s, "Marks"), t = part(s, "Note"); marks += r; notes += t; if (area.equals("Car") && r + t > 0) SkinCheck.check(m.getName() + ": the car's own menus have no room for icons", false); if (own && t > 0) SkinCheck.check(m.getName() + ": a card over what is alive", false);
                    if (s.getID() < 100 && DARK.contains(s.getID()) && scene(s)) SkinCheck.check(m.getName() + " has to stay dark", false);
                    int number = shade(s); there.setBoolean(null, true); SkinCheck.connect(s); if (number > 0 && (shade(s) > 0 || !over(s, number))) { wrong++; System.out.println("      " + m.getName() + ": our program draws the dark, and the picture is there too"); } if (fi.hybrid.hwg.Graphics.ground != 0 && number > 0) black++; String told = SkinCheck.shows(); boolean ours = number > 0;
                    if (ours ? !told.equals("2 " + number) || s.getDisplayController() == null || s.getDisplayController().getTargetContextID() != 99 || !SCENES.contains(number) : told.startsWith("2") && s.getID() != 10053) { wrong++; System.out.println("      " + m.getName() + " " + number + ": " + told); }
                    if (last != null) { SkinCheck.terminal.getWidgetRegistry().screenDisconnected(last); if (!SkinCheck.shows().equals(told)) { wrong++; System.out.println("      " + last.getID() + " closed after " + m.getName() + " opened: " + SkinCheck.shows()); } } last = s;
                    if (scene(s)) { b++; if (own || area.equals("Car") || before) SkinCheck.check(m.getName() + " " + s.getID() + ": what is alive below it is covered", false); } } }
            System.out.printf("      %-13s %4d screens, %4d with a picture of ours%n", area, n, b); all += n; behind += b; }
        popups();
        SkinCheck.check("every screen with a shade has our window behind it and the program is told which scene, all others not", wrong == 0);
        SkinCheck.check("nothing solid before the car, from the first time a screen opens (" + black + " wrong)", black == 0); SkinCheck.check("none of them is of a kind whose window list needs a model (" + type + ")", type == 0);
        SkinCheck.check("opened: " + all + " screens, " + live + " with something alive below them, " + car + " of those the car's", all > 1000 && live > 200 && car > 100 && behind > 300);
        SkinCheck.check("icons before the rows of " + marks + " menus, " + notes + " messages on a card", marks > 500 && notes > 200);
        System.out.println("      could not be opened here (" + not.size() + "): " + not); SkinCheck.check("few of those", not.size() < all / 20);
        String log = new String(Files.readAllBytes(Paths.get(a[3] + "/log3.java.log")), "UTF-8"); for (String l : log.split("\n")) if (l.contains("as Audi has it") || l.contains("Audi's places again") || l.contains("nothing behind screen")) SkinCheck.check(l, false);
        System.out.println(SkinCheck.bad == 0 ? "ALL OK" : SkinCheck.bad + " FAILED"); System.exit(SkinCheck.bad == 0 ? 0 : 1); }
}
