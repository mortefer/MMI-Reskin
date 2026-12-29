package fi.hybrid.hwg;
public abstract class Drawable extends Resource {
    int x, y, z; float sx = 1, sy = 1, opacity = 1;
    public void setPosition(int a, int b) { x = a; y = b; }
    public int getPosX() { return x; }
    public int getPosY() { return y; }
    public void setScale(float a, float b) { sx = a; sy = b; }
    public float getScaleX() { return sx; }
    public float getScaleY() { return sy; }
    public void setRotation(float r, int a, int b) { }
    public void enableFade(boolean b) { }
    public void setFadeOutRamp(int a, int b) { }
    public void setOpacity(float o) { opacity = o; }
    public float getOpacity() { return opacity; }
    /** Its own colour and how solid it is at a place inside it: r g b a, 0..1, or null. */
    abstract float[] at(float px, float py);
}
