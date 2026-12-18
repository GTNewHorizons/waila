package mcp.mobius.waila.addons.cwt;

import static mcp.mobius.waila.api.SpecialChars.ALIGNRIGHT;
import static mcp.mobius.waila.api.SpecialChars.TAB;
import static mcp.mobius.waila.utils.NumberFormatUtil.formatNumber;

import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.SpecialChars;
import mcp.mobius.waila.api.impl.ConfigHandler;
import mcp.mobius.waila.cbcore.LangUtil;
import mcp.mobius.waila.utils.WailaExceptionHandler;

public class HUDHandlerTurbine implements IWailaDataProvider {

    private static Class<?> tileTurbineClass;
    private static Method mGetEnergyStored;
    private static Method mGetEnergyCapacity;
    private static Method mGetGenerationRate;
    private static Method mGetActiveAxes;
    private static Method mIsMatchingRotor;

    private static Class<?> iCustomDamageItemClass;
    private static Method mGetCustomDamage;
    private static Method mGetMaxCustomDamage;

    private static boolean initialized = false;
    private static boolean reflectionFailed = false;

    private static void initReflection() {
        if (initialized) return;
        initialized = true;
        try {
            tileTurbineClass = Class.forName("CompactWaterTurbines.tiles.TileWaterTurbine");
            mGetEnergyStored = tileTurbineClass.getMethod("getEnergyStored");
            mGetEnergyCapacity = tileTurbineClass.getMethod("getEnergyCapacity");
            mGetGenerationRate = tileTurbineClass.getMethod("getGenerationRate");
            mGetActiveAxes = tileTurbineClass.getMethod("getActiveAxes");

            mIsMatchingRotor = tileTurbineClass.getDeclaredMethod("isMatchingRotor", ItemStack.class);
            mIsMatchingRotor.setAccessible(true);

            iCustomDamageItemClass = Class.forName("ic2.api.item.ICustomDamageItem");
            mGetCustomDamage = iCustomDamageItemClass.getMethod("getCustomDamage", ItemStack.class);
            mGetMaxCustomDamage = iCustomDamageItemClass.getMethod("getMaxCustomDamage", ItemStack.class);
        } catch (Exception e) {
            reflectionFailed = true;
        }
    }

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
            String storedStr = LangUtil.translateG("hud.msg.stored");
            String outputStr = LangUtil.translateG("hud.msg.output");

            if (ConfigHandler.instance().getConfig("cwt.showBuffer", true)) {
                long energy = tag.getLong("cwt_energy");
                long capacity = tag.getLong("cwt_capacity");
                if (capacity > 0) {
                    long currentStorage = Math.min(energy, capacity);
                    if (ConfigHandler.instance().getConfig("ic2.euenergybar")) {
                        currenttip.add(
                                SpecialChars.getRenderString(
                                        "waila.euenergy",
                                        String.valueOf(currentStorage),
                                        String.valueOf(capacity)));
                    } else {
                        currenttip.add(
                                String.format(
                                        "%s:%s\u00a7f%s\u00a7r / \u00a7f%s\u00a7r EU",
                                        storedStr,
                                        TAB + ALIGNRIGHT,
                                        formatNumber(currentStorage),
                                        formatNumber(capacity)));
                    }
                }
            }

            if (ConfigHandler.instance().getConfig("cwt.showRotor", true)) {
                if (tag.getBoolean("cwt_hasItem")) {
                    String itemName = extractMaterial(tag.getString("cwt_itemName"));
                    String itemDur = tag.getString("cwt_itemDur");
                    boolean validRotor = tag.getBoolean("cwt_validRotor");

                    if (!itemDur.isEmpty()) {
                        String nameColor = validRotor ? "\u00a7f" : "\u00a7c";
                        currenttip.add(String.format("Rotor:%s%s%s\u00a7r", TAB + ALIGNRIGHT, nameColor, itemName));
                    } else {
                        currenttip.add(String.format("Slot:%s\u00a7f%s\u00a7r", TAB + ALIGNRIGHT, itemName));
                    }
                } else {
                    currenttip.add(String.format("Rotor:%s\u00a7cNone\u00a7r", TAB + ALIGNRIGHT));
                }
            }

