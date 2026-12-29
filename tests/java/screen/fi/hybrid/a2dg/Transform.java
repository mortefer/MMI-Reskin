package fi.hybrid.a2dg;
import java.awt.geom.AffineTransform;
public class Transform extends fi.hybrid.hwg.Resource {
    final AffineTransform t = new AffineTransform();
    public void setIdentity() { t.setToIdentity(); }
    public void translate(float x, float y) { t.translate(x, y); }
    public void rotate(float a) { t.rotate(Math.toRadians(a)); }
    public void scale(float x, float y) { t.scale(x, y); }
    public void dispose() { }
}
