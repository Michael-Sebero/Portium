package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.block.IProjectileHitBlock;
import com.michaelsebero.portium.entity.EntityTrident;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * Pointed dripstone (1.17): stalactites (tip down) and stalagmites (tip up), thick at the base and thin at the tip,
 * the two tips merging where they meet. Under a dripstone block with still water above it, a stalactite grows (down,
 * or a stalagmite under it); it drips water (lava: drip particles only, 1.12 has no lava cauldron) and fills a
 * cauldron under it. Unsupported stalactites fall and hurt what they land on; falling on a stalagmite's tip hurts more.
 */
public class BlockPointedDripstone extends Block implements IProjectileHitBlock {

    public enum Thickness implements IStringSerializable {
        TIP_MERGE, TIP, FRUSTUM, MIDDLE, BASE;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final PropertyEnum<EnumFacing> TIP_DIRECTION = PropertyEnum.create("vertical_direction", EnumFacing.class, EnumFacing.UP, EnumFacing.DOWN);
    public static final PropertyEnum<Thickness> THICKNESS = PropertyEnum.create("thickness", Thickness.class);

    public BlockPointedDripstone() {
        super(Material.ROCK, MapColor.BROWN_STAINED_HARDENED_CLAY);
        this.setHardness(1.5F).setResistance(3.0F * 5.0F / 3.0F);
        this.setSoundType(PortiumSoundTypes.POINTED_DRIPSTONE);
        this.setTickRandomly(true);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(TIP_DIRECTION, EnumFacing.UP).withProperty(THICKNESS, Thickness.TIP));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, TIP_DIRECTION, THICKNESS);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(TIP_DIRECTION, (meta & 8) != 0 ? EnumFacing.DOWN : EnumFacing.UP)
                .withProperty(THICKNESS, Thickness.values()[Math.min(meta & 7, 4)]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(THICKNESS).ordinal() | (state.getValue(TIP_DIRECTION) == EnumFacing.DOWN ? 8 : 0);
    }

    // ---- State helpers ----

    private static boolean is(IBlockState state) {
        return state.getBlock() instanceof BlockPointedDripstone;
    }

    static boolean withDirection(IBlockState state, EnumFacing direction) {
        return is(state) && state.getValue(TIP_DIRECTION) == direction;
    }

    private static boolean isTip(IBlockState state, boolean mergedToo) {
        if (!is(state)) return false;
        Thickness t = state.getValue(THICKNESS);
        return t == Thickness.TIP || mergedToo && t == Thickness.TIP_MERGE;
    }

    private static boolean isUnmergedTip(IBlockState state, EnumFacing direction) {
        return isTip(state, false) && state.getValue(TIP_DIRECTION) == direction;
    }

    public static boolean canDrip(IBlockState state) {
        return withDirection(state, EnumFacing.DOWN) && state.getValue(THICKNESS) == Thickness.TIP;
    }

    private static boolean isStalactiteStart(IBlockState state, IBlockAccess world, BlockPos pos) {
        return withDirection(state, EnumFacing.DOWN) && !is(world.getBlockState(pos.up()));
    }

    /** Whether dripstone pointing {@code direction} can be at {@code pos}: a sturdy face or more dripstone behind it. */
    public static boolean isValidPlacement(IBlockAccess world, BlockPos pos, EnumFacing direction) {
        BlockPos behind = pos.offset(direction.getOpposite());
        IBlockState state = world.getBlockState(behind);
        return state.getBlockFaceShape(world, behind, direction) == BlockFaceShape.SOLID || withDirection(state, direction);
    }

    /** PointedDripstoneBlock.calculateDripstoneThickness. */
    public static Thickness thickness(IBlockAccess world, BlockPos pos, EnumFacing direction, boolean merge) {
        EnumFacing back = direction.getOpposite();
        IBlockState ahead = world.getBlockState(pos.offset(direction));
        if (withDirection(ahead, back)) return !merge && ahead.getValue(THICKNESS) != Thickness.TIP_MERGE ? Thickness.TIP : Thickness.TIP_MERGE;
        if (!withDirection(ahead, direction)) return Thickness.TIP;
        Thickness aheadThickness = ahead.getValue(THICKNESS);
        if (aheadThickness == Thickness.TIP || aheadThickness == Thickness.TIP_MERGE) return Thickness.FRUSTUM;
        return withDirection(world.getBlockState(pos.offset(back)), direction) ? Thickness.MIDDLE : Thickness.BASE;
    }

