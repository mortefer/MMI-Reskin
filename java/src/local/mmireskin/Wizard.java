package local.mmireskin;

import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.Engine3DException;
import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.IEngine3DWizard;
import de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces.IEngine3DWizardListener;

/** MMI-Reskin: the 3D engine as the ring of entries sees it. Every call goes on unchanged; Menu is told of some. */
final class Wizard implements IEngine3DWizard {
    private final IEngine3DWizard next;

    Wizard(IEngine3DWizard next) {
        this.next = next;
    }

    public void initializeWizard(boolean a, int[] b, int[] c, String[] d, int e) throws Engine3DException {
        this.next.initializeWizard(a, b, c, d, e);
        try {
            Menu.entries(b, c, d, e);
        } catch (Throwable ignored) {
            // the menu comes first
        }
    }

    public void setEnabled(boolean a) throws Engine3DException {
        this.next.setEnabled(a);
    }

    public void updateFunctionState(int a, int b) throws Engine3DException {
        this.next.updateFunctionState(a, b);
        try {
            Menu.state(a, b);
        } catch (Throwable ignored) {
            // the menu comes first
        }
    }

    public void updateFunctionStates(int[] a, int[] b) throws Engine3DException {
        this.next.updateFunctionStates(a, b);
        for (int i = 0; a != null && b != null && i < a.length && i < b.length; i++) {
            Menu.state(a[i], b[i]);
        }
    }

    public void keyTurned(int a, int b, int c) throws Engine3DException {
        this.next.keyTurned(Knob.way(a, b), b, c);
    }

    public void keyPressed() throws Engine3DException {
        this.next.keyPressed();
    }

    public void keyReleased() throws Engine3DException {
        this.next.keyReleased();
    }

    public void setFocusedFunction(int a, int b) throws Engine3DException {
        this.next.setFocusedFunction(a, b);
    }

    public void registerWizardListener(IEngine3DWizardListener a) throws Engine3DException {
        this.next.registerWizardListener(Menu.listen(a));
    }

    public void updateFunctionValues(int[] a, int[] b, int[] c, int[] d) throws Engine3DException {
        this.next.updateFunctionValues(a, b, c, d);
    }

    public void setSpeedTresholdExceeded(boolean a) throws Engine3DException {
        this.next.setSpeedTresholdExceeded(a);
    }
}
