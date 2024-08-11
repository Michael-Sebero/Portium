package com.michaelsebero.portium.mods116.shim;

import com.michaelsebero.portium.modern.adapter.IModernBlock;
import com.michaelsebero.portium.modern.mc.util.math.BlockRayTraceResult;
import com.michaelsebero.portium.modern.mc.util.math.shapes.ISelectionContext;
import com.michaelsebero.portium.modern.mc.util.math.shapes.VoxelShape;
import com.michaelsebero.portium.modern.shim.BlockShims;
import com.michaelsebero.portium.mods116.adapter.Block116;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * 1.16's block and block state methods, called on any block: 1.16 blocks ({@link Block116}) answer for themselves,
 * 1.12's blocks through their own methods (a vanilla lever still flips when a mod's deployer uses it).
 */
public final class BlockShims116 {

    // Shapes

    public static VoxelShape getShape(Block block, IBlockState state, IBlockAccess world, BlockPos pos, ISelectionContext context) {
        if (block instanceof Block116) return ((Block116) block).getShape(state, world, pos, context);
        return BlockShims.getShape(block, state, world, pos);
    }

    public static VoxelShape getCollisionShape(Block block, IBlockState state, IBlockAccess world, BlockPos pos, ISelectionContext context) {
        if (block instanceof Block116) return ((Block116) block).getCollisionShape(state, world, pos, context);
        return BlockShims.getCollisionShape(block, state, world, pos);
    }

