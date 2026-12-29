package fi.hybrid.a2dg;
import java.awt.*;
import java.awt.image.BufferedImage;
public final class Graphics2D extends fi.hybrid.hwg.Resource {
    private static final Graphics2D ONE = new Graphics2D(); private fi.hybrid.hwg.Bitmap to; private final Transform t = new Transform(); private float width = 1;
    public static Graphics2D getInstance() { return ONE; }
    public void bindTarget(fi.hybrid.hwg.Bitmap b) { to = b; }
    public void releaseTarget() { to = null; }
    public void clear(int c) { }
    public Transform getTransform() { return t; }
    public void setStrokeWidth(float w) { width = w; }
    public void setStroke(Paint p) { }
    public void strokePath(Path p) {
        BufferedImage i = new BufferedImage(to.w, to.h, BufferedImage.TYPE_BYTE_GRAY); java.awt.Graphics2D g = i.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setTransform(t.t); g.setStroke(new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER)); g.setColor(Color.WHITE); g.draw(p.p); g.dispose(); to.fill(i);
    }
}
