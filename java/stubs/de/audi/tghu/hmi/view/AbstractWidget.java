package de.audi.tghu.hmi.view;
public abstract class AbstractWidget {
    public boolean isInvalid() { return false; }
    public void setCompositesDirty(boolean b) { }
    public void setBitmaps(int[] n) { }
    public void setDepth(int n) { }
    public boolean isVisible() { return false; }
    public void setVisible(boolean b) { }
    public boolean isEnabled() { return false; }
    public int getX() { return 0; }
    public int getY() { return 0; }
    public void setX(int n) { }
    public void setY(int n) { }
}
