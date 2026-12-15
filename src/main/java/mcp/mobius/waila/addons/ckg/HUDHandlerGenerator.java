package mcp.mobius.waila.addons.ckg;

import static mcp.mobius.waila.api.SpecialChars.ALIGNRIGHT;
import static mcp.mobius.waila.api.SpecialChars.TAB;
import static mcp.mobius.waila.utils.NumberFormatUtil.formatNumber;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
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

public class HUDHandlerGenerator implements IWailaDataProvider {

    private static final String[] TIER_NAMES = { "Low", "Medium", "High", "Extreme" };

    private static Class<?> windClass;
    private static Class<?> waterClass;
    private static Class<?> generatorClass;
    private static Class<?> rotorSlotClass;

    private static Method mWindKuOutput;
    private static Method mWaterKuOutput;
    private static Method mGetProduction;
    private static Method mSlotGet;
    private static Method mSlotIsEmpty;
    private static Method mSlotAccepts;

    private static Field fRotorSlotWind;
    private static Field fRotorSlotWater;
    private static Field fWindType;
    private static Field fWaterType;
    private static Field fGenType;
    private static Field fGenEUStorage;
    private static Field fGenMaxStorage;

    private static Class<?> iCustomDamageItemClass;
    private static Method mGetCustomDamage;
    private static Method mGetMaxCustomDamage;

    private static boolean initialized = false;
    private static boolean reflectionFailed = false;

