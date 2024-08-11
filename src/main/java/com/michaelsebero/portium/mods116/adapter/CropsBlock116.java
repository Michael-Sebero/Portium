package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import com.michaelsebero.portium.modern.mc.state.StateContainer$Builder;
import com.michaelsebero.portium.modern.mc.util.IItemProvider;
import com.michaelsebero.portium.modern.mc.util.math.shapes.ISelectionContext;
import com.michaelsebero.portium.modern.mc.util.math.shapes.VoxelShape;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * What a 1.16 mod's crops are, made or extended: 1.12's {@link BlockCrops} (so code that holds a crop as one, as 1.16
 * code holds it as a {@code CropsBlock}, gets it), made from 1.16's properties, with 1.16's crop methods that differ
 * from 1.12's: the seeds item, the ground it grows on, random growth, bonemeal, shape, state container and drops (a
 * 1.16 crop drops by its loot table; 1.12's would drop wheat). Mystical Agriculture's crops are these.
 */
public class CropsBlock116 extends BlockCrops {

    /** Where a soil check is being made, for {@link #isValidGround}'s world and position (1.12's check has only the state). */
    private static final ThreadLocal<Object[]> SOIL_AT = new ThreadLocal<>();
    private static final ThreadLocal<Object[]> DROPS_AT = new ThreadLocal<>();

    public CropsBlock116(Block$Properties properties) {
        super();
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
    }

    // ---- State container: 1.16's, so a mod's crop can have its own age property and others ----

    @Srg("func_206840_a")
    protected void fillStateContainer(StateContainer$Builder<Block, IBlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        StateContainer$Builder<Block, IBlockState> builder = new StateContainer$Builder<>(this);
        fillStateContainer(builder);
        return builder.build();
    }

    // ---- Seeds ----

    @Srg("func_199772_f")
    protected IItemProvider getSeedsItem() {
        return (IItemProvider) (Object) Items.WHEAT_SEEDS;
    }

    @Override
    protected Item getSeed() {
        return getSeedsItem().asItem();
    }

    /** Without a loot table a 1.16 crop drops its seeds, not 1.12's wheat. */
    @Override
    protected Item getCrop() {
        return getSeed();
    }

    // ---- Ground ----

    @Srg("func_200014_a_")
    protected boolean isValidGround(IBlockState state, @Nullable IBlockAccess world, @Nullable BlockPos pos) {
        return state.getBlock() == Blocks.FARMLAND;
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        Object[] at = SOIL_AT.get();
        return isValidGround(state, at == null ? null : (IBlockAccess) at[0], at == null ? null : (BlockPos) at[1]);
    }

    @Override
    public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
        Object[] outer = SOIL_AT.get();
        SOIL_AT.set(new Object[] {world, pos.down()});
        try {
            return super.canBlockStay(world, pos, state);
        } finally {
            SOIL_AT.set(outer);
        }
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        Object[] outer = SOIL_AT.get();
        SOIL_AT.set(new Object[] {world, pos.down()});
        try {
            return super.canPlaceBlockAt(world, pos);
        } finally {
            SOIL_AT.set(outer);
        }
    }

    // ---- Growth ----

    /** 1.16's random tick, which a mod's crop overrides to grow its own way; by default 1.12's growth. */
    @Srg("func_225542_b_")
    public void randomTick(IBlockState state, WorldServer world, BlockPos pos, Random random) {
        super.updateTick(world, pos, state, random);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world instanceof WorldServer) randomTick(state, (WorldServer) world, pos, random);
        else super.updateTick(world, pos, state, random);
    }

    // ---- Bonemeal: 1.16's methods take a block reader and the server world ----

    @Srg("func_176473_a")
    public boolean canGrow(IBlockAccess world, BlockPos pos, IBlockState state, boolean isClient) {
        return !isMaxAge(state);
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return canGrow((IBlockAccess) world, pos, state, isClient);
    }

    @Srg("func_225535_a_")
    public void performBonemeal(WorldServer world, Random random, BlockPos pos, IBlockState state) {
        super.grow(world, random, pos, state);
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        if (world instanceof WorldServer) performBonemeal((WorldServer) world, random, pos, state);
        else super.grow(world, random, pos, state);
    }

    // ---- Shape: a mod's own, else 1.12's by age (scaled, as a 1.16 crop's age may run past 7) ----

    @Nullable
    @Srg("func_220053_a")
    public VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, ISelectionContext context) {
        return null;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        VoxelShape shape = getShape(state, source, pos, ISelectionContext.dummy());
        if (shape != null && !shape.isEmpty()) return shape.getBoundingBox();
        int max = Math.max(1, getMaxAge());
        int step = Math.min(7, getAge(state) * 7 / max);
        return new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, (step + 1) / 8.0D, 1.0D);
    }

    // ---- Drops: 1.16's getDrops(state, builder) if the mod has its own, else the loot table, else 1.12's ----

    @Srg("func_220076_a")
    public List<ItemStack> getDrops(IBlockState state, net.minecraft.world.storage.loot.LootContext.Builder builder) {
        Object[] at = DROPS_AT.get();
        NonNullList<ItemStack> drops = NonNullList.create();
        if (at != null) tableOrLegacyDrops(drops, (World) at[0], (BlockPos) at[1], state, (Integer) at[2]);
        return drops;
    }

    private static final ClassValue<Boolean> OVERRIDES_DROPS = new ClassValue<Boolean>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("getDrops", IBlockState.class, net.minecraft.world.storage.loot.LootContext.Builder.class).getDeclaringClass() != CropsBlock116.class;
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
    };

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        if (!(world instanceof WorldServer)) {
            super.getDrops(drops, world, pos, state, fortune);
            return;
        }
        if (OVERRIDES_DROPS.get(getClass())) {
            net.minecraft.world.storage.loot.LootContext.Builder builder = new net.minecraft.world.storage.loot.LootContext.Builder((WorldServer) world);
            com.michaelsebero.portium.loot.LootBuilders116.put(builder, "world", world);
            com.michaelsebero.portium.loot.LootBuilders116.put(builder, "block_state", state);
            com.michaelsebero.portium.loot.LootBuilders116.put(builder, "origin", new Vec3d(pos).add(0.5D, 0.5D, 0.5D));
            com.michaelsebero.portium.loot.LootBuilders116.put(builder, "block_entity", ((World) world).getTileEntity(pos));
            com.michaelsebero.portium.loot.LootBuilders116.put(builder, "tool", com.michaelsebero.portium.loot.BlockLoot116.harvestTool());
            com.michaelsebero.portium.loot.LootBuilders116.put(builder, "this_entity", com.michaelsebero.portium.loot.BlockLoot116.harvestBreaker());
            Object[] outer = DROPS_AT.get();
            DROPS_AT.set(new Object[] {world, pos, fortune});
            try {
                drops.addAll(getDrops(state, builder));
                return;
            } catch (RuntimeException | LinkageError e) {
                com.michaelsebero.portium.mods116.ModernFailures.add("Crop " + getRegistryName() + "'s own drops failed, so it drops by its loot table", e);
            } finally {
                DROPS_AT.set(outer);
            }
        }
        tableOrLegacyDrops(drops, (World) world, pos, state, fortune);
    }

    private void tableOrLegacyDrops(NonNullList<ItemStack> drops, World world, BlockPos pos, IBlockState state, int fortune) {
        List<ItemStack> table = com.michaelsebero.portium.loot.BlockLoot116.drops(this, null, state, world, pos, fortune);
        if (table != null) drops.addAll(table);
        else super.getDrops(drops, world, pos, state, fortune);
    }
}
