package local.mmireskin;

import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.Engine3DException;
import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.IEngine3D;
import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.IEngine3DListener;

/** MMI-Reskin: the 3D engine as the menu's screens see it. Every call goes on unchanged; Menu is told of some. */
final class Engine implements IEngine3D {
    private final IEngine3D next;

    Engine(IEngine3D next) {
        this.next = next;
    }

    public void initializeEngine(int a, boolean b, de.audi.atip.log.LogChannel c) throws Engine3DException {
        this.next.initializeEngine(a, b, c);
    }

    public void setLastmode(int a) throws Engine3DException {
        this.next.setLastmode(a);
    }

    public void setGlobalValues(int[][] a) throws Engine3DException {
        this.next.setGlobalValues(a);
    }

    public void startViewInitialization() throws Engine3DException {
        this.next.startViewInitialization();
    }

    public void finishViewInitialization(int a) throws Engine3DException {
        this.next.finishViewInitialization(a);
    }

    public void enterView(int a) throws Engine3DException {
        try {
            Menu.enter(a);
        } catch (Throwable ignored) {
            // the menu comes first
        }
        this.next.enterView(a);
    }

    public void startRendering(boolean a) throws Engine3DException {
        this.next.startRendering(a);
    }

    public void stopRendering() throws Engine3DException {
        try {
            this.next.stopRendering();
        } catch (Engine3DException e) {
            Menu.left();                                /* the menu closes, and then nobody calls exitView */
            throw e;
        }
    }

    public void exitView(int a) throws Engine3DException {
        try {
            Menu.exit(a);
        } catch (Throwable ignored) {
            // the menu comes first
        }
        this.next.exitView(a);
    }

    public void freeView(int a) throws Engine3DException {
        this.next.freeView(a);
    }

    public void setBoundingBox(int a, int b, int c, int d) throws Engine3DException {
        this.next.setBoundingBox(a, b, c, d);
    }

    public void setBoundingBoxEnabled(boolean a) throws Engine3DException {
        this.next.setBoundingBoxEnabled(a);
    }

    public void printStatistic(int a) throws Engine3DException {
        this.next.printStatistic(a);
    }

    public void shutDownEngine() throws Engine3DException {
        this.next.shutDownEngine();
    }

    public void registerEngineListener(IEngine3DListener a) throws Engine3DException {
        this.next.registerEngineListener(a);
    }

    public void setLoadingGroup(int a, int[] b) throws Engine3DException {
        this.next.setLoadingGroup(a, b);
    }

    public void freeLoadingGroup(int a) throws Engine3DException {
        this.next.freeLoadingGroup(a);
    }

    public void displayLoading(int a) throws Engine3DException {
        this.next.displayLoading(a);
    }

    public void storeMenuScreenshot(int a, int b, int c, int d, int e, int f, boolean g) throws Engine3DException {
        this.next.storeMenuScreenshot(a, b, c, d, e, f, g);
    }

    public void setNight(boolean a) throws Engine3DException {
        this.next.setNight(a);
        try {
            Menu.night(a);
        } catch (Throwable ignored) {
            // the menu comes first
        }
    }

    public void removeMenuScreenShot() throws Engine3DException {
        this.next.removeMenuScreenShot();
    }

    public void setLanguage(String a) throws Engine3DException {
        this.next.setLanguage(a);
    }

    public void startBackgroundLoading(int a) throws Engine3DException {
        this.next.startBackgroundLoading(a);
    }

    public void printErrorDump() throws Engine3DException {
        this.next.printErrorDump();
    }

    public boolean isRendering() {
        return this.next.isRendering();
    }
}