    private static void initReflection() {
        if (initialized) return;
        initialized = true;
        try {
            windClass = Class
                    .forName("com.lulan.compactkineticgenerators.tileentity.wind.WindKineticGeneratorTileEntity");
            waterClass = Class
                    .forName("com.lulan.compactkineticgenerators.tileentity.water.WaterKineticGeneratorTileEntity");
            generatorClass = Class
                    .forName("com.lulan.compactkineticgenerators.tileentity.converter.KineticGeneratorTileEntity");
            rotorSlotClass = Class.forName("ic2.core.block.invslot.InvSlotConsumableClass");

            mWindKuOutput = windClass.getMethod("getKuOutput");
            mWaterKuOutput = waterClass.getMethod("getKuOutput");
            mGetProduction = generatorClass.getMethod("getproduction");

            mSlotGet = rotorSlotClass.getMethod("get");
            mSlotIsEmpty = rotorSlotClass.getMethod("isEmpty");
            mSlotAccepts = rotorSlotClass.getMethod("accepts", ItemStack.class);

            fRotorSlotWind = windClass.getField("rotorSlot");
            fRotorSlotWater = waterClass.getField("rotorSlot");
            fWindType = windClass.getField("ckwmType");
            fWaterType = waterClass.getField("ckwaType");
            fGenType = generatorClass.getField("type");
            fGenEUStorage = generatorClass.getField("EUstorage");

            fGenMaxStorage = generatorClass.getDeclaredField("MaxStorage");
            fGenMaxStorage.setAccessible(true);

            iCustomDamageItemClass = Class.forName("ic2.api.item.ICustomDamageItem");
            mGetCustomDamage = iCustomDamageItemClass.getMethod("getCustomDamage", ItemStack.class);
            mGetMaxCustomDamage = iCustomDamageItemClass.getMethod("getMaxCustomDamage", ItemStack.class);
        } catch (Exception e) {
            reflectionFailed = true;
        }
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

    private static String tierName(int type) {
        return type >= 0 && type < TIER_NAMES.length ? TIER_NAMES[type] : String.valueOf(type);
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

            if (tag.hasKey("ckg_hasItem")) {
                if (ConfigHandler.instance().getConfig("ckg.showRotor", true)) {
                    if (tag.getBoolean("ckg_hasItem")) {
                        String itemName = extractMaterial(tag.getString("ckg_itemName"));
                        String itemDur = tag.getString("ckg_itemDur");
                        boolean validRotor = tag.getBoolean("ckg_validRotor");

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

                if (ConfigHandler.instance().getConfig("ckg.showRotorDurability", true)
                        && tag.getBoolean("ckg_hasItem")) {
                    int durCur = tag.getInteger("ckg_itemDurCur");
                    int durMax = tag.getInteger("ckg_itemDurMax");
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
            }

            if (tag.hasKey("ckg_ku")) {
                if (ConfigHandler.instance().getConfig("ckg.showKuOutput", true)) {
                    int ku = tag.getInteger("ckg_ku");
                    if (ku > 0) {
                        currenttip.add(
                                String.format(
                                        "%s%s\u00a7a%s\u00a7r kU",
                                        outputStr,
                                        TAB + ALIGNRIGHT,
                                        formatNumber(ku)));
                    }
                }
            }

            if (ConfigHandler.instance().getConfig("ckg.showBuffer", true) && tag.hasKey("ckg_capacity")) {
                long energy = tag.getLong("ckg_energy");
                long capacity = tag.getLong("ckg_capacity");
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

            if (ConfigHandler.instance().getConfig("ckg.showProduction", true) && tag.hasKey("ckg_production")) {
                double production = tag.getDouble("ckg_production");
                if (production > 0) {
                    String productionFormatted = (production % 1 == 0) ? formatNumber((long) production)
                            : String.format("%.1f", production);
                    currenttip.add(
                            String.format(
                                    "%s%s\u00a7a%s\u00a7r EU/t",
                                    outputStr,
                                    TAB + ALIGNRIGHT,
                                    productionFormatted));
                }
            }

            if (ConfigHandler.instance().getConfig("ckg.showTier", true) && tag.hasKey("ckg_tier")) {
                int type = tag.getInteger("ckg_tier");
                currenttip.add(String.format("Tier:%s%s%s\u00a7r", TAB + ALIGNRIGHT, "\u00a7f", tierName(type)));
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
        initReflection();
        if (reflectionFailed || te == null) {
            return tag;
        }

        try {
            if (windClass.isInstance(te) || waterClass.isInstance(te)) {
                boolean isWind = windClass.isInstance(te);

                Method kuMethod = isWind ? mWindKuOutput : mWaterKuOutput;
                Field rotorField = isWind ? fRotorSlotWind : fRotorSlotWater;
                Field typeField = isWind ? fWindType : fWaterType;

                int ku = (int) kuMethod.invoke(te);
                int type = typeField.getInt(te);

                tag.setInteger("ckg_ku", ku);
                tag.setInteger("ckg_tier", type);

                Object slot = rotorField.get(te);
                if (slot != null && !(boolean) mSlotIsEmpty.invoke(slot)) {
                    ItemStack stack = (ItemStack) mSlotGet.invoke(slot);
                    if (stack != null) {
                        tag.setBoolean("ckg_hasItem", true);
                        tag.setString("ckg_itemName", stack.getDisplayName());
                        tag.setBoolean("ckg_validRotor", (boolean) mSlotAccepts.invoke(slot, stack));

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
                        tag.setString("ckg_itemDur", dur);
                        tag.setInteger("ckg_itemDurCur", durCur);
                        tag.setInteger("ckg_itemDurMax", durMax);
                    } else {
                        tag.setBoolean("ckg_hasItem", false);
                    }
                } else {
                    tag.setBoolean("ckg_hasItem", false);
                }
            } else if (generatorClass.isInstance(te)) {
                double energyStored = fGenEUStorage.getDouble(te);
                int capacity = fGenMaxStorage.getInt(te);
                double production = (double) mGetProduction.invoke(te);
                int type = fGenType.getInt(te);

                tag.setLong("ckg_energy", Math.round(energyStored));
                tag.setLong("ckg_capacity", capacity);
                tag.setDouble("ckg_production", production);
                tag.setInteger("ckg_tier", type);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return tag;
    }
}
