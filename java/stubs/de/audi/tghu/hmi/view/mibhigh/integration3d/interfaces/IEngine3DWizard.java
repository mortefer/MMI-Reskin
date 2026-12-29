package de.audi.tghu.hmi.view.mibhigh.integration3d.interfaces;
public interface IEngine3DWizard {
    void initializeWizard(boolean a, int[] b, int[] c, String[] d, int e) throws Engine3DException;
    void setEnabled(boolean a) throws Engine3DException;
    void updateFunctionState(int a, int b) throws Engine3DException;
    void updateFunctionStates(int[] a, int[] b) throws Engine3DException;
    void keyTurned(int a, int b, int c) throws Engine3DException;
    void keyPressed() throws Engine3DException;
    void keyReleased() throws Engine3DException;
    void setFocusedFunction(int a, int b) throws Engine3DException;
    void registerWizardListener(IEngine3DWizardListener a) throws Engine3DException;
    void updateFunctionValues(int[] a, int[] b, int[] c, int[] d) throws Engine3DException;
    void setSpeedTresholdExceeded(boolean a) throws Engine3DException;
}
