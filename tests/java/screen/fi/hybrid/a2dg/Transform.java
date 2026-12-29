package fi.hybrid.a2dg;
public class Transform extends fi.hybrid.hwg.Resource { final java.awt.geom.AffineTransform t = new java.awt.geom.AffineTransform(); public void setIdentity() { t.setToIdentity(); } public void translate(float a, float b) { t.translate(a, b); } }
