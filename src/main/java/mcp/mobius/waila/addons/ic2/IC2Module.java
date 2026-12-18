package mcp.mobius.waila.addons.ic2;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.apache.logging.log4j.Level;

import mcp.mobius.waila.Waila;
import mcp.mobius.waila.api.impl.ModuleRegistrar;

public class IC2Module {

    public static Class<?> TileBaseGenerator = null;
    public static Field TileBaseGenerator_storage = null;
    public static Field TileBaseGenerator_maxStorage = null;
    public static Field TileBaseGenerator_production = null;

    public static Class<?> TileGeoGenerator = null;
    public static Field TileGeoGenerator_storage = null;
    public static Field TileGeoGenerator_maxStorage = null;
    public static Field TileGeoGenerator_production = null;

    public static Class<?> TileKineticGenerator = null;
    public static Field TileKineticGenerator_storage = null;
    public static Field TileKineticGenerator_maxStorage = null;
    public static Field TileKineticGenerator_production = null;

    public static Class<?> TileSemifluidGenerator = null;
    public static Field TileSemifluidGenerator_storage = null;
    public static Field TileSemifluidGenerator_maxStorage = null;
    public static Field TileSemifluidGenerator_production = null;

    public static Class<?> TileStirlingGenerator = null;
    public static Field TileStirlingGenerator_storage = null;
    public static Field TileStirlingGenerator_maxStorage = null;
    public static Field TileStirlingGenerator_production = null;

    public static Class<?> TileElectricBlock = null;
    public static Field TileElectricBlock_energy = null;
    public static Field TileElectricBlock_maxStorage = null;
    public static Field TileElectricBlock_output = null;
    public static Method TileElectricBlock_getAverageInput = null;
    public static Method TileElectricBlock_getAverageOutput = null;
    public static Method TileElectricBlock_getSinkTier = null;
    public static Method TileElectricBlock_getSourceTier = null;

    public static Class<?> TileTransformer = null;
    public static Field TileTransformer_mode = null;
    public static Field TileTransformer_tier = null;
    public static Field TileTransformer_energy = null;

    public static Class<?> TileEntityElectricMachine = null;
    public static Field TEM_energy = null;
    public static Field TEM_maxEnergy = null;
    public static Method TEM_getSinkTier = null;
    public static Method TEM_getDemandedEnergy = null;

    public static Class<?> TileEntityStandardMachine = null;
    public static Field TSM_progress = null;
    public static Field TSM_operationLength = null;
    public static Field TSM_energyConsume = null;

