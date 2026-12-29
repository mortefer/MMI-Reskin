package fi.hybrid.a2dg;
import java.awt.Shape;
import java.awt.geom.*;
import java.util.*;
public final class Path extends fi.hybrid.hwg.Resource {
    private final List<Byte> cmds = new ArrayList<>(); private final List<Float> at = new ArrayList<>(); private final Path2D more = new Path2D.Float();
    public Path(int a, int b) { }
    public void clear() { cmds.clear(); at.clear(); more.reset(); }
    public void append(byte[] c, float[] p) { for (byte b : c) cmds.add(b); for (float f : p) at.add(f); }
    public void modify(int from, int n, float[] p, int o) { for (int i = 0; i < 2 * n; i++) at.set(2 * from + i, p[o + i]); }
    public void appendLine(float a, float b, float c, float d) { more.append(new Line2D.Float(a, b, c, d), false); }
    public void appendEllipse(float x, float y, float w, float h) { more.append(new Ellipse2D.Float(x - w / 2, y - h / 2, w, h), false); }
    public void appendPolygon(float[] p, boolean close) { more.moveTo(p[0], p[1]); for (int i = 2; i < p.length; i += 2) more.lineTo(p[i], p[i + 1]); if (close) more.closePath(); }
    public void appendRectangle(float x, float y, float w, float h) { more.append(new Rectangle2D.Float(x, y, w, h), false); }
    Shape shape() { Path2D q = new Path2D.Float(more); int k = 0; for (byte b : cmds) switch (b) { case 0: q.closePath(); break; case 2: q.moveTo(at.get(k++), at.get(k++)); break; case 4: q.lineTo(at.get(k++), at.get(k++)); break; case 12: q.curveTo(at.get(k++), at.get(k++), at.get(k++), at.get(k++), at.get(k++), at.get(k++)); break; default: throw new IllegalStateException("path " + b); } return q; }
    private double[][] points() { List<double[]> l = new ArrayList<>(); double[] c = new double[6]; for (PathIterator i = shape().getPathIterator(null, .05); !i.isDone(); i.next()) if (i.currentSegment(c) != PathIterator.SEG_CLOSE) l.add(new double[] { c[0], c[1] }); return l.toArray(new double[0][]); }
    public float getLength() { double s = 0; double[][] p = points(); for (int i = 1; i < p.length; i++) s += Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]); return (float) s; }
    public void getPointAndTangentOnPath(float d, float[] o, float[] t) { double[][] p = points(); double s = 0; for (int i = 1; i < p.length; i++) { double x = p[i][0] - p[i - 1][0], y = p[i][1] - p[i - 1][1], l = Math.hypot(x, y); if (s + l >= d || i == p.length - 1) { double u = l == 0 ? 0 : (d - s) / l; o[0] = (float) (p[i - 1][0] + u * x); o[1] = (float) (p[i - 1][1] + u * y); if (t != null) { t[0] = (float) x; t[1] = (float) y; } return; } s += l; } }
    public void dispose() { }
}
