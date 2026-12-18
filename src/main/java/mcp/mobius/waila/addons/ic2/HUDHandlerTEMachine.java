package mcp.mobius.waila.addons.ic2;

import static mcp.mobius.waila.api.SpecialChars.ALIGNRIGHT;
import static mcp.mobius.waila.api.SpecialChars.TAB;
import static mcp.mobius.waila.utils.NumberFormatUtil.formatNumber;

import java.lang.reflect.Field;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidTank;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.SpecialChars;
import mcp.mobius.waila.api.impl.ConfigHandler;
import mcp.mobius.waila.cbcore.LangUtil;
import mcp.mobius.waila.utils.WailaExceptionHandler;

public class HUDHandlerTEMachine implements IWailaDataProvider {

    private static final int MAX_TANKS = 2;

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
            IWailaConfigHandler config) {
        return currenttip;
    }

    @Override
    public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
            IWailaConfigHandler config) {
        try {
            NBTTagCompound tag = accessor.getNBTData();
            if (!tag.getBoolean("ic2m_machine")) return currenttip;

            /* Fluid tanks, only tanks that actually hold fluid */
            if (ConfigHandler.instance().getConfig("ic2.machine.fluid")) {
                int tanks = tag.getInteger("ic2m_tankCount");
                for (int i = 0; i < tanks && i < MAX_TANKS; i++) {
                    int amount = tag.getInteger("ic2m_fluid" + i + "Amount");
                    if (amount > 0) {
                        currenttip.add(
                                SpecialChars.getRenderString(
                                        "waila.fluid",
                                        tag.getString("ic2m_fluid" + i + "Reg"),
                                        tag.getString("ic2m_fluid" + i + "Name"),
                                        String.valueOf(amount),
                                        String.valueOf(tag.getInteger("ic2m_fluid" + i + "Capacity"))));
                    }
                }
            }

            /* Stored EU */
            if (ConfigHandler.instance().getConfig("ic2.storage")) {
                int capacity = tag.getInteger("ic2m_capacity");
                if (capacity > 0) {
                    long stored = (long) Math.min(tag.getDouble("ic2m_energy"), capacity);
                    if (ConfigHandler.instance().getConfig("ic2.euenergybar")) {
                        currenttip.add(
                                SpecialChars.getRenderString(
                                        "waila.euenergy",
                                        String.valueOf(stored),
                                        String.valueOf(capacity)));
                    } else {
                        currenttip.add(
                                String.format(
                                        "%s:%s§f%s§r / §f%s§r EU",
                                        LangUtil.translateG("hud.msg.stored"),
                                        TAB + ALIGNRIGHT,
                                        formatNumber(stored),
                                        formatNumber(capacity)));
                    }
                }
            }

            /* Recipe progress */
            if (ConfigHandler.instance().getConfig("ic2.machine.progress")) {
                int progress = tag.getInteger("ic2m_progress");
                int maxProgress = tag.getInteger("ic2m_maxProgress");
                if (progress > 0 && maxProgress > 0) {
                    currenttip.add(
                            SpecialChars.getRenderString(
                                    "waila.bar",
                                    String.format(
                                            "%s: %d s / %d s",
                                            LangUtil.translateG("hud.msg.progress"),
                                            progress / 20,
                                            maxProgress / 20),
                                    String.valueOf(0xFFFFEE55),
                                    String.valueOf(0xFFFFA500),
                                    String.valueOf((double) Math.min(progress, maxProgress) / maxProgress)));
                }
            }

            /* EU/t consumption */
            if (ConfigHandler.instance().getConfig("ic2.machine.progress")) {
                int usage = tag.getInteger("ic2m_usage");
                int machineProgress = tag.getInteger("ic2m_progress");
                if (usage > 0 && machineProgress > 0) {
                    currenttip.add(String.format("Usage:%s§f%s§r EU/t", TAB + ALIGNRIGHT, formatNumber(usage)));
                }
            }

            /* Input voltage */
            if (ConfigHandler.instance().getConfig("ic2.machine.voltage")) {
                int voltage = tag.getInteger("ic2m_voltage");
                if (voltage > 0) {
                    currenttip.add(
                            String.format(
                                    "%s:%s§f%s§r EU/t",
                                    LangUtil.translateG("hud.msg.input"),
                                    TAB + ALIGNRIGHT,
                                    formatNumber(voltage)));
                }
            }

        } catch (Exception e) {
            currenttip = WailaExceptionHandler.handleErr(e, accessor.getTileEntity().getClass().getName(), currenttip);
        }

        return currenttip;
    }

    @Override
    public List<String> getWailaTail(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
            IWailaConfigHandler config) {
        return currenttip;
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x,
            int y, int z) {
        try {
            if (IC2Module.TileEntityElectricMachine == null || !IC2Module.TileEntityElectricMachine.isInstance(te)) {
                return tag;
            }

            tag.setBoolean("ic2m_machine", true);

            double energy = IC2Module.TEM_energy.getDouble(te);
            int maxEnergy = IC2Module.TEM_maxEnergy.getInt(te);
            tag.setDouble("ic2m_energy", energy);
            tag.setInteger("ic2m_capacity", maxEnergy);

            int tier = (Integer) IC2Module.TEM_getSinkTier.invoke(te);
            tag.setInteger("ic2m_voltage", tierToVoltage(tier));

            if (IC2Module.TEM_getDemandedEnergy != null) {
                tag.setDouble("ic2m_demanded", (Double) IC2Module.TEM_getDemandedEnergy.invoke(te));
            }

            if (IC2Module.TileEntityStandardMachine != null && IC2Module.TileEntityStandardMachine.isInstance(te)) {
                int progress = IC2Module.TSM_progress.getShort(te);
                int maxProgress = IC2Module.TSM_operationLength.getInt(te);
                tag.setInteger("ic2m_progress", progress);
                tag.setInteger("ic2m_maxProgress", maxProgress);
                /*
                 * energyConsume is the per-tick EU usage after all overclocker upgrades are applied; the machine
                 * subtracts exactly this value each working tick. getDemandedEnergy() is just the free space in the
                 * internal buffer, so it must not be used as "Usage".
                 */
                if (IC2Module.TSM_energyConsume != null) {
                    tag.setInteger("ic2m_usage", IC2Module.TSM_energyConsume.getInt(te));
                }
            }

            FluidTank[] tanks = findFluidTanks(te);
            int written = 0;
            for (FluidTank tank : tanks) {
                if (written >= MAX_TANKS) break;
                if (tank == null || tank.getFluid() == null) continue;
                String i = String.valueOf(written);
                tag.setString("ic2m_fluid" + i + "Reg", tank.getFluid().getFluid().getName());
                tag.setString("ic2m_fluid" + i + "Name", tank.getFluid().getLocalizedName());
                tag.setInteger("ic2m_fluid" + i + "Amount", tank.getFluidAmount());
                tag.setInteger("ic2m_fluid" + i + "Capacity", tank.getCapacity());
                written++;
            }
            tag.setInteger("ic2m_tankCount", written);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return tag;
    }

    private static int tierToVoltage(int tier) {
        if (tier < 1 || tier > 5) return 0;
        return 32 << (2 * (tier - 1));
    }

    private static FluidTank[] findFluidTanks(TileEntity te) {
        FluidTank[] result = new FluidTank[MAX_TANKS];
        int count = 0;
        for (Class<?> clazz = te.getClass(); clazz != null && count < MAX_TANKS; clazz = clazz.getSuperclass()) {
            for (Field field : clazz.getDeclaredFields()) {
                if (count >= MAX_TANKS) break;
                if (!FluidTank.class.isAssignableFrom(field.getType())
                        || java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object value = field.get(te);
                    if (value instanceof FluidTank) {
                        result[count++] = (FluidTank) value;
                    }
                } catch (IllegalAccessException ignored) {}
            }
        }
        return result;
    }

}