    public static void register() {
        // XXX : We register the Energy interface first
        try {
            TileBaseGenerator = Class.forName("ic2.core.block.generator.tileentity.TileEntityBaseGenerator");
            TileBaseGenerator_storage = TileBaseGenerator.getDeclaredField("storage");
            TileBaseGenerator_maxStorage = TileBaseGenerator.getDeclaredField("maxStorage");
            TileBaseGenerator_production = TileBaseGenerator.getDeclaredField("production");

            TileGeoGenerator = Class.forName("ic2.core.block.generator.tileentity.TileEntityGeoGenerator");
            TileGeoGenerator_storage = TileGeoGenerator.getDeclaredField("storage");
            TileGeoGenerator_maxStorage = TileGeoGenerator.getDeclaredField("maxStorage");
            TileGeoGenerator_production = TileGeoGenerator.getDeclaredField("production");

            TileKineticGenerator = Class.forName("ic2.core.block.generator.tileentity.TileEntityKineticGenerator");
            TileKineticGenerator_storage = TileKineticGenerator.getDeclaredField("EUstorage");
            TileKineticGenerator_maxStorage = TileKineticGenerator.getDeclaredField("maxEUStorage");
            TileKineticGenerator_production = TileKineticGenerator.getDeclaredField("production");
            TileKineticGenerator_storage.setAccessible(true);
            TileKineticGenerator_maxStorage.setAccessible(true);
            TileKineticGenerator_production.setAccessible(true);

            TileSemifluidGenerator = Class.forName("ic2.core.block.generator.tileentity.TileEntitySemifluidGenerator");
            TileSemifluidGenerator_storage = TileSemifluidGenerator.getDeclaredField("storage");
            TileSemifluidGenerator_maxStorage = TileSemifluidGenerator.getDeclaredField("maxStorage");
            TileSemifluidGenerator_production = TileSemifluidGenerator.getDeclaredField("production");
            TileSemifluidGenerator_storage.setAccessible(true);
            TileSemifluidGenerator_maxStorage.setAccessible(true);
            TileSemifluidGenerator_production.setAccessible(true);

            TileStirlingGenerator = Class.forName("ic2.core.block.generator.tileentity.TileEntityStirlingGenerator");
            TileStirlingGenerator_storage = TileStirlingGenerator.getDeclaredField("EUstorage");
            TileStirlingGenerator_maxStorage = TileStirlingGenerator.getDeclaredField("maxEUStorage");
            TileStirlingGenerator_production = TileStirlingGenerator.getDeclaredField("production");

            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTEGenerator(), TileBaseGenerator);
            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTEGenerator(), TileGeoGenerator);
            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTEGenerator(), TileKineticGenerator);
            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTEGenerator(), TileSemifluidGenerator);
            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTEGenerator(), TileStirlingGenerator);

            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTEGenerator(), TileBaseGenerator);
            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTEGenerator(), TileGeoGenerator);
            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTEGenerator(), TileKineticGenerator);
            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTEGenerator(), TileSemifluidGenerator);
            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTEGenerator(), TileStirlingGenerator);

            try {
                TileElectricBlock = Class.forName("ic2.core.block.wiring.TileEntityElectricBlock");
                TileElectricBlock_energy = TileElectricBlock.getDeclaredField("energy");
                TileElectricBlock_maxStorage = TileElectricBlock.getDeclaredField("maxStorage");
                TileElectricBlock_output = TileElectricBlock.getDeclaredField("output");

                TileElectricBlock_energy.setAccessible(true);
                TileElectricBlock_maxStorage.setAccessible(true);
                TileElectricBlock_output.setAccessible(true);

                try {
                    TileElectricBlock_getAverageInput = TileElectricBlock.getMethod("getAverageElectricInput");
                    TileElectricBlock_getAverageOutput = TileElectricBlock.getMethod("getAverageElectricOutput");
                    TileElectricBlock_getSinkTier = TileElectricBlock.getMethod("getSinkTier");
                    TileElectricBlock_getSourceTier = TileElectricBlock.getMethod("getSourceTier");
                } catch (NoSuchMethodException e) {
                    Waila.log.log(
                            Level.WARN,
                            "[IndustrialCraft 2] Average energy hooks not found in TileEntityElectricBlock: " + e);
                }

                ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTEGenerator(), TileElectricBlock);
                ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTEGenerator(), TileElectricBlock);
            } catch (Exception e) {
                Waila.log.log(Level.WARN, "[IndustrialCraft 2] Error while loading energy storage hooks: " + e);
            }

            try {
                TileTransformer = Class.forName("ic2.core.block.wiring.TileEntityTransformer");
                TileTransformer_mode = TileTransformer.getDeclaredField("mode");
                TileTransformer_tier = TileTransformer.getDeclaredField("tier");
                TileTransformer_energy = TileTransformer.getDeclaredField("energy");

                TileTransformer_mode.setAccessible(true);
                TileTransformer_tier.setAccessible(true);
                TileTransformer_energy.setAccessible(true);

                ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTEGenerator(), TileTransformer);
                ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTEGenerator(), TileTransformer);
            } catch (Exception e) {
                Waila.log.log(Level.WARN, "[IndustrialCraft 2] Error while loading transformer hooks: " + e);
            }

            try {
                TileEntityElectricMachine = Class
                        .forName("ic2.core.block.machine.tileentity.TileEntityElectricMachine");
                TEM_energy = TileEntityElectricMachine.getDeclaredField("energy");
                TEM_maxEnergy = TileEntityElectricMachine.getDeclaredField("maxEnergy");
                TEM_getSinkTier = TileEntityElectricMachine.getMethod("getSinkTier");
                TEM_getDemandedEnergy = TileEntityElectricMachine.getMethod("getDemandedEnergy");

                TEM_energy.setAccessible(true);
                TEM_maxEnergy.setAccessible(true);

                TileEntityStandardMachine = Class
                        .forName("ic2.core.block.machine.tileentity.TileEntityStandardMachine");
                TSM_progress = TileEntityStandardMachine.getDeclaredField("progress");
                TSM_operationLength = TileEntityStandardMachine.getDeclaredField("operationLength");
                TSM_energyConsume = TileEntityStandardMachine.getDeclaredField("energyConsume");

                TSM_progress.setAccessible(true);
                TSM_operationLength.setAccessible(true);
                TSM_energyConsume.setAccessible(true);

                ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerTEMachine(), TileEntityElectricMachine);
                ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerTEMachine(), TileEntityElectricMachine);
            } catch (Exception e) {
                Waila.log.log(Level.WARN, "[IndustrialCraft 2] Error while loading machine hooks: " + e);
            }

            try {
                HUDHandlerKineticGenerator kineticHandler = new HUDHandlerKineticGenerator();
                String[] kineticClasses = { "ic2.core.block.kineticgenerator.tileentity.TileEntityWindKineticGenerator",
                        "ic2.core.block.kineticgenerator.tileentity.TileEntityWaterKineticGenerator",
                        "ic2.core.block.kineticgenerator.tileentity.TileEntityElectricKineticGenerator",
                        "ic2.core.block.kineticgenerator.tileentity.TileEntityManualKineticGenerator",
                        "ic2.core.block.kineticgenerator.tileentity.TileEntitySteamKineticGenerator",
                        "ic2.core.block.kineticgenerator.tileentity.TileEntityStirlingKineticGenerator" };
                for (String className : kineticClasses) {
                    Class<?> clazz = Class.forName(className);
                    ModuleRegistrar.instance().registerBodyProvider(kineticHandler, clazz);
                    ModuleRegistrar.instance().registerNBTProvider(kineticHandler, clazz);
                }
            } catch (Exception e) {
                Waila.log.log(Level.WARN, "[IndustrialCraft 2] Error while loading kinetic generator hooks: " + e);
            }

            try {
                HUDHandlerMachineMisc miscHandler = new HUDHandlerMachineMisc();
                String[] miscClasses = { "ic2.core.block.machine.tileentity.TileEntityBlastFurnace",
                        "ic2.core.block.machine.tileentity.TileEntityElectrolyzer",
                        "ic2.core.block.machine.tileentity.TileEntityFermenter",
                        "ic2.core.block.machine.tileentity.TileEntityFluidDistributor",
                        "ic2.core.block.machine.tileentity.TileEntityIronFurnace",
                        "ic2.core.block.machine.tileentity.TileEntityLathe",
                        "ic2.core.block.machine.tileentity.TileEntityNuke",
                        "ic2.core.block.machine.tileentity.TileEntityPatternStorage",
                        "ic2.core.block.machine.tileentity.TileEntitySolarDestiller",
                        "ic2.core.block.machine.tileentity.TileEntitySteamGenerator",
                        "ic2.core.block.machine.tileentity.TileEntityTeleporter",
                        "ic2.core.block.machine.tileentity.TileEntityTesla",
                        "ic2.core.block.reactor.tileentity.TileEntityNuclearReactorElectric",
                        "ic2.core.block.TileEntityHeatSourceInventory" };
                for (String className : miscClasses) {
                    Class<?> clazz = Class.forName(className);
                    ModuleRegistrar.instance().registerBodyProvider(miscHandler, clazz);
                    ModuleRegistrar.instance().registerNBTProvider(miscHandler, clazz);
                }
            } catch (Exception e) {
                Waila.log.log(Level.WARN, "[IndustrialCraft 2] Error while loading misc machine hooks: " + e);
            }

            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.storage");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.outputeu");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.euenergybar");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.transformer.mode");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.transformer.inout");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.machine.voltage");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.machine.fluid");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.machine.progress");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.machine.heat");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.machine.extra");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.machine.rotor");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.machine.rotorDurability");
            ModuleRegistrar.instance().addConfigRemote("IndustrialCraft2", "ic2.machine.ku");

        } catch (Exception e) {
            if (e instanceof ClassNotFoundException || e instanceof NoSuchFieldException) {
                Waila.log.log(Level.INFO, "[IndustrialCraft 2] IndustrialCraft 2 mod not found.");
            } else {
                Waila.log.log(Level.WARN, "[IndustrialCraft 2] Error while loading generator hooks." + e);
            }
            return;
        }
        Waila.log.log(Level.INFO, "IndustrialCraft 2 mod found.");
    }

}
