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

public class HUDHandlerMachineMisc implements IWailaDataProvider {

    private static final int MAX_TANKS = 2;

    private static Class<?> blastFurnaceClass;
    private static Class<?> electrolyzerClass;
    private static Class<?> fermenterClass;
    private static Class<?> ironFurnaceClass;
    private static Class<?> latheClass;
    private static Class<?> nukeClass;
    private static Class<?> patternStorageClass;
    private static Class<?> solarDestillerClass;
    private static Class<?> steamGeneratorClass;
    private static Class<?> teleporterClass;
    private static Class<?> teslaClass;
    private static Class<?> electricHeatGeneratorClass;
    private static Class<?> solidHeatGeneratorClass;
    private static Class<?> heatSourceClass;
    private static Class<?> reactorClass;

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
            String base = "ic2.core.block.machine.tileentity.";
            blastFurnaceClass = Class.forName(base + "TileEntityBlastFurnace");
            electrolyzerClass = Class.forName(base + "TileEntityElectrolyzer");
            fermenterClass = Class.forName(base + "TileEntityFermenter");
            ironFurnaceClass = Class.forName(base + "TileEntityIronFurnace");
            latheClass = Class.forName(base + "TileEntityLathe");
            nukeClass = Class.forName(base + "TileEntityNuke");
            patternStorageClass = Class.forName(base + "TileEntityPatternStorage");
            solarDestillerClass = Class.forName(base + "TileEntitySolarDestiller");
            steamGeneratorClass = Class.forName(base + "TileEntitySteamGenerator");
            teleporterClass = Class.forName(base + "TileEntityTeleporter");
            teslaClass = Class.forName(base + "TileEntityTesla");
            electricHeatGeneratorClass = Class
                    .forName("ic2.core.block.heatgenerator.tileentity.TileEntityElectricHeatGenerator");
            solidHeatGeneratorClass = Class
                    .forName("ic2.core.block.heatgenerator.tileentity.TileEntitySolidHeatGenerator");
            heatSourceClass = Class.forName("ic2.core.block.TileEntityHeatSourceInventory");
            reactorClass = Class.forName("ic2.core.block.reactor.tileentity.TileEntityNuclearReactorElectric");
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

    private static boolean bool(Object te, String fieldName) {
        Field f = findField(te.getClass(), fieldName);
        if (f == null) return false;
        try {
            return Boolean.TRUE.equals(f.get(te));
        } catch (Exception e) {
            return false;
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
            if (!tag.getBoolean("ic2x_machine")) return currenttip;

            String outputStr = LangUtil.translateG("hud.msg.output");
            String storedStr = LangUtil.translateG("hud.msg.stored");

            if (ConfigHandler.instance().getConfig("ic2.machine.fluid")) {
                int tanks = tag.getInteger("ic2x_tankCount");
                for (int i = 0; i < tanks && i < MAX_TANKS; i++) {
                    int amount = tag.getInteger("ic2x_fluid" + i + "Amount");
                    if (amount > 0) {
                        currenttip.add(
                                SpecialChars.getRenderString(
                                        "waila.fluid",
                                        tag.getString("ic2x_fluid" + i + "Reg"),
                                        tag.getString("ic2x_fluid" + i + "Name"),
                                        String.valueOf(amount),
                                        String.valueOf(tag.getInteger("ic2x_fluid" + i + "Capacity"))));
                    }
                }
            }

            if (ConfigHandler.instance().getConfig("ic2.storage")) {
                long capacity = tag.getLong("ic2x_capacity");
                if (capacity > 0) {
                    long stored = (long) Math.min(tag.getDouble("ic2x_energy"), capacity);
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
                } else {
                    double energyOnly = tag.getDouble("ic2x_energyOnly");
                    if (energyOnly > 0) {
                        currenttip.add(
                                String.format("%s:%s§f%s§r EU", storedStr, TAB + ALIGNRIGHT, formatNumber(energyOnly)));
                    }
                }
            }

            if (ConfigHandler.instance().getConfig("ic2.machine.progress")) {
                int maxProgress = tag.getInteger("ic2x_maxProgress");
                if (maxProgress > 0) {
                    int progress = Math.min(tag.getInteger("ic2x_progress"), maxProgress);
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
                                    String.valueOf((double) progress / maxProgress)));
                }
            }

