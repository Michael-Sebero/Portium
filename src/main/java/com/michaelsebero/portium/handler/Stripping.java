package com.michaelsebero.portium.handler;

import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockNewLog;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;

import javax.annotation.Nullable;
import java.util.Map;

/** Which blocks an axe strips into which (1.13): logs into stripped logs, wood into stripped wood. */
public final class Stripping {

    /** 1.16 mods' own logs and their stripped blocks ({@code AxeItem.STRIPPABLES}, which Biomes O' Plenty adds to). */
    private static Map<Object, Object> modStrippables = new java.util.HashMap<>();
    /** 1.16 mods' own soils and what a hoe tills them into ({@code HoeItem.TILLABLES}). */
    private static Map<Object, Object> modTillables = new java.util.HashMap<>();

    public static Map<Object, Object> modStrippables() {
        return modStrippables;
    }

    public static void setModStrippables(Map<Object, Object> map) {
        modStrippables = map == null ? new java.util.HashMap<>() : map;
    }

    public static Map<Object, Object> modTillables() {
        return modTillables;
    }

    public static void setModTillables(Map<Object, Object> map) {
        modTillables = map == null ? new java.util.HashMap<>() : map;
    }

    /** 1.16 mods' own blocks a shovel flattens into paths ({@code ShovelItem.FLATTENABLES}). */
    private static Map<Object, Object> modFlattenables = new java.util.HashMap<>();

    public static Map<Object, Object> modFlattenables() {
        return modFlattenables;
    }

    public static void setModFlattenables(Map<Object, Object> map) {
        modFlattenables = map == null ? new java.util.HashMap<>() : map;
    }

    /** What a shovel flattens a mod's block into, or null. */
    @Nullable
    public static IBlockState flatten(IBlockState state) {
        Object flat = modFlattenables.get(state.getBlock());
        return flat instanceof IBlockState ? (IBlockState) flat : null;
    }

    /** What a hoe tills a mod's block into, or null. */
    @Nullable
    public static IBlockState till(IBlockState state) {
        Object tilled = modTillables.get(state.getBlock());
        return tilled instanceof IBlockState ? (IBlockState) tilled : null;
    }

    @Nullable
    public static IBlockState strip(IBlockState state) {
        Block block = state.getBlock();
        Object own = modStrippables.get(block);
        if (own instanceof Block) {
            IBlockState stripped = ((Block) own).getDefaultState();
            if (state.getPropertyKeys().contains(BlockRotatedPillar.AXIS) && stripped.getPropertyKeys().contains(BlockRotatedPillar.AXIS)) {
                stripped = stripped.withProperty(BlockRotatedPillar.AXIS, state.getValue(BlockRotatedPillar.AXIS));
            }
            return stripped;
        }
        Block modern = PortiumBlocks.STRIPPED_120.get(block);
        if (modern != null) return withAxis(modern, state.getValue(BlockRotatedPillar.AXIS));
        Block stripped = strippedNether(block);
        if (stripped != null) return withAxis(stripped, state.getValue(BlockRotatedPillar.AXIS));
        if (PortiumBlocks.STRIPPED_LOGS.isEmpty()) return null;
        if (block == Blocks.LOG) return fromVanillaLog(state, state.getValue(BlockOldLog.VARIANT));
        if (block == Blocks.LOG2) return fromVanillaLog(state, state.getValue(BlockNewLog.VARIANT));
        for (Map.Entry<BlockPlanks.EnumType, Block> entry : PortiumBlocks.WOOD.entrySet()) {
            if (entry.getValue() == block) return withAxis(PortiumBlocks.STRIPPED_WOOD.get(entry.getKey()), state.getValue(BlockRotatedPillar.AXIS));
        }
        return null;
    }

    /**
     * {@link #strip}, then any mod's log: a 1.16 block's own axe hook ({@code getToolModifiedState}), else the stripped block
     * its mod registers under a matching name ({@code stripped_<log>}, {@code <log>_stripped}, {@code stripped_<variant>_log}...).
     */
    @Nullable
    public static IBlockState strip(IBlockState state, @Nullable net.minecraft.world.World world, @Nullable net.minecraft.util.math.BlockPos pos,
            @Nullable net.minecraft.entity.player.EntityPlayer player, net.minecraft.item.ItemStack stack) {
        IBlockState known = strip(state);
        if (known != null) return known;
        IBlockState own = ownAxeState(state, world, pos, player, stack);
        if (own != null && own != state) return own;
        return byName(state);
    }

