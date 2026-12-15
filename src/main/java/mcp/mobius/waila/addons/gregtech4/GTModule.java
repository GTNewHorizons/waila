package mcp.mobius.waila.addons.gregtech4;

import org.apache.logging.log4j.Level;

import mcp.mobius.waila.Waila;
import mcp.mobius.waila.api.impl.ModuleRegistrar;

public class GTModule {

    public static void register() {
        try {
            Class<?> baseMetaTileEntity = Class.forName("gregtechmod.api.metatileentity.BaseMetaTileEntity");

            ModuleRegistrar.instance().registerBodyProvider(new HUDHandlerGTMachine(), baseMetaTileEntity);
            ModuleRegistrar.instance().registerNBTProvider(new HUDHandlerGTMachine(), baseMetaTileEntity);

            ModuleRegistrar.instance().addConfigRemote("GregTech4", "gregtech4.energy");
            ModuleRegistrar.instance().addConfigRemote("GregTech4", "gregtech4.voltage");
            ModuleRegistrar.instance().addConfigRemote("GregTech4", "gregtech4.progress");
            ModuleRegistrar.instance().addConfigRemote("GregTech4", "gregtech4.fluid");
            ModuleRegistrar.instance().addConfigRemote("GregTech4", "gregtech4.redstone");
        } catch (ClassNotFoundException e) {
            Waila.log.log(Level.INFO, "[GregTech4] GregTech4 mod not found.");
            return;
        } catch (Exception e) {
            Waila.log.log(Level.WARN, "[GregTech4] Error while loading machine hooks: " + e);
            return;
        }
        Waila.log.log(Level.INFO, "GregTech4 mod found.");
    }

}
