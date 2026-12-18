package mcp.mobius.waila.addons.gregtech4;

import static mcp.mobius.waila.api.SpecialChars.ALIGNRIGHT;
import static mcp.mobius.waila.api.SpecialChars.TAB;
import static mcp.mobius.waila.utils.NumberFormatUtil.formatNumber;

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

public class HUDHandlerGTMachine implements IWailaDataProvider {

    private static Object invoke(Object target, String methodName) throws Exception {
        Method method = target.getClass().getMethod(methodName);
        return method.invoke(target);
    }

    private static int invokeInt(Object target, String methodName) throws Exception {
        Object result = invoke(target, methodName);
        return result instanceof Number ? ((Number) result).intValue() : 0;
    }

    /** Same as {@link #invokeInt(Object, String)}, but tolerates machines that don't have the method. */
    private static int invokeIntSafe(Object target, String methodName, int fallback) {
        try {
            return invokeInt(target, methodName);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    /**
     * GT energy buffers, chargers and storage units (Charger Box family, Battery Box, AESU, IDSU) all expose rolling
     * average input/output values and have no meaningful recipe voltage.
     */
    private static boolean isAverageEnergyMachine(Object mte) {
        for (Class<?> clazz = mte.getClass(); clazz != null; clazz = clazz.getSuperclass()) {
            String className = clazz.getName();
            if (className.endsWith("GT_MetaTileEntity_ChargerBox") || className.endsWith("GT_MetaTileEntity_BatteryBox")
                    || className.endsWith("GT_MetaTileEntity_BatteryBuffer")
                    || className.endsWith("GT_MetaTileEntity_AESU")
                    || className.endsWith("GT_MetaTileEntity_IDSU")) {
                return true;
            }
        }
        return false;
    }

    private static final int[] VOLTAGES = { 8, 32, 128, 512, 2048, 8192, 32768, 131072, 1000000 };
    private static final String[] TIER_NAMES = { "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV" };

    /** Maps a GT voltage to its tier name (LV, MV, HV...), mirroring GregTech's VOLTAGES table. */
    private static String getTierName(int voltage) {
        if (voltage <= 0) return "";

        int tier = 0;
        while (tier < VOLTAGES.length - 1 && voltage > VOLTAGES[tier]) tier++;
        return TIER_NAMES[tier];
    }

    private static boolean invokeBoolean(Object target, String methodName) throws Exception {
        Object result = invoke(target, methodName);
        return result instanceof Boolean && (Boolean) result;
    }

    private static int readByteField(Object target, String fieldName) throws Exception {
        return target.getClass().getField(fieldName).getByte(target);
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
            if (!tag.getBoolean("gtMachine")) return currenttip;

            /* Fluid content, only if the machine actually holds fluid */
            if (ConfigHandler.instance().getConfig("gregtech4.fluid")) {
                int fluidAmount = tag.getInteger("gtFluidAmount");
                if (fluidAmount > 0) {
                    currenttip.add(
                            SpecialChars.getRenderString(
                                    "waila.fluid",
                                    tag.getString("gtFluidReg"),
                                    tag.getString("gtFluidName"),
                                    String.valueOf(fluidAmount),
                                    String.valueOf(tag.getInteger("gtFluidCapacity"))));
                }
            }

            /* Stored EU (includes charge of battery items in charger-type machines) */
            if (ConfigHandler.instance().getConfig("gregtech4.energy")) {
                int capacity = tag.getInteger("gtCapacity");
                if (capacity > 0) {
                    long stored = tag.getInteger("gtStored");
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

            /* Recipe progress and EU/t consumption */
            if (ConfigHandler.instance().getConfig("gregtech4.progress")) {
                int maxProgress = tag.getInteger("gtMaxProgress");
                if (maxProgress >= 20) {
                    int progress = Math.min(tag.getInteger("gtProgress"), maxProgress);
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
                if (tag.getBoolean("gtRecipeActive")) {
                    int eut = tag.getInteger("gtEUt");
                    if (eut != 0) {
                        currenttip.add(String.format("Usage:%s§f%s§r EU/t", TAB + ALIGNRIGHT, formatNumber(eut)));
                    }
                }
            }

            /*
             * Input / Output voltage. Output is only shown for real producers (generators, battery boxes, storage
             * blocks), not for processing machines.
             */
            if (ConfigHandler.instance().getConfig("gregtech4.voltage")) {
                if (tag.getBoolean("gtAverageEnergy")) {
                    /*
                     * Battery buffers and chargers pass arbitrary amounts of energy, so the nominal tier voltage is not
                     * very useful. Show the rolling average throughput (EU/t) with the machine tier instead.
                     */
                    currenttip.add(
                            String.format(
                                    "%s:%s§f%s§r EU/t (%s)",
                                    LangUtil.translateG("hud.gt4.avg_input"),
                                    TAB + ALIGNRIGHT,
                                    formatNumber(tag.getInteger("gtAverageInput")),
                                    tag.getString("gtAverageInputTier")));
                    currenttip.add(
                            String.format(
                                    "%s:%s§f%s§r EU/t (%s)",
                                    LangUtil.translateG("hud.gt4.avg_output"),
                                    TAB + ALIGNRIGHT,
                                    formatNumber(tag.getInteger("gtAverageOutput")),
                                    tag.getString("gtAverageOutputTier")));
                } else {
                    if (tag.getBoolean("gtEnetInput")) {
                        currenttip.add(
                                String.format(
                                        "%s:%s§f%s§r EU/t",
                                        LangUtil.translateG("hud.msg.input"),
                                        TAB + ALIGNRIGHT,
                                        formatNumber(tag.getInteger("gtInVoltage"))));
                    }
                    if (tag.getBoolean("gtShowOutput")) {
                        currenttip.add(
                                String.format(
                                        "%s:%s§f%s§r EU/t",
                                        LangUtil.translateG("hud.msg.output"),
                                        TAB + ALIGNRIGHT,
                                        formatNumber(tag.getInteger("gtOutVoltage"))));
                    }
                }
            }

            /* Redstone Button Panel / Redstone Strength Display live values */
            if (ConfigHandler.instance().getConfig("gregtech4.redstone") && tag.getBoolean("gt4Redstone")) {
                currenttip.add(
                        String.format(
                                "%s:%s§f%d§r/§f15§r",
                                LangUtil.translateG("hud.gt4.redstone"),
                                TAB + ALIGNRIGHT,
                                tag.getInteger("gt4Strength")));
                if (tag.getBoolean("gt4Panel")) {
                    int panelType = tag.getInteger("gt4Type") % 3;
                    boolean latch = tag.getInteger("gt4Type") >= 3;
                    currenttip.add(
                            String.format(
                                    "%s:%s§f%d§r | %s:%s%s§r",
                                    LangUtil.translateG("hud.gt4.panel"),
                                    TAB + ALIGNRIGHT,
                                    panelType + 1,
                                    LangUtil.translateG("hud.gt4.latch"),
                                    latch ? "§a" : "§c",
                                    LangUtil.translateG(latch ? "hud.gt4.on" : "hud.gt4.off")));
                } else {
                    currenttip.add(
                            String.format(
                                    "%s:%s§f%d§r",
                                    LangUtil.translateG("hud.gt4.display"),
                                    TAB + ALIGNRIGHT,
                                    (tag.getInteger("gt4Type") % 6) + 1));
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
            Object mte = invoke(te, "getMetaTileEntity");
            if (mte == null) return tag;

            tag.setBoolean("gtMachine", true);

            /*
             * Energy buffers/storage (battery buffers, chargers, AESU, IDSU) are pass-through machines: the nominal
             * tier voltage tells nothing about the actual throughput, so report the machine's rolling average
             * input/output instead.
             */
            if (isAverageEnergyMachine(mte)) {
                tag.setBoolean("gtAverageEnergy", true);
                tag.setInteger("gtAverageInput", invokeIntSafe(te, "getAverageElectricInput", 0));
                tag.setInteger("gtAverageOutput", invokeIntSafe(te, "getAverageElectricOutput", 0));

                String inputTier = getTierName(invokeIntSafe(te, "getInputVoltage", 0));
                String outputTier = getTierName(invokeIntSafe(te, "getOutputVoltage", 0));
                if (outputTier.isEmpty()) outputTier = inputTier;
                tag.setString("gtAverageInputTier", inputTier);
                tag.setString("gtAverageOutputTier", outputTier);
            }

            /* Redstone Button Panel / Redstone Strength Display expose their live signal level */
            String metaName = mte.getClass().getName();
            if (metaName.endsWith("GT_MetaTileEntity_RedstoneButtonPanel")
                    || metaName.endsWith("GT_MetaTileEntity_RedstoneStrengthDisplay")) {
                tag.setBoolean("gt4Redstone", true);
                tag.setBoolean("gt4Panel", metaName.endsWith("RedstoneButtonPanel"));
                tag.setInteger("gt4Strength", readByteField(mte, "mRedstoneStrength") & 15);
                tag.setInteger("gt4Type", readByteField(mte, "mType"));
            }

            boolean multiblockProducer = false;
            if (invokeBoolean(mte, "isElectric")) {
                boolean enetInput = invokeBoolean(mte, "isEnetInput");
                boolean enetOutput = invokeBoolean(mte, "isEnetOutput");
                int maxEUOutput = invokeInt(mte, "maxEUOutput");
                tag.setBoolean("gtEnetInput", enetInput);
                /*
                 * Processing machines report isEnetOutput()==true but only actually emit EU when maxEUOutput()>0
                 * (energy-output mode) or when they are pure producers (generators have isEnetInput()==false).
                 * Multiblock generators don't override isEnetOutput() at all, so they are detected by !enetInput &&
                 * maxEUOutput()>0 instead.
                 */
                multiblockProducer = !enetOutput && !enetInput && maxEUOutput > 0;
                boolean showOutput = enetOutput ? (maxEUOutput > 0 || !enetInput) : multiblockProducer;
                tag.setBoolean("gtShowOutput", showOutput);
                tag.setInteger("gtInVoltage", invokeInt(te, "getInputVoltage"));
                /*
                 * getOutputVoltage() returns 0 when isEnetOutput() is false (multiblock generators), fall back to
                 * maxEUOutput() so the Output line shows the nominal EU/t instead of 0.
                 */
                int outVoltage = invokeInt(te, "getOutputVoltage");
                tag.setInteger("gtOutVoltage", outVoltage > 0 || !showOutput ? outVoltage : maxEUOutput);
                /*
                 * Multiblock producers scale their output by rotor/maintenance efficiency (efficiencyPercent() may
                 * exceed 100 for over-efficient rotors).
                 */
                if (multiblockProducer) {
                    try {
                        Object efficiency = invoke(mte, "efficiencyPercent");
                        if (efficiency instanceof Number) {
                            tag.setInteger("gtOutVoltage", maxEUOutput * ((Number) efficiency).intValue() / 100);
                        }
                    } catch (NoSuchMethodException ignored) {
                        /* machine has no efficiency concept */
                    }
                }
                tag.setInteger("gtStored", invokeInt(te, "getStored"));
                tag.setInteger("gtCapacity", invokeInt(te, "getCapacity"));
            }

            Object recipeLogic = invoke(mte, "getRecipeLogic");
            boolean recipeActive = recipeLogic != null && invokeBoolean(recipeLogic, "isActive");
            /*
             * Multiblock producers report their nominal output even when the structure is not formed or the machine is
             * idle - only show Output while a recipe is actually running.
             */
            if (multiblockProducer && !recipeActive) {
                tag.setBoolean("gtShowOutput", false);
            }
            if (recipeLogic != null) {
                tag.setBoolean("gtRecipeActive", recipeActive);
                if (isGeneratorRecipeLogic(recipeLogic)) {
                    /* Generators have no meaningful recipe EUt, their output is shown via Output EU/t */
                } else {
                    tag.setInteger("gtProgress", invokeInt(recipeLogic, "getDisplayProgress"));
                    tag.setInteger("gtMaxProgress", invokeInt(recipeLogic, "getDisplayMaxProgress"));
                    /*
                     * getEUt() returns the recipe's base consumption; every IC2/GT overclocker upgrade multiplies the
                     * real consumption by 4 (and halves the duration), so apply the same scaling the machine itself
                     * uses when it consumes energy.
                     */
                    tag.setInteger("gtEUt", applyOverclockers(te, invokeInt(recipeLogic, "getEUt")));
                }
            }

            try {
                int fluidAmount = invokeInt(mte, "getFluidAmount");
                if (fluidAmount > 0) {
                    Object fluidStack = invoke(mte, "getFluid");
                    String fluidName = "";
                    String fluidRegName = "";
                    if (fluidStack != null) {
                        Object name = invoke(fluidStack, "getLocalizedName");
                        if (name != null) fluidName = name.toString();
                        Object fluid = invoke(fluidStack, "getFluid");
                        if (fluid != null) {
                            Object regName = invoke(fluid, "getName");
                            if (regName != null) fluidRegName = regName.toString();
                        }
                    }
                    tag.setInteger("gtFluidAmount", fluidAmount);
                    tag.setInteger("gtFluidCapacity", invokeInt(mte, "getCapacity"));
                    tag.setString("gtFluidName", fluidName);
                    tag.setString("gtFluidReg", fluidRegName);
                }
            } catch (NoSuchMethodException e) {
                /* Not a fluid-capable machine */
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return tag;
    }

    private static boolean isGeneratorRecipeLogic(Object recipeLogic) {
        for (Class<?> clazz = recipeLogic.getClass(); clazz != null; clazz = clazz.getSuperclass()) {
            if ("gregtechmod.common.recipe.logic.GeneratorRecipeLogic".equals(clazz.getName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Applies the overclocker upgrade multiplier to the base recipe consumption: each overclocker makes the machine
     * consume 4x EU/t (the machine does the same in RecipeLogic#updateRecipeProgress).
     */
    private static int applyOverclockers(Object tileEntity, int baseEUt) {
        if (baseEUt <= 0) return baseEUt;

        try {
            int overclockers = Math.max(0, invokeInt(tileEntity, "getOverclockerUpgradeCount"));
            long result = baseEUt;
            for (int i = 0; i < overclockers && result < Integer.MAX_VALUE; i++) result *= 4L;
            return (int) Math.min(result, Integer.MAX_VALUE);
        } catch (Exception ignored) {
            /* Not an upgradable machine */
            return baseEUt;
        }
    }

}
