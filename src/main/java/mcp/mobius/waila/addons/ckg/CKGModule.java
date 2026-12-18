package mcp.mobius.waila.addons.ckg;

import org.apache.logging.log4j.Level;

import mcp.mobius.waila.Waila;
import mcp.mobius.waila.api.impl.ModuleRegistrar;

public class CKGModule {

    public static Class<?> TileWind = null;
    public static Class<?> TileWater = null;
    public static Class<?> TileGenerator = null;

    public static void register() {
        try {
            TileWind = Class
                    .forName("com.lulan.compactkineticgenerators.tileentity.wind.WindKineticGeneratorTileEntity");
            TileWater = Class
                    .forName("com.lulan.compactkineticgenerators.tileentity.water.WaterKineticGeneratorTileEntity");
            TileGenerator = Class
                    .forName("com.lulan.compactkineticgenerators.tileentity.converter.KineticGeneratorTileEntity");

            HUDHandlerGenerator handler = new HUDHandlerGenerator();

            ModuleRegistrar.instance().registerBodyProvider(handler, TileWind);
            ModuleRegistrar.instance().registerBodyProvider(handler, TileWater);
            ModuleRegistrar.instance().registerBodyProvider(handler, TileGenerator);

            ModuleRegistrar.instance().registerNBTProvider(handler, TileWind);
            ModuleRegistrar.instance().registerNBTProvider(handler, TileWater);
            ModuleRegistrar.instance().registerNBTProvider(handler, TileGenerator);

            ModuleRegistrar.instance().addConfig("Compact Kinetic Generators", "ckg.showRotor", true);
            ModuleRegistrar.instance().addConfig("Compact Kinetic Generators", "ckg.showRotorDurability", true);
            ModuleRegistrar.instance().addConfig("Compact Kinetic Generators", "ckg.showKuOutput", true);
            ModuleRegistrar.instance().addConfig("Compact Kinetic Generators", "ckg.showTier", true);
            ModuleRegistrar.instance().addConfig("Compact Kinetic Generators", "ckg.showBuffer", true);
            ModuleRegistrar.instance().addConfig("Compact Kinetic Generators", "ckg.showProduction", true);

            Waila.log.log(Level.INFO, "[CompactKineticGenerators] Waila addon loaded.");
        } catch (ClassNotFoundException e) {
            Waila.log.log(Level.INFO, "[CompactKineticGenerators] Mod not found, skipping Waila integration.");
        } catch (Exception e) {
            Waila.log.log(Level.WARN, "[CompactKineticGenerators] Error loading Waila addon: " + e);
        }
    }
}
