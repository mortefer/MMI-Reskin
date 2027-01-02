package local.mmireskin;

import java.io.RandomAccessFile;
import java.lang.reflect.Method;
import org.dsi.ifc.base.DSIBase;
import org.dsi.ifc.base.DSIListener;
import org.dsi.ifc.carvehiclestates.*;
import org.dsi.ifc.generalvehiclestates.*;
import org.dsi.ifc.global.CarBCSpeed;
import org.dsi.ifc.global.CarViewOption;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;

/**
 * What the real car does just now, for mmi3d (0.42): which of its lights are on, and whether it stands or moves.
 *
 * Audi's interface gets these from the car already; we ask to be told too, as its own parts do, and only once Audi's has
 * started the service. Nothing is ever sent to the car. Asked for is only what is used: the same service also knows the
 * car's number, which is never to be asked for.
 *
 * mmi3d reads it from a small file, one line: LR1 number lights pace END number. lights: a bit for each, -1 while the car
 * has not told; PART with it: only low beam and reverse are known, from the other service, and only what is on is said (the
 * owner's car, 2027-01-02: it has none of the lights in the first one). pace: 0 stands, 1 to 6 in steps of 10 km/h, more is the same as 6; -1 not known. The log never says how fast.
 */
final class Real implements DSICarVehicleStatesListener, DSIGeneralVehicleStatesListener, Runnable {
    static final int DAY = 1, LOW = 2, HIGH = 4, LEFT = 8, RIGHT = 16, BRAKE = 64, BACK = 128, FOG = 256, FOGBACK = 512, PART = 4096;
    private static final String[] NAMES = {"daytime light", "low beam", "high beam", "left signal", "right signal", "", "brake light", "reverse", "front fog light",
        "rear fog light"};
    private static final String CAR = "org.dsi.ifc.carvehiclestates.DSICarVehicleStates", MORE = "org.dsi.ifc.generalvehiclestates.DSIGeneralVehicleStates";
    private static final int[] CAR_ASKED = {13, 14, 15}, MORE_ASKED = {5, 16, 20, 22};     /* what is there, speed, lights; low beam, day or night, reverse gear, standing */
    private static final int VALID = 1, THERE = 2, MPH = 1, GEAR_R = 2, PACES = 6, SIZE = 48;
    private static final int LOOKS = 20;                /* of 150 ms, from one look for the services to the next */
    private static final int MOST = 30;                 /* lines in the log */

    private static Real it;
    private static boolean off;
    private static int looks, lines;
    private static BundleContext services;
    private final Object[] from = new Object[2];        /* the services we have asked */
    private final ServiceReference[] refs = new ServiceReference[2];

    /* guarded by this */
    private int lights, seen, options = -1, pace = -1, standing = -1, blinks, lows, nights;
    private boolean told, reverse, dim, dimTold, night, nightTold;
    private int newLights = -1, newPace = -1;
    private boolean fresh;

    private Real() {
    }

