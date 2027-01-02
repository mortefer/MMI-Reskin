package org.dsi.ifc.generalvehiclestates;
public interface DSIGeneralVehicleStatesListener extends org.dsi.ifc.base.DSIListener {
  void updateAirbagData(org.dsi.ifc.generalvehiclestates.AirbagData a, int b);
  void updateTankInfo(org.dsi.ifc.generalvehiclestates.TankInfo a, int b);
  void updateDimmedHeadlight(boolean a, int b);
  void updateAcousticParkingSystem(boolean a, int b);
  void updateReverseGear(boolean a, int b);
  void updateVehicleStandstill(boolean a, int b);
  void updateCarVelocityThreshold(boolean a, int b);
  void updateTVVelocityThreshold(boolean a, int b);
  void updateHDDVelocityThreshold(boolean a, int b);
  void updateBrowserSlideShowVelocityThreshold(boolean a, int b);
  void updateBrowserBordBookVelocityThreshold(boolean a, int b);
  void updateBrowserTravelAgentVelocityThreshold(boolean a, int b);
  void updateBrowserWebVelocityThreshold(boolean a, int b);
  void updateBWSVelocityThreshold(boolean a, int b);
  void updateRadiotextVelocityThreshold(boolean a, int b);
  void updateDisplayDayNightDesign(boolean a, int b);
  void updateBTBondingVelocityThreshold(boolean a, int b);
  void updateMessagingVelocityThreshold(boolean a, int b);
  void updateDestinationInputVelocityThreshold(boolean a, int b);
  void updateDSSSViewOption(org.dsi.ifc.global.CarViewOption a, int b);
  void updateServiceKeyData(byte[] a, int b);
  void updateServiceKeyViewOption(org.dsi.ifc.global.CarViewOption a, int b);
  void updatePersonalizationStatus(boolean a, int b, int c);
  void updateTLOViewOptions(org.dsi.ifc.generalvehiclestates.TLOViewOptions a, int b);
  void updateEmergencyAssistVolLowering(int a, int b);
  void updateParkingBrake(boolean a, int b);
}