    public static IBlockState state(EnumFacing direction, Thickness thickness) {
        return PortiumBlocks.POINTED_DRIPSTONE.getDefaultState().withProperty(TIP_DIRECTION, direction).withProperty(THICKNESS, thickness);
    }

    // ---- Placement and updates ----

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && (isValidPlacement(world, pos, EnumFacing.UP) || isValidPlacement(world, pos, EnumFacing.DOWN));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        // Looking down puts a stalagmite (tip up), looking up a stalactite; the other if that one can't stay.
        EnumFacing direction = placer.rotationPitch < 0.0F ? EnumFacing.DOWN : EnumFacing.UP;
        if (!isValidPlacement(world, pos, direction)) direction = direction.getOpposite();
        return state(direction, thickness(world, pos, direction, !placer.isSneaking()));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (from.getY() == pos.getY()) return;
        EnumFacing direction = state.getValue(TIP_DIRECTION);
        if (direction == EnumFacing.DOWN && world.isUpdateScheduled(pos, this)) return;
        if (!isValidPlacement(world, pos, direction)) {
            world.scheduleUpdate(pos, this, direction == EnumFacing.DOWN ? 2 : 1);
            return;
        }
        Thickness t = thickness(world, pos, direction, state.getValue(THICKNESS) == Thickness.TIP_MERGE);
        // Flag 3: 1.18 passes shape updates along the column, so the next block up re-checks its thickness.
        if (t != state.getValue(THICKNESS)) world.setBlockState(pos, state.withProperty(THICKNESS, t), 3);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (withDirection(state, EnumFacing.UP) && !isValidPlacement(world, pos, EnumFacing.UP)) {
            world.destroyBlock(pos, true);
        } else if (withDirection(state, EnumFacing.DOWN) && !isValidPlacement(world, pos, EnumFacing.DOWN)) {
            spawnFallingStalactite(state, world, pos);
        }
    }

    /** The stalactite from here down falls; its tip hurts what it hits (1 a block fallen, times its length, up to 40). */
    private static void spawnFallingStalactite(IBlockState state, World world, BlockPos pos) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(pos);
        for (IBlockState here = state; withDirection(here, EnumFacing.DOWN); here = world.getBlockState(at)) {
            EntityFallingBlock falling = new EntityFallingBlock(world, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, here);
            world.setBlockState(at, Blocks.AIR.getDefaultState(), 3);
            if (isTip(here, true)) {
                int length = Math.max(1 + pos.getY() - at.getY(), 6);
                falling.setHurtEntities(true);
                ObfuscationReflectionHelper.setPrivateValue(EntityFallingBlock.class, falling, (float) length, "field_145816_i");
                ObfuscationReflectionHelper.setPrivateValue(EntityFallingBlock.class, falling, 40, "field_145815_h");
            }
            world.spawnEntity(falling);
            if (isTip(here, true)) break;
            at.move(EnumFacing.DOWN);
        }
    }

    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        IBlockState state = world.getBlockState(pos);
        if (withDirection(state, EnumFacing.UP) && state.getValue(THICKNESS) == Thickness.TIP) {
            if (entity instanceof EntityLivingBase && fallDistance + 2.0F > 0.0F) {
                int damage = MathHelper.ceil((fallDistance + 2.0F - 3.0F) * 2.0F);
                if (damage > 0) entity.attackEntityFrom(com.michaelsebero.portium.init.PortiumDamageSources.STALAGMITE, damage);
                entity.fallDistance = 0.0F;
                return;
            }
        }
        super.onFallenUpon(world, pos, entity, fallDistance);
    }

    @Override
    public void onProjectileHit(World world, IBlockState state, RayTraceResult hit, Entity projectile, @Nullable Entity shooter) {
        BlockPos pos = hit.getBlockPos();
        if (pos == null || world.isRemote || !(projectile instanceof EntityTrident)) return;
        double speed = Math.sqrt(projectile.motionX * projectile.motionX + projectile.motionY * projectile.motionY + projectile.motionZ * projectile.motionZ);
        if (speed > 0.6) world.destroyBlock(pos, true);
    }

    // ---- Growth and dripping ----

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        maybeFillCauldron(state, world, pos, random.nextFloat());
        if (random.nextFloat() < 0.011377778F && isStalactiteStart(state, world, pos)) growIfPossible(state, world, pos, random);
    }

    /** Water above the dripstone block the stalactite hangs from (only water: 1.12 has no lava cauldron). */
    private static boolean waterAbove(World world, BlockPos pos, IBlockState state) {
        BlockPos root = findRoot(world, pos, state);
        if (root == null) return false;
        IBlockState above = world.getBlockState(root.up());
        return above.getMaterial() == Material.WATER || PortiumBlocks.MUD != null && above.getBlock() == PortiumBlocks.MUD;
    }

    private static boolean lavaAbove(World world, BlockPos pos, IBlockState state) {
        BlockPos root = findRoot(world, pos, state);
        return root != null && world.getBlockState(root.up()).getMaterial() == Material.LAVA;
    }

    /** The block the stalactite hangs from (the first above it that isn't dripstone), within 11. */
    @Nullable
    private static BlockPos findRoot(World world, BlockPos pos, IBlockState state) {
        if (!withDirection(state, EnumFacing.DOWN)) return null;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(pos);
        for (int i = 1; i < 11; i++) {
            at.move(EnumFacing.UP);
            IBlockState here = world.getBlockState(at);
            if (!is(here)) return at.toImmutable();
            if (here.getValue(TIP_DIRECTION) != EnumFacing.DOWN) return null;
        }
        return null;
    }

    @Nullable
    private static BlockPos findTip(World world, BlockPos pos, IBlockState state, int range, boolean mergedToo) {
        if (isTip(state, mergedToo)) return pos;
        EnumFacing direction = state.getValue(TIP_DIRECTION);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(pos);
        for (int i = 1; i < range; i++) {
            at.move(direction);
            IBlockState here = world.getBlockState(at);
            if (isTip(here, mergedToo)) return at.toImmutable();
            if (!withDirection(here, direction)) return null;
        }
        return null;
    }

    private static boolean canDripThrough(World world, BlockPos pos, IBlockState state) {
        if (state.getBlock().isAir(state, world, pos)) return true;
        if (state.isOpaqueCube() || state.getMaterial().isLiquid()) return false;
        AxisAlignedBB box = state.getCollisionBoundingBox(world, pos);
        return box == null || box.maxX <= 6 / 16.0 || box.minX >= 10 / 16.0 || box.maxZ <= 6 / 16.0 || box.minZ >= 10 / 16.0;
    }

    private static void maybeFillCauldron(IBlockState state, World world, BlockPos pos, float roll) {
        if (roll > 0.17578125F || !isStalactiteStart(state, world, pos)) return;
        // 1.19: mud above the dripstone gives its water up, drying into clay.
        BlockPos root = findRoot(world, pos, state);
        if (root != null && PortiumBlocks.MUD != null && world.getBlockState(root.up()).getBlock() == PortiumBlocks.MUD) {
            BlockPos tip = findTip(world, pos, state, 11, false);
            if (tip == null) return;
            world.setBlockState(root.up(), Blocks.CLAY.getDefaultState(), 3);
            world.playEvent(1504, tip, 0);
            return;
        }
        if (!waterAbove(world, pos, state)) return;
        BlockPos tip = findTip(world, pos, state, 11, false);
        if (tip == null) return;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(tip);
        for (int i = 1; i < 11; i++) {
            at.move(EnumFacing.DOWN);
            IBlockState here = world.getBlockState(at);
            if (here.getBlock() == Blocks.CAULDRON) {
                int level = here.getValue(BlockCauldron.LEVEL);
                if (level < 3) {
                    ((BlockCauldron) Blocks.CAULDRON).setWaterLevel(world, at, here, level + 1);
                    world.playEvent(1504, tip, 0);
                }
                return;
            }
            if (!canDripThrough(world, at, here)) return;
        }
    }

    private static void growIfPossible(IBlockState state, World world, BlockPos pos, Random random) {
        IBlockState above1 = world.getBlockState(pos.up());
        IBlockState above2 = world.getBlockState(pos.up(2));
        boolean water = above2.getBlock() == Blocks.WATER && above2.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0;
        if (above1.getBlock() != PortiumBlocks.DRIPSTONE_BLOCK || !water) return;
        BlockPos tip = findTip(world, pos, state, 7, false);
        if (tip == null) return;
        IBlockState tipState = world.getBlockState(tip);
        if (!canDrip(tipState) || !canTipGrow(tipState, world, tip)) return;
        if (random.nextBoolean()) grow(world, tip, EnumFacing.DOWN);
        else growStalagmiteBelow(world, tip);
    }

    private static boolean canTipGrow(IBlockState state, World world, BlockPos pos) {
        EnumFacing direction = state.getValue(TIP_DIRECTION);
        BlockPos next = pos.offset(direction);
        IBlockState there = world.getBlockState(next);
        if (there.getMaterial().isLiquid()) return false;
        return world.isAirBlock(next) || isUnmergedTip(there, direction.getOpposite());
    }

    private static void growStalagmiteBelow(World world, BlockPos tip) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(tip);
        for (int i = 0; i < 10; i++) {
            at.move(EnumFacing.DOWN);
            IBlockState state = world.getBlockState(at);
            if (state.getMaterial().isLiquid()) return;
            if (isUnmergedTip(state, EnumFacing.UP) && canTipGrow(state, world, at)) {
                grow(world, at, EnumFacing.UP);
                return;
            }
            if (isValidPlacement(world, at, EnumFacing.UP) && world.getBlockState(at.down()).getMaterial() != Material.WATER) {
                grow(world, at.down(), EnumFacing.UP);
                return;
            }
            if (!canDripThrough(world, at, state)) return;
        }
    }

    private static void grow(World world, BlockPos pos, EnumFacing direction) {
        BlockPos next = pos.offset(direction);
        IBlockState there = world.getBlockState(next);
        if (isUnmergedTip(there, direction.getOpposite())) {
            BlockPos upper = there.getValue(TIP_DIRECTION) == EnumFacing.UP ? next.up() : next;
            BlockPos lower = upper.down();
            world.setBlockState(upper, state(EnumFacing.DOWN, Thickness.TIP_MERGE), 3);
            world.setBlockState(lower, state(EnumFacing.UP, Thickness.TIP_MERGE), 3);
        } else if (world.isAirBlock(next) || there.getBlock() == Blocks.WATER) {
            world.setBlockState(next, state(direction, Thickness.TIP), 3);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (!canDrip(state)) return;
        float roll = random.nextFloat();
        if (roll > 0.12F) return;
        boolean water = waterAbove(world, pos, state), lava = lavaAbove(world, pos, state);
        if (roll >= 0.02F && !water && !lava) return;
        if (findRoot(world, pos, state) == null) return;
        Vec3d offset = state.getOffset(world, pos);
        EnumParticleTypes drip = lava || !water && world.provider.doesWaterVaporize() ? EnumParticleTypes.DRIP_LAVA : EnumParticleTypes.DRIP_WATER;
        world.spawnParticle(drip, pos.getX() + 0.5 + offset.x, pos.getY() + 1 - 0.6875 - 0.0625, pos.getZ() + 0.5 + offset.z, 0.0, 0.0, 0.0);
    }

    // ---- Shape ----

    @Override
    public Block.EnumOffsetType getOffsetType() {
        return Block.EnumOffsetType.XZ;
    }

    @Override
    public Vec3d getOffset(IBlockState state, IBlockAccess world, BlockPos pos) {
        long seed = MathHelper.getCoordinateRandom(pos.getX(), 0, pos.getZ());
        double x = MathHelper.clamp(((seed & 15L) / 15.0F - 0.5) * 0.5, -0.125, 0.125);
        double z = MathHelper.clamp(((seed >> 8 & 15L) / 15.0F - 0.5) * 0.5, -0.125, 0.125);
        return new Vec3d(x, 0.0, z);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        double[] box;
        switch (state.getValue(THICKNESS)) {
            case TIP_MERGE: box = new double[] {5, 0, 11, 16}; break;
            case TIP: box = state.getValue(TIP_DIRECTION) == EnumFacing.DOWN ? new double[] {5, 5, 11, 16} : new double[] {5, 0, 11, 11}; break;
            case FRUSTUM: box = new double[] {4, 0, 12, 16}; break;
            case MIDDLE: box = new double[] {3, 0, 13, 16}; break;
            default: box = new double[] {2, 0, 14, 16};
        }
        Vec3d offset = this.getOffset(state, world, pos);
        return new AxisAlignedBB(box[0] / 16, box[1] / 16, box[0] / 16, box[2] / 16, box[3] / 16, box[2] / 16).offset(offset.x, 0, offset.z);
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    public net.minecraft.item.Item getItemDropped(IBlockState state, Random random, int fortune) {
        return net.minecraft.item.Item.getItemFromBlock(this);
    }
}