            if (ConfigHandler.instance().getConfig("cwt.showRotorDurability", true) && tag.getBoolean("cwt_hasItem")) {
                int durCur = tag.getInteger("cwt_itemDurCur");
                int durMax = tag.getInteger("cwt_itemDurMax");
                if (durMax > 0) {
                    double ratio = Math.max(0.0, Math.min(1.0, (double) durCur / durMax));
                    int topColor;
                    int bottomColor;
                    if (ratio >= 0.5) {
                        topColor = 0xFF66FF66;
                        bottomColor = 0xFF1E7E1E;
                    } else if (ratio >= 0.25) {
                        topColor = 0xFFFFFF99;
                        bottomColor = 0xFFB26B00;
                    } else {
                        topColor = 0xFFFF8888;
                        bottomColor = 0xFFB30000;
                    }
                    currenttip.add(
                            SpecialChars.getRenderString(
                                    "waila.bar",
                                    durCur + " / " + durMax,
                                    String.valueOf(topColor),
                                    String.valueOf(bottomColor),
                                    String.valueOf(ratio)));
                }
            }

            if (tag.hasKey("cwt_axes")) {
                int axes = tag.getInteger("cwt_axes");
                String axesColor = axes > 0 ? "\u00a7a" : "\u00a7c";
                currenttip.add(String.format("Active Axes:%s%s%d\u00a7r / 4", TAB + ALIGNRIGHT, axesColor, axes));
            }

            if (ConfigHandler.instance().getConfig("cwt.showPower", true)) {
                double power = tag.getDouble("cwt_power");
                if (power > 0) {
                    String powerFormatted = (power % 1 == 0) ? formatNumber((long) power)
                            : String.format("%.1f", power);
                    currenttip.add(
                            String.format("%s%s\u00a7a%s\u00a7r EU/t", outputStr, TAB + ALIGNRIGHT, powerFormatted));
                }
            }

        } catch (Exception e) {
            currenttip = WailaExceptionHandler.handleErr(e, accessor.getTileEntity().getClass().getName(), currenttip);
        }
        return currenttip;
    }

    private static String extractMaterial(String name) {
        int start = name.lastIndexOf('(');
        int end = name.lastIndexOf(')');
        if (start >= 0 && end > start) {
            String material = name.substring(start + 1, end).trim();
            if (!material.isEmpty()) {
                return material;
            }
        }
        return name;
    }

    @Override
    public List<String> getWailaTail(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
            IWailaConfigHandler config) {
        return currenttip;
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x,
            int y, int z) {
        initReflection();
        if (reflectionFailed || te == null || !tileTurbineClass.isInstance(te)) {
            return tag;
        }

        try {
            double energyStored = (double) mGetEnergyStored.invoke(te);
            double capacity = (double) mGetEnergyCapacity.invoke(te);
            double power = (double) mGetGenerationRate.invoke(te);
            int activeAxes = (int) mGetActiveAxes.invoke(te);

            tag.setLong("cwt_energy", Math.round(energyStored));
            tag.setLong("cwt_capacity", Math.round(capacity));
            tag.setDouble("cwt_power", power);
            tag.setInteger("cwt_axes", activeAxes);

            if (te instanceof IInventory) {
                ItemStack stack = ((IInventory) te).getStackInSlot(0);
                if (stack != null) {
                    tag.setBoolean("cwt_hasItem", true);
                    tag.setString("cwt_itemName", stack.getDisplayName());

                    boolean isMatching = (boolean) mIsMatchingRotor.invoke(te, stack);
                    tag.setBoolean("cwt_validRotor", isMatching);

                    String dur = "";
                    int durCur = 0;
                    int durMax = 0;
                    if (iCustomDamageItemClass != null && iCustomDamageItemClass.isInstance(stack.getItem())) {
                        int dmg = (int) mGetCustomDamage.invoke(stack.getItem(), stack);
                        int max = (int) mGetMaxCustomDamage.invoke(stack.getItem(), stack);
                        dur = (max - dmg) + "/" + max;
                        durCur = max - dmg;
                        durMax = max;
                    } else if (stack.isItemStackDamageable()) {
                        int dmg = stack.getItemDamage();
                        int max = stack.getMaxDamage();
                        dur = (max - dmg) + "/" + max;
                        durCur = max - dmg;
                        durMax = max;
                    }
                    tag.setString("cwt_itemDur", dur);
                    tag.setInteger("cwt_itemDurCur", durCur);
                    tag.setInteger("cwt_itemDurMax", durMax);
                } else {
                    tag.setBoolean("cwt_hasItem", false);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return tag;
    }
}
