import java.awt.image.BufferedImage;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;

/** The stations' logos: every station of the file finds its own logo or none, every picture can be read, and a missing or damaged file is no harm. */
public class LogosCheck {
    static int bad; static Class<?> k; static byte[] all; static int stations, logos;
    static void check(String what, boolean ok) { System.out.println((ok ? "ok    " : "FAIL  ") + what); if (!ok) bad++; }
    static int number(int p) { return java.nio.ByteBuffer.wrap(all).getInt(p); }
    static int two(int p) { return java.nio.ByteBuffer.wrap(all).getShort(p) & 0xffff; }
    static Object call(String m, Class<?>[] t, Object... v) throws Exception { Method x = k.getDeclaredMethod(m, t); x.setAccessible(true); return x.invoke(null, v); }
    static int find(int pi, long khz, String n) throws Exception { return (Integer) call("find", new Class<?>[] { int.class, long.class, String.class }, pi, khz, n); }
    static boolean load() { try { call("load", new Class<?>[0]); return true; } catch (Exception e) { return false; } }
    static void head(Object v) throws Exception { Field f = k.getDeclaredField("head"); f.setAccessible(true); f.set(null, v); Field g = k.getDeclaredField("known"); g.setAccessible(true); ((Map<?, ?>) g.get(null)).clear(); }

    public static void main(String[] a) throws Exception {
        System.setProperty("mmireskin.dir", a[0]); System.setProperty("mmireskin.tmp", a[1] + "/logos"); Path file = Paths.get(a[0], "logos.bin");
        k = Class.forName("local.mmireskin.Logos"); all = Files.readAllBytes(file); stations = number(4); logos = number(8);
        check("the file is read", load());
        String[] how = { "code, name, frequency", "code and name, other frequency", "code and frequency, a song's title as name", "name and frequency, no code yet", "code only", "frequency only" };
        for (int h = 0; h < how.length; h++) {
            int right = 0, none = 0, wrong = 0, asked = 0; String first = "";
            for (int i = 0; i < stations; i++) {
                int p = 12 + 16 * i, code = two(p), f = two(p + 2), logo = two(p + 14); String n = new String(all, p + 6, 8, "ISO-8859-1").replace("\0", "");
                if (code == 0 && h != 0 && h != 3 && h != 5) continue;
                int got = find(h == 3 || h == 5 ? 0 : code, h == 1 || h == 4 ? 60000 : f * 100L, h == 2 || h > 3 ? "Zq#" : n); asked++;
                if (got == logo) right++; else if (got < 0) none++; else { wrong++; if (first.length() == 0) first = Integer.toHexString(code) + " " + f + " " + n + " got " + got + " not " + logo; }
            }
            System.out.printf("      %-45s asked %5d  right %5d  none %5d  another %d %s%n", how[h], asked, right, none, wrong, first);
            check(h < 4 ? "never another station's logo" : "not enough to go by: none", wrong == 0 && (h < 4 || right == 0));
        }
        check("no name, no code: none", find(0, 0, null) == -1 && find(0, 95500, "") == -1 && find(0xffff, 0, "?") == -1);
        long t = System.nanoTime(); int read = 0, colour = 0;
        for (int l = 0; l < logos; l += 2) for (int large = 0; large < 2; large++) {
            BufferedImage b = javax.imageio.ImageIO.read(new File((String) call("picture", new Class<?>[] { int.class, boolean.class }, l, large == 1)));
            if (b != null && b.getWidth() == (large == 1 ? 112 : 42) && b.getHeight() == b.getWidth() && b.getColorModel().hasAlpha() && b.getColorModel().getNumComponents() == 4) read++;
            if (b != null && (b.getRGB(b.getWidth() / 2, 3) >>> 24) > 200) colour++;
        }
        int want = 2 * ((logos + 1) / 2); System.out.printf("      %d pictures in %d ms%n", want, (System.nanoTime() - t) / 1000000); check("every second logo is a plain RGBA picture, small and large", read == want && colour == want);
        int c = two(12); long khz = two(14) * 100L; String name = new String(all, 18, 8, "ISO-8859-1").replace("\0", "");        /* the first one of the file */
        head(null); Files.write(file, Arrays.copyOf(all, all.length - 1000)); check("cut short: refused, no logos", !load() && find(c, khz, name) == -1);
        Files.write(file, new byte[5]); check("nearly empty: refused, no logos", !load() && find(c, khz, name) == -1);
        Files.delete(file); check("missing: refused, no logos", !load() && find(c, khz, name) == -1);
        byte[] broken = all.clone(); Arrays.fill(broken, 12 + 16 * stations + 4 * (2 * logos + 1), broken.length, (byte) 7); Files.write(file, broken); boolean threw = false; load();
        try { call("picture", new Class<?>[] { int.class, boolean.class }, 5, true); } catch (InvocationTargetException e) { threw = e.getCause() instanceof Exception; } check("a damaged picture: an exception that Pictures catches", threw);
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); System.exit(bad == 0 ? 0 : 1);
    }
}
