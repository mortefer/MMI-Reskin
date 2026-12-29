package fi.hybrid.hwg;
import java.util.*;
public class Graphics {
    public static final Map<String, java.awt.Font> FONTS = new HashMap<>(); public static final List<String> read = new ArrayList<>(); public static int fail = -1;
    /** The folders the unit was told of. */
    public static void folder(String d) throws Exception { for (java.io.File f : new java.io.File(d).listFiles()) if (f.getName().endsWith(".ttf")) { java.awt.Font x = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, f); FONTS.put(x.getFamily(Locale.ROOT), x); } }
    public Font createFont(String n, int style, int size, int a, int b) { java.awt.Font f = FONTS.get(n); if (f == null) throw new IllegalArgumentException(n); return new Font(f.deriveFont((float) size), n, style); }
    public Bitmap createBitmap(int f, String file, int flags) throws java.io.IOException { read.add(file); if (file.endsWith("/" + fail + ".png")) throw new java.io.IOException("damaged"); return Bitmap.read(f, file); }
    public Bitmap createBitmap(int f, int w, int h, int flags) { return new Bitmap(f, w, h); }
    public Composite createComposite(int w, int h) { return new Composite(w, h); }
    public TextElement createTextElement(Font f, String s, int c) { TextElement t = new TextElement(f, s); t.color = c; return t; }
    public void destroyDrawable(Drawable d) { }
    public int getAllocatedVidMem() { return 0; }
    public void allocationStats() { }
}
