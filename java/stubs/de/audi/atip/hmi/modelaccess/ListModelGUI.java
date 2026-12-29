package de.audi.atip.hmi.modelaccess;
import de.audi.atip.hmi.model.ListCell;
public interface ListModelGUI { ListCell getCell(int row, int column); int getLength(); int getSelected(); }