    public static VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return getShape(state.getBlock(), state, world, pos, ISelectionContext.dummy());
    }

    public static VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, ISelectionContext context) {
        return getShape(state.getBlock(), state, world, pos, context);
    }

    public static VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return getCollisionShape(state.getBlock(), state, world, pos, ISelectionContext.dummy());
    }

    public static VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, ISelectionContext context) {
        return getCollisionShape(state.getBlock(), state, world, pos, context);
    }

    public static VoxelShape getRenderShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        Block block = state.getBlock();
        if (block instanceof Block116) return ((Block116) block).getRenderShape(state, world, pos);
        return getShape(block, state, world, pos, ISelectionContext.dummy());
    }

    public static VoxelShape getRayTraceShape(IBlockState state, IBlockAccess world, BlockPos pos, ISelectionContext context) {
        Block block = state.getBlock();
        if (block instanceof Block116) return ((Block116) block).getRayTraceShape(state, world, pos, context);
        return getCollisionShape(block, state, world, pos, context);
    }

    // Clicks

    public static EnumActionResult onBlockActivated(Block block, IBlockState state, World world, BlockPos pos, EntityPlayer player, EnumHand hand,
                                                    BlockRayTraceResult hit) {
        if (block instanceof Block116) return ((Block116) block).onBlockActivated(state, world, pos, player, hand, hit);
        Vec3d at = hit.getHitVec();
        boolean used = block.onBlockActivated(world, pos, state, player, hand, hit.getFace(), (float) (at.x - pos.getX()), (float) (at.y - pos.getY()),
                (float) (at.z - pos.getZ()));
        return used ? EnumActionResult.SUCCESS : EnumActionResult.PASS;
    }

    public static EnumActionResult onBlockActivated(IBlockState state, World world, EntityPlayer player, EnumHand hand, BlockRayTraceResult hit) {
        return onBlockActivated(state.getBlock(), state, world, hit.getPos(), player, hand, hit);
    }

    public static void onBlockClicked(IBlockState state, World world, BlockPos pos, EntityPlayer player) {
        Block block = state.getBlock();
        if (block instanceof Block116) {
            ((Block116) block).onBlockClicked(state, world, pos, player);
        } else {
            block.onBlockClicked(world, pos, player);
        }
    }

    // Updates

    /** 1.16's shape update; 1.12's blocks don't change shape for their neighbours. */
    public static IBlockState updatePostPlacement(IBlockState state, EnumFacing facing, IBlockState facingState, World world, BlockPos pos,
                                                  BlockPos facingPos) {
        Block block = state.getBlock();
        if (block instanceof IModernBlock) return ((IModernBlock) block).updatePostPlacement(state, facing, facingState, world, pos, facingPos);
        return state;
    }

    public static void neighborChanged(IBlockState state, World world, BlockPos pos, Block from, BlockPos fromPos, boolean isMoving) {
        Block block = state.getBlock();
        if (block instanceof Block116) {
            ((Block116) block).neighborChanged(state, world, pos, from, fromPos, isMoving);
        } else {
            state.neighborChanged(world, pos, from, fromPos);
        }
    }

    public static boolean isValidPosition(IBlockState state, World world, BlockPos pos) {
        return BlockShims.isValidPosition(state, world, pos);
    }

    // Forge's

    public static ItemStack getPickBlock(IBlockState state, RayTraceResult target, IBlockAccess world, BlockPos pos, EntityPlayer player) {
        Block block = state.getBlock();
        if (block instanceof Block116) return ((Block116) block).getPickBlock(state, target, world, pos, player);
        return block.getPickBlock(state, target, world instanceof World ? (World) world : player.world, pos, player);
    }

    private BlockShims116() {}

    /** 1.16's {@code HorizontalBlock.HORIZONTAL_FACING}, whatever class it's read through. */
    public static net.minecraft.block.properties.PropertyDirection horizontalFacing() {
        return net.minecraft.block.BlockHorizontal.FACING;
    }

    private static final net.minecraft.block.properties.PropertyBool POWERED = net.minecraft.block.properties.PropertyBool.create("powered");

    /** 1.16's {@code TrapDoorBlock.POWERED} (1.12's trapdoor has no such property). */
    public static net.minecraft.block.properties.PropertyBool powered() {
        return POWERED;
    }

    /** 1.16's {@code TrapDoorBlock.WATERLOGGED}: Portium's waterlogged property. */
    public static net.minecraft.block.properties.PropertyBool waterlogged() {
        return com.michaelsebero.portium.block.water.IWaterloggable.WATERLOGGED;
    }

    private static final java.util.Random RANDOM = new java.util.Random();

    /** 1.16's {@code block.RANDOM} (an instance field there): one shared random. */
    public static java.util.Random random(Object block) {
        return RANDOM;
    }

    /** 1.16's {@code RedstoneWireBlock.getRGBByPower}: 1.12's colour of wire at that power. */
    public static int redstoneColor(int power) {
        // 1.12's BlockRedstoneWire.colorMultiplier, which is client-only (a dedicated server has no such method).
        float f = power / 15.0F;
        float red = power == 0 ? 0.3F : f * 0.6F + 0.4F;
        float green = Math.max(0.0F, f * f * 0.7F - 0.5F);
        float blue = Math.max(0.0F, f * f * 0.6F - 0.7F);
        return 0xFF000000 | net.minecraft.util.math.MathHelper.clamp((int) (red * 255.0F), 0, 255) << 16
                | net.minecraft.util.math.MathHelper.clamp((int) (green * 255.0F), 0, 255) << 8 | net.minecraft.util.math.MathHelper.clamp((int) (blue * 255.0F), 0, 255);
    }

    // Forge 1.16's block state methods (IForgeBlockState), on Forge 1.12's block methods they come from.

    public static net.minecraft.block.SoundType soundType(IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
                                                          @javax.annotation.Nullable net.minecraft.entity.Entity entity) {
        return state.getBlock().getSoundType(state, world, pos, entity);
    }

    public static float slipperiness(IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
                                     @javax.annotation.Nullable net.minecraft.entity.Entity entity) {
        return state.getBlock().getSlipperiness(state, world, pos, entity);
    }

    public static IBlockState rotate(IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos, net.minecraft.util.Rotation rotation) {
        return state.withRotation(rotation);
    }

    @javax.annotation.Nullable
    public static net.minecraft.tileentity.TileEntity createTileEntity(IBlockState state, net.minecraft.world.IBlockAccess world) {
        return state.getBlock().createTileEntity(world instanceof net.minecraft.world.World ? (net.minecraft.world.World) world : null, state);
    }

    /** Forge 1.16's {@code block.createTileEntity(state, world)}: 1.12's, which takes a world (Patchouli's multiblock views give none). */
    public static net.minecraft.tileentity.TileEntity createTileEntity(net.minecraft.block.Block block, IBlockState state, net.minecraft.world.IBlockAccess world) {
        return block.createTileEntity(world instanceof net.minecraft.world.World ? (net.minecraft.world.World) world : null, state);
    }

    /** Forge 1.16's {@code entity.revive()}: no longer removed. */
    public static void revive(net.minecraft.entity.Entity entity) {
        entity.isDead = false;
    }

    /** Forge 1.16's {@code slot.setBackground(atlas, sprite)}: 1.12's background icon, a sprite of the block atlas by name. */
    public static net.minecraft.inventory.Slot setBackground(net.minecraft.inventory.Slot slot, net.minecraft.util.ResourceLocation atlas, net.minecraft.util.ResourceLocation sprite) {
        slot.setBackgroundName(sprite.toString());
        return slot;
    }

    /** Forge 1.16's {@code screen.getMinecraft()} on any screen. */
    public static net.minecraft.client.Minecraft minecraft(Object screen) {
        return net.minecraft.client.Minecraft.getMinecraft();
    }

    public static boolean removedByPlayer(IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos, EntityPlayer player,
                                          boolean willHarvest, Object fluid) {
        return state.getBlock().removedByPlayer(state, world, pos, player, willHarvest);
    }

    public static boolean canSustainPlant(IBlockState state, net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos,
                                          net.minecraft.util.EnumFacing facing, net.minecraftforge.common.IPlantable plantable) {
        // 1.16's bush blocks are plantables (a Forge patch); a mod's here, built on 1.12's bush, may not be, and passes itself.
        Object given = plantable;
        if (!(given instanceof net.minecraftforge.common.IPlantable)) {
            final net.minecraft.block.Block plant = given instanceof net.minecraft.block.Block ? (net.minecraft.block.Block) given : net.minecraft.init.Blocks.AIR;
            plantable = new net.minecraftforge.common.IPlantable() {
                @Override
                public net.minecraftforge.common.EnumPlantType getPlantType(net.minecraft.world.IBlockAccess access, net.minecraft.util.math.BlockPos at) {
                    return net.minecraftforge.common.EnumPlantType.Plains;
                }

                @Override
                public IBlockState getPlant(net.minecraft.world.IBlockAccess access, net.minecraft.util.math.BlockPos at) {
                    return plant.getDefaultState();
                }
            };
        }
        return state.getBlock().canSustainPlant(state, world, pos, facing, plantable);
    }

    /** Forge 1.16: whether two blocks a piston moves stick together (slime; 1.12 has no honey). */
    public static boolean canStickTo(IBlockState state, IBlockState other) {
        return state.getBlock().isStickyBlock(state) || other.getBlock().isStickyBlock(other);
    }

    public static boolean canHarvestBlock(IBlockState state, net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos, EntityPlayer player) {
        return state.getBlock().canHarvestBlock(world, pos, player);
    }

    public static boolean addRunningEffects(IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos, net.minecraft.entity.Entity entity) {
        return state.getBlock().addRunningEffects(state, world, pos, entity);
    }

    @javax.annotation.Nullable
    private static java.lang.reflect.Field mapColor;

    /** 1.16's {@code block.getMaterialColor()}: 1.12's block map colour (its default state's, else the block's own). */
    public static net.minecraft.block.material.MapColor materialColor(net.minecraft.block.Block block) {
        try {
            return block.getDefaultState().getMapColor((net.minecraft.world.IBlockAccess) null, net.minecraft.util.math.BlockPos.ORIGIN);
        } catch (RuntimeException e) {
            try {
                if (mapColor == null) {
                    mapColor = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findField(net.minecraft.block.Block.class, "field_181083_K");
                }
                return (net.minecraft.block.material.MapColor) mapColor.get(block);
            } catch (ReflectiveOperationException | RuntimeException again) {
                return net.minecraft.block.material.MapColor.AIR;
            }
        }
    }

    public static net.minecraft.dispenser.IBehaviorDispenseItem noDispense() {
        return net.minecraft.dispenser.IBehaviorDispenseItem.DEFAULT_BEHAVIOR;
    }

    /** 1.16's {@code Block.getDrops(state, world, pos, tile[, entity, tool])}: 1.12's drops, with the tool's fortune. */
    public static java.util.List<net.minecraft.item.ItemStack> drops(net.minecraft.block.state.IBlockState state, net.minecraft.world.World world,
            net.minecraft.util.math.BlockPos pos, @javax.annotation.Nullable net.minecraft.tileentity.TileEntity tile) {
        return drops(state, world, pos, tile, null, net.minecraft.item.ItemStack.EMPTY);
    }

    public static java.util.List<net.minecraft.item.ItemStack> drops(net.minecraft.block.state.IBlockState state, net.minecraft.world.World world,
            net.minecraft.util.math.BlockPos pos, @javax.annotation.Nullable net.minecraft.tileentity.TileEntity tile, @javax.annotation.Nullable net.minecraft.entity.Entity entity,
            net.minecraft.item.ItemStack tool) {
        net.minecraft.util.NonNullList<net.minecraft.item.ItemStack> drops = net.minecraft.util.NonNullList.create();
        int fortune = tool == null || tool.isEmpty() ? 0 : net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(net.minecraft.init.Enchantments.FORTUNE, tool);
        com.michaelsebero.portium.loot.BlockLoot116.begin(tile, tool, entity);
        try {
            state.getBlock().getDrops(drops, world, pos, state, fortune);
        } finally {
            com.michaelsebero.portium.loot.BlockLoot116.end();
        }
        return drops;
    }

    /** 1.16's {@code Block.spawnDrops(state, world, pos[, tile[, entity, tool]])}. */
    public static void spawnDrops(net.minecraft.block.state.IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos) {
        spawnDrops(state, world, pos, null, null, net.minecraft.item.ItemStack.EMPTY);
    }

    public static void spawnDrops(net.minecraft.block.state.IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
            @javax.annotation.Nullable net.minecraft.tileentity.TileEntity tile) {
        spawnDrops(state, world, pos, tile, null, net.minecraft.item.ItemStack.EMPTY);
    }

    public static void spawnDrops(net.minecraft.block.state.IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
            @javax.annotation.Nullable net.minecraft.tileentity.TileEntity tile, @javax.annotation.Nullable net.minecraft.entity.Entity entity, net.minecraft.item.ItemStack tool) {
        if (world.isRemote) return;
        for (net.minecraft.item.ItemStack drop : drops(state, world, pos, tile, entity, tool)) net.minecraft.block.Block.spawnAsEntity(world, pos, drop);
    }

    /** Forge 1.16's {@code ForgeHooks.getBurnTime(stack[, recipeType])}: 1.12's furnace fuel value. */
    public static int burnTime(net.minecraft.item.ItemStack stack) {
        return net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(stack);
    }

    public static int burnTime(net.minecraft.item.ItemStack stack, Object recipeType) {
        return burnTime(stack);
    }

    /** Forge 1.16's {@code ForgeHooks.onRightClickBlock(player, hand, pos, hit)}. */
    public static net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock rightClickBlock(net.minecraft.entity.player.EntityPlayer player,
            net.minecraft.util.EnumHand hand, net.minecraft.util.math.BlockPos pos, net.minecraft.util.math.RayTraceResult hit) {
        return net.minecraftforge.common.ForgeHooks.onRightClickBlock(player, hand, pos, hit.sideHit, hit.hitVec);
    }

    /**
     * {@code x instanceof AbstractFurnaceBlock}: 1.16's furnaces, 1.12's furnace (lit or not) and Portium's blast
     * furnace and smoker.
     */
    /** Forge 1.16's {@code state.getEnchantPowerBonus(world, pos)}: 1.12's block of that state's. */
    public static float enchantPowerBonus(IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos) {
        return state.getBlock().getEnchantPowerBonus(world, pos);
    }

    /** {@code block instanceof SlabBlock}: 1.16's own class (a mod's slabs), 1.12's slabs, and the views of 1.13's flattened slab states. */
    public static boolean isSlab(Object block) {
        if (block instanceof net.minecraft.block.BlockSlab) return true;
        if (block instanceof com.michaelsebero.portium.modern.flat.FlattenedBlock) return ((com.michaelsebero.portium.modern.flat.FlattenedBlock) block).base() instanceof net.minecraft.block.BlockSlab;
        for (Class<?> type = block == null ? null : block.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().endsWith("net.minecraft.block.SlabBlock")) return true;
        }
        return false;
    }

    /** {@code block instanceof SaplingBlock}: 1.16's own class only (a mod's saplings); 1.12's saplings are not it, as no call on it could be made. */
    public static boolean isSapling(Object block) {
        for (Class<?> type = block == null ? null : block.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().endsWith("net.minecraft.block.SaplingBlock")) return true;
        }
        return false;
    }

    public static boolean isFurnace(Object block) {
        if (block instanceof net.minecraft.block.BlockFurnace || block instanceof com.michaelsebero.portium.block.workstation.BlockCookingFurnace) return true;
        for (Class<?> type = block == null ? null : block.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().endsWith("net.minecraft.block.AbstractFurnaceBlock")) return true;
        }
        return false;
    }

    /** Forge 1.16's {@code state.getExplosionResistance(world, pos, explosion)}: 1.12 Forge's, with the explosion's placer. */
    public static float explosionResistance(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world,
            net.minecraft.util.math.BlockPos pos, @javax.annotation.Nullable net.minecraft.world.Explosion explosion) {
        net.minecraft.entity.Entity exploder = explosion == null ? null : explosion.getExplosivePlacedBy();
        if (world instanceof net.minecraft.world.World && explosion != null) {
            return state.getBlock().getExplosionResistance((net.minecraft.world.World) world, pos, exploder, explosion);
        }
        return state.getBlock().getExplosionResistance(exploder);
    }

    /** Forge 1.16's {@code fluidState.getExplosionResistance(world, pos, explosion)}: none for no fluid, else its block's. */
    public static float fluidExplosionResistance(Object fluidState, net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos,
            @javax.annotation.Nullable net.minecraft.world.Explosion explosion) {
        if (!(fluidState instanceof com.michaelsebero.portium.modern.mc.fluid.IFluidState)) return 0.0F;
        com.michaelsebero.portium.modern.mc.fluid.IFluidState fluid = (com.michaelsebero.portium.modern.mc.fluid.IFluidState) fluidState;
        if (fluid.isEmpty()) return 0.0F;
        net.minecraft.block.state.IBlockState state = fluid.getBlockState();
        return state == null ? 0.0F : explosionResistance(state, world, pos, explosion);
    }
}
