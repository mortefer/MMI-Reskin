package fi.hybrid.hwg;
import java.util.*;
public class Graphics {
    /** What is under everything that is drawn, until the next word: the unit clears with it before every picture. */
    public static int ground = -1;
    public void clear(int c) { ground = c; }
    public static final Map<String, java.awt.Font> FONTS = new HashMap<>(); public static final List<String> read = new ArrayList<>(); public static int fail = -1;
    /** The folders the unit was told of. As the unit's library does it: a font is known by the name in it and by its kind, 1 ITALIC and 2 BOLD, read from the word for it. */
    public static void folder(String d) throws Exception { for (java.io.File f : new java.io.File(d).listFiles()) if (f.getName().endsWith(".ttf")) FONTS.put(word(f, 1) + "/" + kind(word(f, 2)), java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, f)); }
    static int kind(String s) { s = s.toUpperCase(Locale.ROOT); return (s.contains("ITALIC") ? 1 : 0) | (s.contains("BOLD") ? 2 : 0); }
    static String word(java.io.File f, int id) throws Exception { java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(java.nio.file.Files.readAllBytes(f.toPath())); for (int i = 0; i < b.getShort(4); i++) if (b.getInt(12 + 16 * i) == 0x6e616d65) { int t = b.getInt(20 + 16 * i), n = b.getShort(t + 2), at = t + b.getShort(t + 4);
        for (int k = 0; k < n; k++) { int r = t + 6 + 12 * k; if (b.getShort(r) == 3 && b.getShort(r + 4) == 0x409 && b.getShort(r + 6) == id) return new String(b.array(), at + b.getShort(r + 10), b.getShort(r + 8), "UTF-16BE"); } } return ""; }
    public Font createFont(String n, int style, int size, int a, int b) { java.awt.Font f = FONTS.get(n + "/" + style); if (f == null) throw new IllegalArgumentException("unknown font file"); return new Font(f.deriveFont((float) size), n, style); }
    public Bitmap createBitmap(int f, String file, int flags) throws java.io.IOException { read.add(file); if (file.endsWith("/" + fail + ".png")) throw new java.io.IOException("damaged"); return Bitmap.read(f, file); }
    public Font createFont(String n, int style, int size) { return createFont(n, style, size, 0, 0); }
    public TextElement createTextElement(Font f, char[] s, int o, int n, int c) { return createTextElement(f, new String(s, o, n), c); }
    public TextElement createTextElementTruncateEllipsis(Font f, String s, int most, int c) { return createTextElement(f, TextElement.cut(f, s, most), c); }
    public Bitmap createBitmap(int f, int w, int h, int flags) { return new Bitmap(f, w, h); }
    public Composite createComposite(int w, int h) { return new Composite(w, h); }
    public TextElement createTextElement(Font f, String s, int c) { TextElement t = new TextElement(f, s); t.color = c; return t; }
    /** Pictures that were thrown away while a screen still shows them: in the car they are simply not there. */
    public static final Set<String> lost = new TreeSet<>();
    public void destroyDrawable(Drawable d) { if (d instanceof Bitmap) ((Bitmap) d).gone = true; }
    public int getAllocatedVidMem() { return 0; }
    public void allocationStats() { }
}
