package de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces;
public interface IEngine3DListener {
    void asyncException(int a, String b, int c);
    void initializationFinished();
    void screenshotStored(int a) throws Engine3DException;
    void screenTransitionFinished(int a, int b) throws Engine3DException;
    void renderingStarted(int a) throws Engine3DException;
    void menuScreenShotRemoved() throws Engine3DException;
    void log(String a) throws Engine3DException;
}
