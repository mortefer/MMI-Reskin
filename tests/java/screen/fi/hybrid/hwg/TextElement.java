package fi.hybrid.hwg;
import java.awt.image.BufferedImage;
public class TextElement extends Drawable {
    Font font; String s; int color = -1, w; BufferedImage i;
    TextElement(Font f, String s) { font = f; this.s = s; w = f.stringWidth(s); }
    public void setString(String t) { s = t; w = font.stringWidth(t); i = null; }
    public void setString(char[] c, int o, int n) { setString(new String(c, o, n)); }
    public void setStringTruncateEllipsis(String t, int most) { setString(cut(font, t, most)); }
    static String cut(Font f, String t, int most) { if (f.stringWidth(t) <= most) return t; int n = t.length(); while (n > 0 && f.stringWidth(t.substring(0, n) + "...") > most) n--; return t.substring(0, n) + "..."; }
    public void setFont(Font f) { font = f; setString(s); }
    public void setColor(int c) { color = c; }
    public int getColor() { return color; }
    public int getWidth() { return w; }
    public Font getFont() { return font; }
    public void setBaselinePos(int a, int b) { x = a; y = b; }
    float[] at(float px, float py) {
        if (i == null) { i = new BufferedImage(w + 8, 120, BufferedImage.TYPE_BYTE_GRAY); java.awt.Graphics2D g = i.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON); g.setRenderingHint(java.awt.RenderingHints.KEY_FRACTIONALMETRICS, java.awt.RenderingHints.VALUE_FRACTIONALMETRICS_ON); g.setFont(font.f); g.drawString(s, 4, 80); g.dispose(); }
        int a = (int) Math.floor(px) + 4, b = (int) Math.floor(py) + 80; if (a < 0 || b < 0 || a >= i.getWidth() || b >= 120) return null;
        float v = i.getRaster().getSample(a, b, 0) / 255f; return v == 0 ? null : new float[] { (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, v * (color >>> 24) / 255f };
    }
}
