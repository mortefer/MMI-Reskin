package fi.hybrid.hwg;
public abstract class Drawable extends Resource {
    int x, y, z; float sx = 1, sy = 1, opacity = 1;
    public void setPosition(int a, int b) { x = a; y = b; }
    public int getPosX() { return x; }
    public int getPosY() { return y; }
    public void setScale(float a, float b) { sx = a; sy = b; }
    public float getScaleX() { return sx; }
    public float getScaleY() { return sy; }
    float turn; int tx, ty; public void setRotation(float r, int a, int b) { turn = r; tx = a; ty = b; }
    public void enableFade(boolean b) { }
    public void setFadeOutRamp(int a, int b) { }
    public float getRotationAngle() { return turn; }
    public void enableShadow(boolean b) { }
    public void setShadowColor(int c) { }
    public void setShadowIntensity(float f) { }
    public void setShadowOffset(float a, float b) { }
    public void setOpacity(float o) { opacity = o; }
    public float getOpacity() { return opacity; }
    /** What it shows at a place of the one it is in. */
    float[] seen(float px, float py) { float u = (px - x) / sx, v = (py - y) / sy; if (turn != 0) { double c = Math.cos(Math.toRadians(turn)), s = Math.sin(Math.toRadians(turn)); float a = u - tx, b = v - ty; u = (float) (a * c + b * s) + tx; v = (float) (b * c - a * s) + ty; } return at(u, v); }
    /** Its own colour and how solid it is at a place inside it: r g b a, 0..1, or null. */
    abstract float[] at(float px, float py);
}