            if (ConfigHandler.instance().getConfig("ic2.machine.heat")) {
                double heatOut = tag.getDouble("ic2x_heatOut");
                if (heatOut > 0) {
                    currenttip
                            .add(String.format("%s%s§a%s§r HU/t", outputStr, TAB + ALIGNRIGHT, formatNumber(heatOut)));
                }
                int maxHeatBuf = tag.getInteger("ic2x_maxHeatBuf");
                if (maxHeatBuf > 0) {
                    int heatBuf = tag.getInteger("ic2x_heatBuf");
                    double bufRatio = Math.max(0.0, Math.min(1.0, (double) heatBuf / maxHeatBuf));
                    currenttip.add(
                            SpecialChars.getRenderString(
                                    "waila.bar",
                                    String.format("Heat Buffer: %d / %d", heatBuf, maxHeatBuf),
                                    String.valueOf(0xFFFF8866),
                                    String.valueOf(0xFF8B0000),
                                    String.valueOf(bufRatio)));
                }
                int maxHeat = tag.getInteger("ic2x_maxHeat");
                if (maxHeat > 0) {
                    int heat = tag.getInteger("ic2x_heat");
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
                if (tag.hasKey("ic2x_euOutput")) {
                    currenttip.add(
                            String.format(
                                    "%s%s§a%s§r EU/t",
                                    outputStr,
                                    TAB + ALIGNRIGHT,
                                    formatNumber(tag.getDouble("ic2x_euOutput"))));
                }
                if (tag.hasKey("ic2x_maxKu")) {
                    int maxKu = tag.getInteger("ic2x_maxKu");
                    if (maxKu > 0) {
                        int ku = tag.getInteger("ic2x_ku");
                        currenttip.add(
                                String.format(
                                        "kU Buffer:%s§f%s§r / §f%s§r kU",
                                        TAB + ALIGNRIGHT,
                                        formatNumber(ku),
                                        formatNumber(maxKu)));
                    }
                }
                if (tag.hasKey("ic2x_radiation")) {
                    currenttip.add(
                            String.format(
                                    "Radiation:%s§f%s§r",
                                    TAB + ALIGNRIGHT,
                                    formatNumber(tag.getInteger("ic2x_radiation"))));
                }
                if (tag.hasKey("ic2x_patterns")) {
                    currenttip.add(
                            String.format(
                                    "Patterns:%s§f%s§r / §f%s§r",
                                    TAB + ALIGNRIGHT,
                                    tag.getInteger("ic2x_patterns"),
                                    tag.getInteger("ic2x_maxPatterns")));
                }
                if (tag.getBoolean("ic2x_targetSet")) {
                    currenttip.add(
                            String.format(
                                    "Target:%s§f%d, %d, %d§r",
                                    TAB + ALIGNRIGHT,
                                    tag.getInteger("ic2x_targetX"),
                                    tag.getInteger("ic2x_targetY"),
                                    tag.getInteger("ic2x_targetZ")));
                }
                if (tag.hasKey("ic2x_telEnergy")) {
                    currenttip.add(
                            String.format(
                                    "Energy:%s§f%s§r EU",
                                    TAB + ALIGNRIGHT,
                                    formatNumber(tag.getInteger("ic2x_telEnergy"))));
                }
                if (tag.hasKey("ic2x_sun")) {
                    boolean sun = tag.getBoolean("ic2x_sun");
                    currenttip.add(String.format("Sun:%s%s§r", TAB + ALIGNRIGHT, sun ? "§aVisible" : "§cHidden"));
                }
                if (tag.hasKey("ic2x_sysHeat")) {
                    currenttip.add(
                            String.format("System Heat:%s§f%d§r%%", TAB + ALIGNRIGHT, tag.getInteger("ic2x_sysHeat")));
                }
                if (tag.hasKey("ic2x_calc")) {
                    currenttip.add(
                            String.format("Calcification:%s§f%d§r%%", TAB + ALIGNRIGHT, tag.getInteger("ic2x_calc")));
                }
                if (tag.hasKey("ic2x_steamOut")) {
                    int mb = tag.getInteger("ic2x_steamOut");
                    if (mb > 0) {
                        currenttip.add(String.format("%s%s§f%s§r mB/t", outputStr, TAB + ALIGNRIGHT, formatNumber(mb)));
                    }
                }
                if (tag.hasKey("ic2x_coilCount")) {
                    int coils = tag.getInteger("ic2x_coilCount");
                    if (coils > 0) {
                        currenttip.add(String.format("Coils:%s§f%s§r", TAB + ALIGNRIGHT, formatNumber(coils)));
                        int durMax = tag.getInteger("ic2x_coilDurMax");
                        if (durMax > 0) {
                            int durCur = tag.getInteger("ic2x_coilDurCur");
                            double ratio = Math.max(0.0, Math.min(1.0, (double) durCur / durMax));
                            currenttip.add(
                                    SpecialChars.getRenderString(
                                            "waila.bar",
                                            durCur + " / " + durMax,
                                            String.valueOf(0xFFFFCC66),
                                            String.valueOf(0xFFB26B00),
                                            String.valueOf(ratio)));
                        }
                    }
                }
                if (tag.hasKey("ic2x_fuel")) {
                    int fuel = tag.getInteger("ic2x_fuel");
                    int maxFuel = tag.getInteger("ic2x_maxFuel");
                    if (maxFuel > 0) {
                        double ratio = Math.max(0.0, Math.min(1.0, (double) fuel / maxFuel));
                        currenttip.add(
                                SpecialChars.getRenderString(
                                        "waila.bar",
                                        String.format("Fuel: %d s / %d s", fuel / 20, maxFuel / 20),
                                        String.valueOf(0xFF66FF66),
                                        String.valueOf(0xFF1E7E1E),
                                        String.valueOf(ratio)));
                    } else if (fuel > 0) {
                        currenttip.add(String.format("Fuel:%s§f%s§r", TAB + ALIGNRIGHT, formatNumber(fuel)));
                    }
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
        if (reflectionFailed || te == null) {
            return tag;
        }

        try {
            tag.setBoolean("ic2x_machine", true);

            boolean isReactor = reactorClass != null && reactorClass.isInstance(te);

            FluidTank[] tanks = isReactor ? new FluidTank[MAX_TANKS] : findFluidTanks(te);
            int written = 0;
            for (FluidTank tank : tanks) {
                if (written >= MAX_TANKS) break;
                if (tank == null || tank.getFluid() == null) continue;
                String i = String.valueOf(written);
                tag.setString("ic2x_fluid" + i + "Reg", tank.getFluid().getFluid().getName());
                tag.setString("ic2x_fluid" + i + "Name", tank.getFluid().getLocalizedName());
                tag.setInteger("ic2x_fluid" + i + "Amount", tank.getFluidAmount());
                tag.setInteger("ic2x_fluid" + i + "Capacity", tank.getCapacity());
                written++;
            }
            tag.setInteger("ic2x_tankCount", written);

            if (blastFurnaceClass != null && blastFurnaceClass.isInstance(te)) {
                tag.setInteger("ic2x_progress", (int) num(te, "progress"));
                tag.setInteger("ic2x_maxProgress", (int) num(te, "maxprogress"));
                tag.setInteger("ic2x_heat", (int) num(te, "heat"));
                tag.setInteger("ic2x_maxHeat", (int) num(te, "maxHeat"));
            } else if (fermenterClass != null && fermenterClass.isInstance(te)) {
                tag.setInteger("ic2x_progress", (int) num(te, "progress"));
                tag.setInteger("ic2x_maxProgress", (int) num(te, "maxprogress"));
            } else if (ironFurnaceClass != null && ironFurnaceClass.isInstance(te)) {
                tag.setInteger("ic2x_progress", (int) num(te, "progress"));
                tag.setInteger("ic2x_maxProgress", (int) num(te, "operationLength"));
                tag.setInteger("ic2x_fuel", (int) num(te, "fuel"));
                tag.setInteger("ic2x_maxFuel", (int) num(te, "maxFuel"));
            }

            if (heatSourceClass != null && heatSourceClass.isInstance(te)) {
                double heatOut = callNum(te, "gettransmitHeat");
                if (!Double.isNaN(heatOut)) {
                    tag.setDouble("ic2x_heatOut", heatOut);
                }
                double heatBuf = num(te, "HeatBuffer");
                double maxHeatBuf = num(te, "maxHeatEmitpeerTick");
                if (!Double.isNaN(heatBuf) && !Double.isNaN(maxHeatBuf) && maxHeatBuf > 0) {
                    tag.setInteger("ic2x_heatBuf", (int) heatBuf);
                    tag.setInteger("ic2x_maxHeatBuf", (int) maxHeatBuf);
                }
            }

            if (latheClass != null && latheClass.isInstance(te)) {
                tag.setInteger("ic2x_ku", (int) num(te, "kUBuffer"));
                tag.setInteger("ic2x_maxKu", (int) num(te, "maxKUBuffer"));
            }

            if (nukeClass != null && nukeClass.isInstance(te)) {
                tag.setInteger("ic2x_radiation", (int) num(te, "RadiationRange"));
            }

            if (patternStorageClass != null && patternStorageClass.isInstance(te)) {
                Object patterns = fieldObj(te, "patterns");
                tag.setInteger("ic2x_patterns", patterns instanceof List ? ((List<?>) patterns).size() : 0);
                tag.setInteger("ic2x_maxPatterns", (int) num(te, "maxIndex"));
            }

            if (teslaClass != null && teslaClass.isInstance(te)) {
                writeEnergyComp(tag, fieldObj(te, "energy"));
            }

            if (electricHeatGeneratorClass != null && electricHeatGeneratorClass.isInstance(te)) {
                writeEnergyComp(tag, fieldObj(te, "energy"));
                writeCoilSlot(tag, fieldObj(te, "CoilSlot"));
            }

            if (electrolyzerClass != null && electrolyzerClass.isInstance(te)) {
                double energy = num(te, "energy");
                if (!Double.isNaN(energy)) {
                    tag.setDouble("ic2x_energyOnly", energy);
                }
            }

            if (teleporterClass != null && teleporterClass.isInstance(te)) {
                tag.setBoolean("ic2x_targetSet", bool(te, "targetSet"));
                tag.setInteger("ic2x_targetX", (int) num(te, "targetX"));
                tag.setInteger("ic2x_targetY", (int) num(te, "targetY"));
                tag.setInteger("ic2x_targetZ", (int) num(te, "targetZ"));
                double avail = callNum(te, "getAvailableEnergy");
                if (!Double.isNaN(avail)) {
                    tag.setInteger("ic2x_telEnergy", (int) avail);
                }
            }

            if (solarDestillerClass != null && solarDestillerClass.isInstance(te)) {
                tag.setBoolean("ic2x_sun", bool(te, "sunIsVisible"));
            }

            if (steamGeneratorClass != null && steamGeneratorClass.isInstance(te)) {
                double sysHeat = num(te, "systemheat");
                double maxSysHeat = num(te, "maxsystemheat");
                if (!Double.isNaN(sysHeat) && !Double.isNaN(maxSysHeat) && maxSysHeat > 0) {
                    tag.setInteger("ic2x_sysHeat", (int) (sysHeat / maxSysHeat * 100));
                }
                double calc = num(te, "calcification");
                double maxCalc = num(te, "maxcalcification");
                if (!Double.isNaN(calc) && !Double.isNaN(maxCalc) && maxCalc > 0) {
                    tag.setInteger("ic2x_calc", (int) (calc / maxCalc * 100));
                }
                double steamOut = callNum(te, "getoutputmb");
                if (!Double.isNaN(steamOut)) {
                    tag.setInteger("ic2x_steamOut", (int) steamOut);
                }
            }

            if (solidHeatGeneratorClass != null && solidHeatGeneratorClass.isInstance(te)) {
                tag.setInteger("ic2x_fuel", (int) num(te, "fuel"));
                tag.setInteger("ic2x_maxFuel", (int) num(te, "itemFuelTime"));
            }

            if (isReactor) {
                double euOut = num(te, "output");
                if (!Double.isNaN(euOut)) {
                    tag.setDouble("ic2x_euOutput", euOut);
                }
                tag.setInteger("ic2x_heat", (int) num(te, "heat"));
                tag.setInteger("ic2x_maxHeat", (int) num(te, "maxHeat"));
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return tag;
    }

    private static void writeEnergyComp(NBTTagCompound tag, Object comp) {
        if (comp == null) return;
        double energy = callNum(comp, "getEnergy");
        double capacity = callNum(comp, "getCapacity");
        if (!Double.isNaN(energy)) {
            tag.setDouble("ic2x_energy", energy);
        }
        if (!Double.isNaN(capacity) && capacity > 0) {
            tag.setLong("ic2x_capacity", Math.round(capacity));
        }
    }

    private static void writeCoilSlot(NBTTagCompound tag, Object slot) {
        if (slot == null) return;
        Method sizeM = findMethod(slot.getClass(), "size");
        Method getM = findMethod(slot.getClass(), "get", int.class);
        if (sizeM == null || getM == null) return;

        int count = 0;
        int durCur = 0;
        int durMax = 0;
        try {
            int size = (Integer) sizeM.invoke(slot);
            for (int i = 0; i < size; i++) {
                ItemStack stack = (ItemStack) getM.invoke(slot, i);
                if (stack == null) continue;
                count += stack.stackSize;
                try {
                    if (iCustomDamageItemClass != null && iCustomDamageItemClass.isInstance(stack.getItem())) {
                        int dmg = (int) mGetCustomDamage.invoke(stack.getItem(), stack);
                        int max = (int) mGetMaxCustomDamage.invoke(stack.getItem(), stack);
                        durCur += (max - dmg) * stack.stackSize;
                        durMax += max * stack.stackSize;
                    } else if (stack.isItemStackDamageable()) {
                        durCur += (stack.getMaxDamage() - stack.getItemDamage()) * stack.stackSize;
                        durMax += stack.getMaxDamage() * stack.stackSize;
                    }
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
        if (count > 0) {
            tag.setInteger("ic2x_coilCount", count);
            tag.setInteger("ic2x_coilDurCur", durCur);
            tag.setInteger("ic2x_coilDurMax", durMax);
        }
    }
}
