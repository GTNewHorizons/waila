package mcp.mobius.waila.addons.ic2;

import static mcp.mobius.waila.api.SpecialChars.ALIGNRIGHT;
import static mcp.mobius.waila.api.SpecialChars.TAB;
import static mcp.mobius.waila.utils.NumberFormatUtil.formatNumber;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

public class HUDHandlerKineticGenerator implements IWailaDataProvider {

    private static final int MAX_TANKS = 2;

    private static Class<?> windClass;
    private static Class<?> waterClass;
    private static Class<?> electricClass;
    private static Class<?> manualClass;
    private static Class<?> steamClass;
    private static Class<?> stirlingClass;
    private static Class<?> rotorSlotClass;

    private static Class<?> iCustomDamageItemClass;
    private static Method mGetCustomDamage;
    private static Method mGetMaxCustomDamage;

    private static boolean initialized = false;
    private static boolean reflectionFailed = false;

    private static final Map<String, Field> FIELD_CACHE = new HashMap<>();
    private static final Map<String, Method> METHOD_CACHE = new HashMap<>();

    private static void initReflection() {
        if (initialized) return;
        initialized = true;
        try {
            String base = "ic2.core.block.kineticgenerator.tileentity.";
            windClass = Class.forName(base + "TileEntityWindKineticGenerator");
            waterClass = Class.forName(base + "TileEntityWaterKineticGenerator");
            electricClass = Class.forName(base + "TileEntityElectricKineticGenerator");
            manualClass = Class.forName(base + "TileEntityManualKineticGenerator");
            steamClass = Class.forName(base + "TileEntitySteamKineticGenerator");
            stirlingClass = Class.forName(base + "TileEntityStirlingKineticGenerator");
            rotorSlotClass = Class.forName("ic2.core.block.invslot.InvSlotConsumableClass");

            iCustomDamageItemClass = Class.forName("ic2.api.item.ICustomDamageItem");
            mGetCustomDamage = iCustomDamageItemClass.getMethod("getCustomDamage", ItemStack.class);
            mGetMaxCustomDamage = iCustomDamageItemClass.getMethod("getMaxCustomDamage", ItemStack.class);
        } catch (Exception e) {
            reflectionFailed = true;
        }
    }

    private static Field findField(Class<?> cls, String name) {
        String key = cls.getName() + "." + name;
        if (FIELD_CACHE.containsKey(key)) return FIELD_CACHE.get(key);
        Field result = null;
        for (Class<?> c = cls; c != null && result == null; c = c.getSuperclass()) {
            try {
                result = c.getDeclaredField(name);
                result.setAccessible(true);
            } catch (NoSuchFieldException ignored) {}
        }
        FIELD_CACHE.put(key, result);
        return result;
    }

    private static Method findMethod(Class<?> cls, String name) {
        return findMethod(cls, name, new Class<?>[0]);
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>... params) {
        String key = cls.getName() + "." + name + java.util.Arrays.toString(params);
        if (METHOD_CACHE.containsKey(key)) return METHOD_CACHE.get(key);
        Method result = null;
        for (Class<?> c = cls; c != null && result == null; c = c.getSuperclass()) {
            try {
                result = c.getDeclaredMethod(name, params);
                result.setAccessible(true);
            } catch (NoSuchMethodException ignored) {}
        }
        METHOD_CACHE.put(key, result);
        return result;
    }

    private static double num(Object te, String fieldName) {
        Field f = findField(te.getClass(), fieldName);
        if (f == null) return Double.NaN;
        try {
            Object v = f.get(te);
            return v instanceof Number ? ((Number) v).doubleValue() : Double.NaN;
        } catch (Exception e) {
            return Double.NaN;
        }
    }

    private static Object fieldObj(Object te, String fieldName) {
        Field f = findField(te.getClass(), fieldName);
        if (f == null) return null;
        try {
            return f.get(te);
        } catch (Exception e) {
            return null;
        }
    }

