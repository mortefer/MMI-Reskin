package fi.hybrid.hwg;
import java.awt.image.*;
public class Bitmap extends Drawable {
    public String from = ""; public final int format, w, h; final float[] g; int mod = -1;       /* four values a dot */
    public Bitmap(int f, int w, int h) { format = f; this.w = w; this.h = h; g = new float[w * h * 4]; }
    /** As the library does it: 3 = only how solid, in the colour asked for; 5 = grey and how solid; 1 = as it is. */
    static Bitmap read(int f, String file) throws java.io.IOException {
        BufferedImage i = javax.imageio.ImageIO.read(new java.io.File(file)); if (i == null) throw new java.io.IOException(file);
        Bitmap b = new Bitmap(f, i.getWidth(), i.getHeight()); b.from = file; Raster r = i.getRaster(); int n = r.getNumBands(); float[] p = new float[4];
        if (f == 3 && n != 1 || f == 5 && n != 2 || f == 1 && i.getColorModel() instanceof ComponentColorModel && n < 3) throw new java.io.IOException(file + ": " + n + " layers, asked for as kind " + f);
        for (int y = 0, k = 0; y < b.h; y++) for (int x = 0; x < b.w; x++, k += 4) {
            if (n <= 2) { r.getPixel(x, y, p); b.g[k] = b.g[k + 1] = b.g[k + 2] = f == 3 ? 1 : p[0] / 255; b.g[k + 3] = f == 3 ? p[0] / 255 : n == 2 ? p[1] / 255 : 1; }
            else { int c = i.getRGB(x, y); b.g[k] = (c >> 16 & 255) / 255f; b.g[k + 1] = (c >> 8 & 255) / 255f; b.g[k + 2] = (c & 255) / 255f; b.g[k + 3] = (c >>> 24) / 255f; } }
        return b;
    }
    public void fill(BufferedImage i) { for (int y = 0, k = 0; y < h; y++) for (int x = 0; x < w; x++, k += 4) { g[k] = g[k + 1] = g[k + 2] = 1; g[k + 3] = Math.max(g[k + 3], i.getRaster().getSample(x, y, 0) / 255f); } }
    /** The interface drew on it. */
    public void drawn(BufferedImage i) { for (int y = 0, k = 0; y < h; y++) for (int x = 0; x < w; x++, k += 4) { int c = i.getRGB(x, y); g[k] = format == 3 ? 1 : (c >> 16 & 255) / 255f; g[k + 1] = format == 3 ? 1 : (c >> 8 & 255) / 255f; g[k + 2] = format == 3 ? 1 : (c & 255) / 255f; g[k + 3] = (format == 3 ? c >> 16 & 255 : c >>> 24) / 255f; } }
    boolean mirror; float first, fall; public void setMirror(int gap, float a, float b) { first = a; fall = b; } public void enableMirror(boolean b) { mirror = b; }
    public int getWidth() { return w; }
    public int getHeight() { return h; }
    public void initTiling(int a, int b) { }
    public void setTiling(int a, int b) { }
    public int getFormat() { return format; }
    public void setModulateColor(int c) { mod = c; }
    public int getModulateColor() { return mod; }
    boolean gone; float[] at(float px, float py) { if (gone) { Graphics.lost.add(from); return null; } int a = (int) Math.floor(px), b = (int) Math.floor(py); if (a < 0 || b < 0 || a >= w || b >= (mirror ? 2 * h : h)) return null; float seen = 1; if (b >= h) { seen = Math.max(0, first * (1 - (b - h) / (.45f * h))); b = 2 * h - 1 - b; } int k = (b * w + a) * 4; float[] c = { g[k], g[k + 1], g[k + 2], g[k + 3] }; c[3] *= seen; Composite.tint(c, mod); return c; }
}
