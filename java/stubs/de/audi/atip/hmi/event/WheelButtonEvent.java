package de.audi.atip.hmi.event;
public class WheelButtonEvent extends KeyEvent {
    public static final int RIGHTTURN = 0, LEFTTURN = 1;
    public int getDirection() { return 0; }
    public int getClickCount() { return 0; }
}