    private static double callNum(Object obj, String methodName) {
        if (obj == null) return Double.NaN;
        Method m = findMethod(obj.getClass(), methodName);
        if (m == null) return Double.NaN;
        try {
            Object v = m.invoke(obj);
            return v instanceof Number ? ((Number) v).doubleValue() : Double.NaN;
        } catch (Exception e) {
            return Double.NaN;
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
            if (!tag.getBoolean("ick_machine")) return currenttip;

            String outputStr = LangUtil.translateG("hud.msg.output");
            String storedStr = LangUtil.translateG("hud.msg.stored");

            if (ConfigHandler.instance().getConfig("ic2.machine.fluid")) {
                int tanks = tag.getInteger("ick_tankCount");
                for (int i = 0; i < tanks && i < MAX_TANKS; i++) {
                    int amount = tag.getInteger("ick_fluid" + i + "Amount");
                    if (amount > 0) {
                        currenttip.add(
                                SpecialChars.getRenderString(
                                        "waila.fluid",
                                        tag.getString("ick_fluid" + i + "Reg"),
                                        tag.getString("ick_fluid" + i + "Name"),
                                        String.valueOf(amount),
                                        String.valueOf(tag.getInteger("ick_fluid" + i + "Capacity"))));
                    }
                }
            }

            if (ConfigHandler.instance().getConfig("ic2.storage")) {
                long capacity = tag.getLong("ick_capacity");
                if (capacity > 0) {
                    long stored = (long) Math.min(tag.getDouble("ick_energy"), capacity);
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
                                        storedStr,
                                        TAB + ALIGNRIGHT,
                                        formatNumber(stored),
                                        formatNumber(capacity)));
                    }
                }
            }

            if (ConfigHandler.instance().getConfig("ic2.machine.rotor") && tag.hasKey("ick_hasItem")) {
                if (tag.getBoolean("ick_hasItem")) {
                    String itemName = extractMaterial(tag.getString("ick_itemName"));
                    String itemDur = tag.getString("ick_itemDur");
                    boolean validRotor = tag.getBoolean("ick_validRotor");

                    if (!itemDur.isEmpty()) {
                        String nameColor = validRotor ? "§f" : "§c";
                        currenttip.add(String.format("Rotor:%s%s%s§r", TAB + ALIGNRIGHT, nameColor, itemName));
                    } else {
                        currenttip.add(String.format("Slot:%s§f%s§r", TAB + ALIGNRIGHT, itemName));
                    }
                } else {
                    currenttip.add(String.format("Rotor:%s§cNone§r", TAB + ALIGNRIGHT));
                }
            }

            if (ConfigHandler.instance().getConfig("ic2.machine.rotorDurability") && tag.hasKey("ick_hasItem")
                    && tag.getBoolean("ick_hasItem")) {
                int durCur = tag.getInteger("ick_itemDurCur");
                int durMax = tag.getInteger("ick_itemDurMax");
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

            if (ConfigHandler.instance().getConfig("ic2.machine.ku")) {
                int kuOut = tag.getInteger("ick_kuOut");
                if (kuOut > 0) {
                    currenttip.add(String.format("%s%s§a%s§r kU", outputStr, TAB + ALIGNRIGHT, formatNumber(kuOut)));
                }
                int maxKu = tag.getInteger("ick_maxKu");
                if (maxKu > 0) {
                    int ku = tag.getInteger("ick_ku");
                    currenttip.add(
                            String.format(
                                    "kU Buffer:%s§f%s§r / §f%s§r kU",
                                    TAB + ALIGNRIGHT,
                                    formatNumber(ku),
                                    formatNumber(maxKu)));
                }
            }

            if (ConfigHandler.instance().getConfig("ic2.machine.heat")) {
                int maxHeat = tag.getInteger("ick_maxHeat");
                if (maxHeat > 0) {
                    int heat = tag.getInteger("ick_heat");
                    double ratio = Math.max(0.0, Math.min(1.0, (double) heat / maxHeat));
                    currenttip.add(
                            SpecialChars.getRenderString(
                                    "waila.bar",
                                    String.format("Heat: %d / %d", heat, maxHeat),
                                    String.valueOf(0xFFFF6666),
                                    String.valueOf(0xFFAA0000),
                                    String.valueOf(ratio)));
                }
            }

            if (ConfigHandler.instance().getConfig("ic2.machine.extra")) {
                int wind = tag.getInteger("ick_wind");
                if (wind > 0) {
                    currenttip.add(String.format("Wind:%s§f%s§r", TAB + ALIGNRIGHT, formatNumber(wind)));
                }
                if (tag.hasKey("ick_motor")) {
                    currenttip.add(String.format("Motor:%s§f%s§r", TAB + ALIGNRIGHT, tag.getString("ick_motor")));
                }
                if (tag.hasKey("ick_turbine")) {
                    currenttip.add(String.format("Turbine:%s§f%s§r", TAB + ALIGNRIGHT, tag.getString("ick_turbine")));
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
        initReflection();
        if (reflectionFailed || te == null || isCkgTile(te)) {
            return tag;
        }

        try {
            tag.setBoolean("ick_machine", true);

            FluidTank[] tanks = findFluidTanks(te);
            int written = 0;
            for (FluidTank tank : tanks) {
                if (written >= MAX_TANKS) break;
                if (tank == null || tank.getFluid() == null) continue;
                String i = String.valueOf(written);
                tag.setString("ick_fluid" + i + "Reg", tank.getFluid().getFluid().getName());
                tag.setString("ick_fluid" + i + "Name", tank.getFluid().getLocalizedName());
                tag.setInteger("ick_fluid" + i + "Amount", tank.getFluidAmount());
                tag.setInteger("ick_fluid" + i + "Capacity", tank.getCapacity());
                written++;
            }
            tag.setInteger("ick_tankCount", written);

            if (windClass.isInstance(te) || waterClass.isInstance(te)) {
                boolean isWind = windClass.isInstance(te);
                double kuOut = callNum(te, "getKuOutput");
                tag.setInteger("ick_kuOut", (int) kuOut);

                if (isWind) {
                    double wind = callNum(te, "getWindStrength");
                    if (!Double.isNaN(wind)) {
                        tag.setInteger("ick_wind", (int) wind);
                    }
                }

                Object slot = fieldObj(te, "rotorSlot");
                writeRotorSlot(tag, slot);
            } else if (electricClass.isInstance(te)) {
                Object comp = fieldObj(te, "energy");
                if (comp != null) {
                    double energy = callNum(comp, "getEnergy");
                    double capacity = callNum(comp, "getCapacity");
                    if (!Double.isNaN(energy)) {
                        tag.setDouble("ick_energy", energy);
                    }
                    if (!Double.isNaN(capacity) && capacity > 0) {
                        tag.setLong("ick_capacity", Math.round(capacity));
                    }
                }

                tag.setInteger("ick_ku", (int) num(te, "ku"));
                double maxKu = callNum(te, "getMaxKU");
                if (Double.isNaN(maxKu)) {
                    maxKu = num(te, "maxKU");
                }
                tag.setInteger("ick_maxKu", (int) maxKu);

                Object motorSlot = fieldObj(te, "slotMotor");
                ItemStack motor = getSlotStack(motorSlot);
                if (motor != null) {
                    tag.setString("ick_motor", motor.getDisplayName());
                }
            } else if (manualClass.isInstance(te)) {
                tag.setInteger("ick_ku", (int) num(te, "currentKU"));
                tag.setInteger("ick_maxKu", (int) num(te, "maxKU"));
            } else if (steamClass.isInstance(te)) {
                double kuOut = num(te, "kUoutput");
                if (!Double.isNaN(kuOut)) {
                    tag.setInteger("ick_kuOut", (int) kuOut);
                }
                Object turbineSlot = fieldObj(te, "turbineSlot");
                ItemStack turbine = getSlotStack(turbineSlot);
                if (turbine != null) {
                    tag.setString("ick_turbine", turbine.getDisplayName());
                }
            } else if (stirlingClass.isInstance(te)) {
                tag.setInteger("ick_heat", (int) num(te, "heatbuffer"));
                tag.setInteger("ick_maxHeat", (int) num(te, "maxHeatbuffer"));
                tag.setInteger("ick_ku", (int) num(te, "kUBuffer"));
                tag.setInteger("ick_maxKu", (int) num(te, "maxkUBuffer"));
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return tag;
    }

    private static boolean isCkgTile(TileEntity te) {
        for (Class<?> c = te.getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().startsWith("com.lulan.compactkineticgenerators")) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack getSlotStack(Object slot) {
        if (slot == null) return null;
        Method m = findMethod(slot.getClass(), "get");
        if (m == null) return null;
        try {
            return (ItemStack) m.invoke(slot);
        } catch (Exception e) {
            return null;
        }
    }

    private static void writeRotorSlot(NBTTagCompound tag, Object slot) {
        if (slot == null) {
            tag.setBoolean("ick_hasItem", false);
            return;
        }
        Method isEmpty = findMethod(slot.getClass(), "isEmpty");
        try {
            if (isEmpty != null && (boolean) isEmpty.invoke(slot)) {
                tag.setBoolean("ick_hasItem", false);
                return;
            }
        } catch (Exception ignored) {}

        ItemStack stack = getSlotStack(slot);
        if (stack == null) {
            tag.setBoolean("ick_hasItem", false);
            return;
        }

        tag.setBoolean("ick_hasItem", true);
        tag.setString("ick_itemName", stack.getDisplayName());

        Method accepts = findMethod(slot.getClass(), "accepts", ItemStack.class);
        boolean valid = false;
        if (accepts != null) {
            try {
                valid = (boolean) accepts.invoke(slot, stack);
            } catch (Exception ignored) {}
        }
        tag.setBoolean("ick_validRotor", valid);

        String dur = "";
        int durCur = 0;
        int durMax = 0;
        try {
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
        } catch (Exception ignored) {}
        tag.setString("ick_itemDur", dur);
        tag.setInteger("ick_itemDurCur", durCur);
        tag.setInteger("ick_itemDurMax", durMax);
    }
}