    /** Again and again from our own thread; from the moment the program is there. */
    static void look(boolean there) {
        if (off || (it == null && !there) || looks-- > 0) {
            return;
        }
        looks = LOOKS;
        try {
            if (it == null) {
                Object f = Menu.field(Menu.WIDGET, "framework").get(null);
                Method m = Menu.method(f, "getBundleCxt", new Class[0]);
                services = (BundleContext) m.invoke(f, new Object[0]);
                if (services == null) {
                    return;
                }
                it = new Real();
                Thread t = new Thread(it, "MmiReskinCar");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY + 1);
                t.start();
            }
            it.ask(0, CAR, CAR_ASKED);
            it.ask(1, MORE, MORE_ASKED);
        } catch (Throwable e) {
            off = true;
            Menu.log("the car's lights cannot be read", e);
        }
    }

    /** A service may go and come again: then it has forgotten us. */
    private void ask(int i, String name, int[] what) {
        ServiceReference r = services.getServiceReference(name);
        Object s = r == null ? null : services.getService(r);
        if (s == from[i]) {
            if (r != null) {
                services.ungetService(r);               /* counted once is enough */
            }
            return;
        }
        if (refs[i] != null) {
            services.ungetService(refs[i]);
        }
        from[i] = s;
        refs[i] = r;
        gone(i);
        if (s != null) {
            ((DSIBase) s).setNotification(what, (DSIListener) this);
            say(i == 0 ? "the car's lights and movement are asked for" : "reverse gear and standing are asked for");
        }
    }

    private synchronized void gone(int i) {
        if (i == 0) {
            told = false;
            options = -1;
            pace = -1;
            lights = 0;
        } else {
            reverse = false;
            dim = false;
            night = false;
            nightTold = false;
            standing = -1;
        }
        changed();
    }

    /* ---------- told by the car, on the thread of Audi's messages: nothing here may take long ---------- */

    public synchronized void updateDynamicVehicleInfoMidFrequent(DynamicVehicleInfoMidFrequent v, int flag) {
        if (flag != VALID || v == null) {
            return;
        }
        int b = v.blinkingState;
        lights = (v.daytimeRunningLightIsActive ? DAY : 0) | (v.lowBeamHeadlightIsActive ? LOW : 0) | (v.highBeamHeadlightIsActive ? HIGH : 0)
                | (b == 1 || b == 3 ? LEFT : 0) | (b == 2 || b == 3 ? RIGHT : 0) | (v.driverIsBraking ? BRAKE : 0)
                | (v.automaticGearShiftTransMode == GEAR_R ? BACK : 0) | (v.fogLightFrontIsActive ? FOG : 0) | (v.fogLightRearIsActive ? FOGBACK : 0);
        told = true;
        changed();
    }

    public synchronized void updateDynamicVehicleInfoMidFrequentViewOptions(DynamicVehicleInfoMidFrequentViewOptions v, int flag) {
        if (flag != VALID || v == null) {
            return;
        }
        options = there(v.daytimeRunningLightIsActive) && there(v.lowBeamHeadlightIsActive) ? 1 : 0;
        say("the car has: daytime ".concat(state(v.daytimeRunningLightIsActive)).concat(", low ").concat(state(v.lowBeamHeadlightIsActive)).concat(", high ")
                .concat(state(v.highBeamHeadlightIsActive)).concat(", signals ").concat(state(v.blinkingState)).concat(", brake ").concat(state(v.driverIsBraking))
                .concat(", rear fog ").concat(state(v.fogLightRearIsActive)).concat(", gear ").concat(state(v.automaticGearShiftTransMode)));
        changed();
    }

    public synchronized void updateDynamicVehicleInfoHighFrequent(DynamicVehicleInfoHighFrequent v, int flag) {
        CarBCSpeed s = flag != VALID || v == null ? null : v.vehicleSpeed;
        int p = -1;
        if (s != null && s.speedValueState == VALID) {
            float kmh = s.speedUnit == MPH ? s.speedValue * 1.609f : s.speedValue;
            p = kmh < 1 ? 0 : kmh >= 10 * (PACES - 1) ? PACES : 1 + (int) (kmh / 10);
        }
        if (p != pace) {
            pace = p;
            changed();
        }
    }

    public synchronized void updateReverseGear(boolean is, int flag) {
        if (flag == VALID) {
            reverse = is;
            changed();
        }
    }

    public synchronized void updateDimmedHeadlight(boolean is, int flag) {
        if (flag == VALID) {
            if ((is != dim || lows == 0) && lows++ < 6) {
                say(is ? "low beam, by the other service: on" : "low beam, by the other service: off");
            }
            dim = is;
            dimTold |= is;                              /* an off alone may only mean that nobody fills it in, as with K3663 */
            changed();
        }
    }

    /** Night is the lighting of the buttons (K3663's radio processor makes it from that): it stands for the low beam while nothing better is told. */
    public synchronized void updateDisplayDayNightDesign(boolean is, int flag) {
        if (flag == VALID) {
            if ((is != night || nights == 0) && nights++ < 6) {
                say(is ? "the buttons are lit: night" : "the buttons are not lit: day");
            }
            night = is;
            nightTold = true;
            changed();
        }
    }

    public synchronized void updateVehicleStandstill(boolean is, int flag) {
        if (flag == VALID) {
            standing = is ? 1 : 0;
            changed();
        }
    }

    private static boolean there(CarViewOption o) {
        return o != null && o.state == THERE;
    }

    private static String state(CarViewOption o) {
        return o == null ? "?" : String.valueOf(o.state).concat("/").concat(String.valueOf(o.reason));
    }

    /** Lights that were never on at all may only mean that this car does not tell them: then nothing is known. */
    private void changed() {
        int l = lights | (reverse ? BACK : 0), p = pace >= 0 ? pace : standing < 0 ? -1 : standing == 1 ? 0 : 2;
        if (told) {
            for (int i = 0; i < NAMES.length; i++) {
                if ((l & ~seen & 1 << i) != 0) {
                    say("on for the first time: ".concat(NAMES[i]));
                }
            }
            /* does the car tell every flash, or only that the signal is on? The times in the log say it */
            if (((l ^ newLights) & (LEFT | RIGHT)) != 0 && newLights >= 0 && blinks++ < 8) {
                say((l & (LEFT | RIGHT)) != 0 ? "signal on" : "signal off");
            }
            seen |= l;
        }
        if (!told || ((seen & (DAY | LOW | HIGH)) == 0 && (options != 1 || seen == 0))) {
            l = ((dimTold ? dim : night) ? LOW : 0) | (reverse ? BACK : 0);
            if (nightTold) {                                /* dark buttons: by day, the strip (the owner, 2027-01-02). The switch at Off looks the same, nothing tells them apart */
                l |= (l & LOW) != 0 ? 0 : DAY;
            } else {
                l = l == 0 ? -1 : l | PART;
            }
        }
        if (l == newLights && p == newPace) {
            return;
        }
        if ((p < 0) != (newPace < 0)) {
            say(p < 0 ? "whether it moves is not known" : "the car tells whether it moves");
        }
        newLights = l;
        newPace = p;
        fresh = true;
        notify();
    }

    private static void say(String s) {
        if (lines++ < MOST) {
            Menu.log(s);
        }
    }

    /* ---------- our own thread: it sleeps until something changes ---------- */

    public void run() {
        try {
            RandomAccessFile f = new RandomAccessFile(Menu.TMP.concat(".lights"), "rw");
            int n = 0;
            for (;;) {
                int l, p;
                synchronized (this) {
                    while (!fresh && n > 0) {
                        wait();
                    }
                    fresh = false;
                    l = newLights;
                    p = newPace;
                }
                n++;
                String s = String.valueOf(n);
                byte[] text = "LR1 ".concat(s).concat(" ").concat(String.valueOf(l)).concat(" ").concat(String.valueOf(p)).concat(" END ").concat(s).concat("\n").getBytes("ISO-8859-1");
                byte[] all = new byte[SIZE];            /* in one go and always as long, so nothing old is left behind it */
                System.arraycopy(text, 0, all, 0, text.length);
                f.seek(0L);
                f.write(all);
            }
        } catch (Throwable t) {
            off = true;
            Menu.log("the car's lights are not told any more", t);
        }
    }

    /* ---------- never asked for ---------- */

    public void asyncException(int code, String text, int request) { }
    public void updateOilLevelViewOption(CarViewOption v, int flag) { }
    public void updateOilLevelData(OilLevelData v, int flag) { }
    public void updateVINViewOption(CarViewOption v, int flag) { }
    public void updateVINData(String v, int flag) { }
    public void updateKeyViewOption(CarViewOption v, int flag) { }
    public void updateKeyData(KeyData v, int flag) { }
    public void updateDrvSchoolSystem(boolean v, int flag) { }
    public void updateVehicleInfoViewOptions(VehicleInfoViewOptions v, int flag) { }
    public void updateDynamicVehicleInfoHighFrequentViewOptions(DynamicVehicleInfoHighFrequentViewOptions v, int flag) { }
    public void updateSemiStaticVehicleDataViewOptions(SemiStaticDataViewOptions v, int flag) { }
    public void updateSemiStaticVehicleData(SemiStaticVehicleData v, int flag) { }
    public void updateDynamicVehicleInfoSCR(DynamicVehicleInfoSCR v, int flag) { }
    public void updateAirbagData(AirbagData a, int b) { }
    public void updateTankInfo(TankInfo a, int b) { }
    public void updateAcousticParkingSystem(boolean a, int b) { }
    public void updateCarVelocityThreshold(boolean a, int b) { }
    public void updateTVVelocityThreshold(boolean a, int b) { }
    public void updateHDDVelocityThreshold(boolean a, int b) { }
    public void updateBrowserSlideShowVelocityThreshold(boolean a, int b) { }
    public void updateBrowserBordBookVelocityThreshold(boolean a, int b) { }
    public void updateBrowserTravelAgentVelocityThreshold(boolean a, int b) { }
    public void updateBrowserWebVelocityThreshold(boolean a, int b) { }
    public void updateBWSVelocityThreshold(boolean a, int b) { }
    public void updateRadiotextVelocityThreshold(boolean a, int b) { }
    public void updateBTBondingVelocityThreshold(boolean a, int b) { }
    public void updateMessagingVelocityThreshold(boolean a, int b) { }
    public void updateDestinationInputVelocityThreshold(boolean a, int b) { }
    public void updateDSSSViewOption(CarViewOption a, int b) { }
    public void updateServiceKeyData(byte[] a, int b) { }
    public void updateServiceKeyViewOption(CarViewOption a, int b) { }
    public void updatePersonalizationStatus(boolean a, int b, int c) { }
    public void updateTLOViewOptions(TLOViewOptions a, int b) { }
    public void updateEmergencyAssistVolLowering(int a, int b) { }
    public void updateParkingBrake(boolean a, int b) { }
}
