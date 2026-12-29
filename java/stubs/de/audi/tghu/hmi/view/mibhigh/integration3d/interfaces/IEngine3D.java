package de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces;
import de.audi.atip.log.LogChannel;
public interface IEngine3D {
    void initializeEngine(int a, boolean b, LogChannel c) throws Engine3DException;
    void setLastmode(int a) throws Engine3DException;
    void setGlobalValues(int[][] a) throws Engine3DException;
    void startViewInitialization() throws Engine3DException;
    void finishViewInitialization(int a) throws Engine3DException;
    void enterView(int a) throws Engine3DException;
    void startRendering(boolean a) throws Engine3DException;
    void stopRendering() throws Engine3DException;
    void exitView(int a) throws Engine3DException;
    void freeView(int a) throws Engine3DException;
    void setBoundingBox(int a, int b, int c, int d) throws Engine3DException;
    void setBoundingBoxEnabled(boolean a) throws Engine3DException;
    void printStatistic(int a) throws Engine3DException;
    void shutDownEngine() throws Engine3DException;
    void registerEngineListener(IEngine3DListener a) throws Engine3DException;
    void setLoadingGroup(int a, int[] b) throws Engine3DException;
    void freeLoadingGroup(int a) throws Engine3DException;
    void displayLoading(int a) throws Engine3DException;
    void storeMenuScreenshot(int a, int b, int c, int d, int e, int f, boolean g) throws Engine3DException;
    void setNight(boolean a) throws Engine3DException;
    void removeMenuScreenShot() throws Engine3DException;
    void setLanguage(String a) throws Engine3DException;
    void startBackgroundLoading(int a) throws Engine3DException;
    void printErrorDump() throws Engine3DException;
    boolean isRendering();
}
