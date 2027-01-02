package org.dsi.ifc.carvehiclestates;
public interface DSICarVehicleStatesListener extends org.dsi.ifc.base.DSIListener {
  void updateOilLevelViewOption(org.dsi.ifc.global.CarViewOption a, int b);
  void updateOilLevelData(org.dsi.ifc.carvehiclestates.OilLevelData a, int b);
  void updateVINViewOption(org.dsi.ifc.global.CarViewOption a, int b);
  void updateVINData(java.lang.String a, int b);
  void updateKeyViewOption(org.dsi.ifc.global.CarViewOption a, int b);
  void updateKeyData(org.dsi.ifc.carvehiclestates.KeyData a, int b);
  void updateDrvSchoolSystem(boolean a, int b);
  void updateVehicleInfoViewOptions(org.dsi.ifc.carvehiclestates.VehicleInfoViewOptions a, int b);
  void updateDynamicVehicleInfoHighFrequentViewOptions(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoHighFrequentViewOptions a, int b);
  void updateDynamicVehicleInfoMidFrequentViewOptions(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoMidFrequentViewOptions a, int b);
  void updateDynamicVehicleInfoHighFrequent(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoHighFrequent a, int b);
  void updateDynamicVehicleInfoMidFrequent(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoMidFrequent a, int b);
  void updateSemiStaticVehicleDataViewOptions(org.dsi.ifc.carvehiclestates.SemiStaticDataViewOptions a, int b);
  void updateSemiStaticVehicleData(org.dsi.ifc.carvehiclestates.SemiStaticVehicleData a, int b);
  void updateDynamicVehicleInfoSCR(org.dsi.ifc.carvehiclestates.DynamicVehicleInfoSCR a, int b);
}
