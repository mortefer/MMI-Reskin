package de.audi.tghu.hmi.view;
import de.audi.atip.hmi.event.*;
public abstract class AbstractWidget {
    public abstract void render(RedrawContext c);
    public void keyPressed(KeyEvent e) { }
    public void keyReleased(KeyEvent e) { }
    public void keyTurned(WheelButtonEvent e) { }
    public void keyMoved(JoystickEvent e) { }
    public void touchPadPressed(TouchEvent e) { }
    public void touchPadReleased(TouchEvent e) { }
    public void touchPadPositionMoved(TouchEvent e) { }
    public void touchPadPalmRecognized(TouchEvent e) { }
    public void touchPadCharactersRecognized(TouchEvent e) { }
    protected HMITerminalImpl terminal;
    protected fi.hybrid.hwg.Bitmap getBitmap(int n) { return null; }
    public boolean isLtr() { return true; }
    public boolean isOnScreen() { return false; }
    public void setOpacity(float f) { }
    public void disconnecting() { }
    public void triggerRepaint() { }
    public int getParentCompositeID() { return 0; }
    public int getWidth() { return 0; }
    public void setBounds(int x, int y, int w, int h) { }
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
