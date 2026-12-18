package mcp.mobius.waila.addons.cwt;

import org.apache.logging.log4j.Level;

import mcp.mobius.waila.Waila;
import mcp.mobius.waila.api.impl.ModuleRegistrar;

public class CWTModule {

    public static Class<?> TileLv = null;
    public static Class<?> TileMv = null;
    public static Class<?> TileHv = null;
    public static Class<?> TileEv = null;

    public static void register() {
        try {
            TileLv = Class.forName("CompactWaterTurbines.tiles.TileLvTurbine");
            TileMv = Class.forName("CompactWaterTurbines.tiles.TileMvTurbine");
            TileHv = Class.forName("CompactWaterTurbines.tiles.TileHvTurbine");
            TileEv = Class.forName("CompactWaterTurbines.tiles.TileEvTurbine");

            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTurbine(), TileLv);
            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTurbine(), TileMv);
            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTurbine(), TileHv);
            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTurbine(), TileEv);

            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTurbine(), TileLv);
            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTurbine(), TileMv);
            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTurbine(), TileHv);
            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTurbine(), TileEv);

            ModuleRegistrar.instance().addConfig("CompactWaterTurbines", "cwt.showPower", true);
            ModuleRegistrar.instance().addConfig("CompactWaterTurbines", "cwt.showBuffer", true);
            ModuleRegistrar.instance().addConfig("CompactWaterTurbines", "cwt.showRotor", true);
            ModuleRegistrar.instance().addConfig("CompactWaterTurbines", "cwt.showRotorDurability", true);

            Waila.log.log(Level.INFO, "[CompactWaterTurbines] Waila addon loaded.");
        } catch (ClassNotFoundException e) {
            Waila.log.log(Level.INFO, "[CompactWaterTurbines] Mod not found, skipping Waila integration.");
        } catch (Exception e) {
            Waila.log.log(Level.WARN, "[CompactWaterTurbines] Error loading Waila addon: " + e);
        }
    }
}
