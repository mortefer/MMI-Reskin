package fi.hybrid.a2dg;
import fi.hybrid.hwg.Bitmap;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
/** Lines and shapes drawn by the interface itself: the scale of a knob, the needle, the mask of the ring. */
public final class Graphics2D extends fi.hybrid.hwg.Resource {
    private static final Graphics2D ONE = new Graphics2D(); private Bitmap to; private BufferedImage i; private java.awt.Graphics2D g; private Paint stroke, fill; private float width = 1; private final Transform t = new Transform();
    public static Graphics2D getInstance() { return ONE; }
    public void bindTarget(Bitmap b) { to = b; i = new BufferedImage(b.getWidth(), b.getHeight(), BufferedImage.TYPE_INT_ARGB); g = i.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE); }
    public void clear(int c) { g.setComposite(AlphaComposite.Src); g.setColor(new Color(c, true)); g.fillRect(0, 0, i.getWidth(), i.getHeight()); g.setComposite(AlphaComposite.SrcOver); }
    public void releaseTarget() { to.drawn(i); g.dispose(); }
    public void setStroke(Paint p) { stroke = p; } public void setFill(Paint p) { fill = p; } public void setStrokeWidth(float w) { width = w; }
    public void setStrokeCapStyle(int s) { } public void setStrokeLineJoinStyle(int s) { } public void setRenderingQuality(int q) { }
    public Transform getTransform() { return t; }
    public void strokePath(Path p) { g.setTransform(t.t); g.setColor(new Color(stroke.c, true)); g.setStroke(new BasicStroke(width)); g.draw(p.shape()); }
    public void fillPath(Path p) { g.setTransform(t.t); g.setColor(new Color(fill.c, true)); g.fill(p.shape()); }
    public void fillAndStrokePath(Path p) { fillPath(p); strokePath(p); }
}
