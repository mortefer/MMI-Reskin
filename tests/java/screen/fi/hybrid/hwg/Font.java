package fi.hybrid.hwg;
public class Font extends Resource {
    public final java.awt.Font f; final String name; final int style;
    Font(java.awt.Font f, String n, int s) { this.f = f; name = n; style = s; }
    public String getName() { return name; }
    public int getStyle() { return style; }
    public int getSize() { return f.getSize(); }
    static final java.awt.font.FontRenderContext K = new java.awt.font.FontRenderContext(null, true, true);
    public int stringWidth(String s) { return (int) Math.ceil(f.getStringBounds(s, K).getWidth()); }
    public int charWidth(char c) { return stringWidth(String.valueOf(c)); }
    public int charsWidth(char[] c, int o, int n) { return stringWidth(new String(c, o, n)); }
    public int getAscent() { return Math.round(f.getLineMetrics("X", K).getAscent()); }
    public int getDescent() { return Math.round(f.getLineMetrics("X", K).getDescent()); }
    public int getHeight() { return getAscent() + getDescent(); }
}
