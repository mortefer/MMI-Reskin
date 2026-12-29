package de.audi.tghu.hmi.view.mibhigh.integration3d.kanzi;

/**
 * MMI-Reskin: stands in for the stock class of this name, two methods that
 * write a line to the console. The stock menu uses it when it connects to its
 * 3D engine, once per start, which is the moment to start ours.
 */
public class KanziUtil {
    public static final boolean LOG_ENABLED = true;
    public static final boolean LOG_EXCEPTIONS = true;

    public static void log(String s) {
        System.out.println("KanziApplication.log: ".concat(String.valueOf(s)));
        try {
            local.mmireskin.Menu.start();
        } catch (Throwable t) {
            // the stock menu goes on without us
        }
    }

    public static void logException(Exception e) {
        e.printStackTrace();
    }
}
