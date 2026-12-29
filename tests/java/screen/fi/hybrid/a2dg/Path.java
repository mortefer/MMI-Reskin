package fi.hybrid.a2dg;
public final class Path extends fi.hybrid.hwg.Resource {
    final java.awt.geom.Path2D.Double p = new java.awt.geom.Path2D.Double();
    public Path(int a, int b) { }
    public void clear() { p.reset(); }
    public void dispose() { }
    public void appendLine(float a, float b, float c, float d) { p.append(new java.awt.geom.Line2D.Double(a, b, c, d), false); }
    public void appendEllipse(float cx, float cy, float w, float h) { p.append(new java.awt.geom.Ellipse2D.Double(cx - w / 2.0, cy - h / 2.0, w, h), false); }
}