    // ---- A 1.16 block's own axe hook ----

    private static final ClassValue<java.lang.reflect.Method> TOOL_MODIFIED = new ClassValue<java.lang.reflect.Method>() {
        @Override
        protected java.lang.reflect.Method computeValue(Class<?> type) {
            for (Class<?> at = type; at != null && at != Block.class && !at.getName().startsWith("com.michaelsebero."); at = at.getSuperclass()) {
                for (java.lang.reflect.Method method : at.getDeclaredMethods()) {
                    if ("getToolModifiedState".equals(method.getName()) && method.getParameterCount() == 6
                            && IBlockState.class.isAssignableFrom(method.getReturnType())) {
                        method.setAccessible(true);
                        return method;
                    }
                }
            }
            return null;
        }
    };

    @Nullable
    private static IBlockState ownAxeState(IBlockState state, @Nullable net.minecraft.world.World world, @Nullable net.minecraft.util.math.BlockPos pos,
            @Nullable net.minecraft.entity.player.EntityPlayer player, net.minecraft.item.ItemStack stack) {
        java.lang.reflect.Method hook = TOOL_MODIFIED.get(state.getBlock().getClass());
        if (hook == null) return null;
        try {
            Class<?> toolType = hook.getParameterTypes()[5];
            Object axe = toolType.getMethod("get", String.class).invoke(null, "axe");
            Object result = hook.invoke(state.getBlock(), state, world, pos, player, stack, axe);
            return result instanceof IBlockState ? (IBlockState) result : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    // ---- Any mod's log, by its stripped block's name ----

    /** Each log state's stripped state, once looked up (absent from the map: not looked up yet; NONE: none). */
    private static final Map<IBlockState, IBlockState> BY_NAME = new java.util.concurrent.ConcurrentHashMap<>();
    private static final IBlockState NONE = Blocks.AIR.getDefaultState();

    @Nullable
    private static IBlockState byName(IBlockState state) {
        IBlockState found = BY_NAME.get(state);
        if (found == null) {
            found = findByName(state);
            BY_NAME.put(state, found == null ? NONE : found);
        }
        return found == NONE ? null : found;
    }

    @Nullable
    private static IBlockState findByName(IBlockState state) {
        Block block = state.getBlock();
        net.minecraft.util.ResourceLocation name = block.getRegistryName();
        if (name == null || !isLog(block, state, name.getPath())) return null;
        String path = name.getPath();
        java.util.List<String> candidates = new java.util.ArrayList<>();
        // One block per wood: oak_log, log_oak, redwood_wood...
        candidates.add("stripped_" + path);
        candidates.add(path + "_stripped");
        if (path.contains("log")) {
            candidates.add(path.replaceFirst("log", "stripped_log"));
            candidates.add(path.replaceFirst("log", "log_stripped"));
        }
        if (path.contains("wood")) candidates.add(path.replaceFirst("wood", "stripped_wood"));
        // One block for several woods (a 1.12 mod's log0 with a variant): by the variant's name.
        String variant = variantName(state);
        if (variant != null) {
            for (String kind : new String[] {"log", "wood", "stem"}) {
                candidates.add("stripped_" + variant + "_" + kind);
                candidates.add(variant + "_" + kind + "_stripped");
                candidates.add("stripped_" + kind + "_" + variant);
                candidates.add(kind + "_stripped_" + variant);
            }
        }
        for (String candidate : candidates) {
            if (candidate.equals(path)) continue;
            Block stripped = net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(new net.minecraft.util.ResourceLocation(name.getNamespace(), candidate));
            if (stripped == null || stripped == Blocks.AIR || stripped == block) continue;
            return carryOver(state, stripped.getDefaultState());
        }
        return null;
    }

    /** Whether a block is a log or wood (bark) block: 1.12's log class, or a wooden pillar or block named so. */
    private static boolean isLog(Block block, IBlockState state, String path) {
        if (path.contains("stripped")) return false;
        if (block instanceof BlockLog) return true;
        if (state.getMaterial() != net.minecraft.block.material.Material.WOOD) return false;
        return path.contains("log") || path.contains("wood") || path.contains("stem") || path.contains("hyphae") || path.contains("bark")
                || hasOreName(block, state, "logWood");
    }

    private static boolean hasOreName(Block block, IBlockState state, String ore) {
        net.minecraft.item.Item item = net.minecraft.item.Item.getItemFromBlock(block);
        if (item == net.minecraft.init.Items.AIR) return false;
        int id = net.minecraftforge.oredict.OreDictionary.getOreID(ore);
        for (int held : net.minecraftforge.oredict.OreDictionary.getOreIDs(new net.minecraft.item.ItemStack(item, 1, block.damageDropped(state)))) {
            if (held == id) return true;
        }
        return false;
    }

    /** The name of a log's wood variant ("variant" or "type", as 1.12 mods name the property), or null. */
    @Nullable
    private static String variantName(IBlockState state) {
        for (net.minecraft.block.properties.IProperty<?> property : state.getPropertyKeys()) {
            if (!"variant".equals(property.getName()) && !"type".equals(property.getName()) && !"wood".equals(property.getName())) continue;
            return valueName(property, state).toLowerCase(java.util.Locale.ROOT);
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String valueName(net.minecraft.block.properties.IProperty property, IBlockState state) {
        return property.getName(state.getValue(property));
    }

    /** The stripped state with the log's axis (1.12's log axis or a pillar's) and any property of the same name and value. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static IBlockState carryOver(IBlockState from, IBlockState to) {
        String axis = null;
        for (net.minecraft.block.properties.IProperty property : from.getPropertyKeys()) {
            String value = valueName(property, from);
            if ("axis".equals(property.getName())) axis = value;
            for (net.minecraft.block.properties.IProperty target : to.getPropertyKeys()) {
                if (!target.getName().equals(property.getName()) || "axis".equals(target.getName())) continue;
                com.google.common.base.Optional parsed = target.parseValue(value);
                if (parsed.isPresent()) to = to.withProperty(target, (Comparable) parsed.get());
            }
        }
        if (axis != null) {
            // 1.12's all-bark log (axis "none") stands upright.
            if ("none".equals(axis)) axis = "y";
            for (net.minecraft.block.properties.IProperty target : to.getPropertyKeys()) {
                if (!"axis".equals(target.getName())) continue;
                com.google.common.base.Optional parsed = target.parseValue(axis);
                if (parsed.isPresent()) to = to.withProperty(target, (Comparable) parsed.get());
            }
        }
        return to;
    }

    private static IBlockState fromVanillaLog(IBlockState state, BlockPlanks.EnumType wood) {
        BlockLog.EnumAxis axis = state.getValue(BlockLog.LOG_AXIS);
        // 1.12's all-bark log (axis NONE) is 1.13's wood block.
        if (axis == BlockLog.EnumAxis.NONE) return withAxis(PortiumBlocks.STRIPPED_WOOD.get(wood), EnumFacing.Axis.Y);
        EnumFacing.Axis pillarAxis = axis == BlockLog.EnumAxis.X ? EnumFacing.Axis.X : axis == BlockLog.EnumAxis.Z ? EnumFacing.Axis.Z : EnumFacing.Axis.Y;
        return withAxis(PortiumBlocks.STRIPPED_LOGS.get(wood), pillarAxis);
    }

    /** 1.16's crimson and warped stems and hyphae. */
    @Nullable
    private static Block strippedNether(Block block) {
        if (block == null || PortiumBlocks.CRIMSON_STEM == null) return null;
        if (block == PortiumBlocks.CRIMSON_STEM) return PortiumBlocks.STRIPPED_CRIMSON_STEM;
        if (block == PortiumBlocks.WARPED_STEM) return PortiumBlocks.STRIPPED_WARPED_STEM;
        if (block == PortiumBlocks.CRIMSON_HYPHAE) return PortiumBlocks.STRIPPED_CRIMSON_HYPHAE;
        if (block == PortiumBlocks.WARPED_HYPHAE) return PortiumBlocks.STRIPPED_WARPED_HYPHAE;
        return null;
    }

    private static IBlockState withAxis(Block block, EnumFacing.Axis axis) {
        return block.getDefaultState().withProperty(BlockRotatedPillar.AXIS, axis);
    }

    private Stripping() {}
}
