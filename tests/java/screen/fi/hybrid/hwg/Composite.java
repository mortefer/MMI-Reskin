package fi.hybrid.hwg;
import java.util.*;
public class Composite extends Drawable {
    final int w, h; int mod = -1; Bitmap mask; final List<Drawable> in = new ArrayList<>(); final Map<Drawable, Integer> depth = new HashMap<>();
    public Composite(int w, int h) { this.w = w; this.h = h; }
    static void tint(float[] c, int m) { if (m == -1) return; c[0] *= (m >> 16 & 255) / 255f; c[1] *= (m >> 8 & 255) / 255f; c[2] *= (m & 255) / 255f; c[3] *= (m >>> 24) / 255f; }
    public int getWidth() { return w; }
    private boolean group; public boolean isGroupOpacityModeEnabled() { return group; }
    public void setGroupOpacityModeEnabled(boolean b) { group = b; }
    public int getHeight() { return h; }
    /** The lower number is in front: Audi's text has 60, the row behind it 65. */
    public boolean addDrawable(Drawable d, int z) { in.remove(d); depth.put(d, z); int i = 0; while (i < in.size() && depth.get(in.get(i)) >= z) i++; in.add(i, d); return true; }
    public boolean removeDrawable(Drawable d) { return in.remove(d); }
    public void clearDrawables() { in.clear(); }
    public Drawable[] getAllDrawables() { return in.toArray(new Drawable[0]); }
    public void setMask(Bitmap b) { mask = b; }
    public void setModulateColor(int c) { mod = c; }
    public int getModulateColor() { return mod; }
    public float[] at(float px, float py) {
        if (px < 0 || py < 0 || px >= w || py >= h) return null; float r = 0, g = 0, b = 0, a = 0;
        for (Drawable d : in) { float[] c = d.seen(px, py); if (c == null) continue; float k = c[3] * d.opacity; if (k <= 0) continue; float o = k + a * (1 - k); r = (c[0] * k + r * a * (1 - k)) / o; g = (c[1] * k + g * a * (1 - k)) / o; b = (c[2] * k + b * a * (1 - k)) / o; a = o; }
        if (a == 0) return null; if (mask != null) { float[] m = mask.seen(px, py); a *= m == null ? 0 : m[3]; }
        float[] c = { r, g, b, a }; tint(c, mod); return c;
    }
}
