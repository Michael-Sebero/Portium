package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * The lightning rod (1.17): natural lightning within 128 blocks strikes the open-skied rod nearest it instead (see
 * {@link #findRod}), the rod giving a redstone signal of 15 for 8 ticks. Any lightning striking copper (or the block a
 * rod is on) takes its oxidation off, and some from copper around it. The rod's tile entity only marks where rods are.
 */
@Mod.EventBusSubscriber
public class BlockLightningRod extends Block implements ITileEntityProvider {

    public static final PropertyDirection FACING = BlockDirectional.FACING;
    public static final PropertyBool POWERED = PropertyBool.create("powered");

    public BlockLightningRod() {
        super(Material.IRON, MapColor.ADOBE);
        this.setHardness(3.0F).setResistance(6.0F * 5.0F / 3.0F);
        this.setSoundType(PortiumSoundTypes.COPPER);
        this.setHarvestLevel("pickaxe", 0);
        this.setCreativeTab(CreativeTabs.REDSTONE);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.UP).withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta & 7)).withProperty(POWERED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(POWERED) ? 8 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        IBlockState behind = world.getBlockState(pos.offset(facing.getOpposite()));
        boolean sameRod = behind.getBlock() == this && behind.getValue(FACING) == facing;
        return this.getDefaultState().withProperty(FACING, sameRod ? facing.getOpposite() : facing);
    }

    // ---- Strikes ----

    /** Powers the rod for 8 ticks (LightningRodBlock.onLightningStrike). */
    public void onLightningStrike(World world, BlockPos pos, IBlockState state) {
        world.setBlockState(pos, state.withProperty(POWERED, true), 3);
        this.updateNeighbours(world, pos, state);
        world.scheduleUpdate(pos, this, 8);
        world.playEvent(3002, pos, state.getValue(FACING).getAxis().ordinal());
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (state.getValue(POWERED)) {
            world.setBlockState(pos, state.withProperty(POWERED, false), 3);
            this.updateNeighbours(world, pos, state);
        }
    }

    private void updateNeighbours(World world, BlockPos pos, IBlockState state) {
        world.notifyNeighborsOfStateChange(pos.offset(state.getValue(FACING).getOpposite()), this, false);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (state.getValue(POWERED)) this.updateNeighbours(world, pos, state);
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return state.getValue(POWERED) && state.getValue(FACING) == side ? 15 : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (!state.getValue(POWERED)) return;
        // 1.17's electric sparks along the rod; 1.12's nearest is the firework spark.
        EnumFacing.Axis axis = state.getValue(FACING).getAxis();
        for (int i = 0; i < 2; i++) {
            double along = random.nextDouble();
            double x = pos.getX() + (axis == EnumFacing.Axis.X ? along : 0.5);
            double y = pos.getY() + (axis == EnumFacing.Axis.Y ? along : 0.5);
            double z = pos.getZ() + (axis == EnumFacing.Axis.Z ? along : 0.5);
            world.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, x, y, z, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
        }
    }

    /**
     * ServerLevel.findLightningRod: the nearest rod in a 128-block square whose top is the highest non-air block of
     * its column, as the position a bolt should strike (the block above it), or null.
     */
    @Nullable
    public static BlockPos findRod(WorldServer world, BlockPos near) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (TileEntity tile : world.loadedTileEntityList) {
            if (!(tile instanceof TileEntityLightningRod) || tile.isInvalid()) continue;
            BlockPos pos = tile.getPos();
            if (Math.abs(pos.getX() - near.getX()) > 128 || Math.abs(pos.getZ() - near.getZ()) > 128) continue;
            if (!(world.getBlockState(pos).getBlock() instanceof BlockLightningRod) || !isTopOfColumn(world, pos)) continue;
            double distance = pos.distanceSq(near.getX(), pos.getY(), near.getZ());
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos;
            }
        }
        return best == null ? null : best.up();
    }

    private static boolean isTopOfColumn(World world, BlockPos pos) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(pos);
        int top = world.getActualHeight();
        for (int y = pos.getY() + 1; y < top; y++) {
            at.setY(y);
            if (!world.isAirBlock(at)) return false;
        }
        return true;
    }

    /** A bolt's first moment (LightningBolt.tick at life 2): power a struck rod, clean struck copper. */
    @SubscribeEvent
    public static void onBoltSpawn(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityLightningBolt)) return;
        EntityLightningBolt bolt = (EntityLightningBolt) event.getEntity();
        if (net.minecraftforge.fml.common.ObfuscationReflectionHelper.<Boolean, EntityLightningBolt>getPrivateValue(EntityLightningBolt.class, bolt, "field_184529_d")) return;
        World world = event.getWorld();
        BlockPos struck = new BlockPos(bolt.posX, bolt.posY - 1.0E-6, bolt.posZ);
        IBlockState state = world.getBlockState(struck);
        if (state.getBlock() instanceof BlockLightningRod) ((BlockLightningRod) state.getBlock()).onLightningStrike(world, struck, state);
        clearCopper(world, struck);
    }

    /** LightningBolt.clearCopperOnLightningStrike. */
    private static void clearCopper(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        BlockPos copperPos = state.getBlock() instanceof BlockLightningRod ? pos.offset(state.getValue(FACING).getOpposite()) : pos;
        IBlockState first = Copper.first(world.getBlockState(copperPos));
        if (first == null) return;
        world.setBlockState(copperPos, first, 3);
        Random random = world.rand;
        int walks = random.nextInt(3) + 3;
        for (int i = 0; i < walks; i++) {
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(copperPos);
            int steps = random.nextInt(8) + 1;
            for (int step = 0; step < steps; step++) {
                BlockPos next = randomStep(world, at, random);
                if (next == null) break;
                at.setPos(next);
            }
        }
    }

    @Nullable
    private static BlockPos randomStep(World world, BlockPos pos, Random random) {
        for (int i = 0; i < 10; i++) {
            BlockPos at = pos.add(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
            IBlockState state = world.getBlockState(at);
            if (Copper.first(state) != null) {
                IBlockState previous = Copper.previous(state);
                if (previous != null) world.setBlockState(at, previous, 3);
                world.playEvent(3002, at, -1);
                return at;
            }
        }
        return null;
    }

    // ---- Shape ----

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(FACING).getAxis()) {
            case X: return new AxisAlignedBB(0, 6 / 16.0, 6 / 16.0, 1, 10 / 16.0, 10 / 16.0);
            case Z: return new AxisAlignedBB(6 / 16.0, 6 / 16.0, 0, 10 / 16.0, 10 / 16.0, 1);
            default: return new AxisAlignedBB(6 / 16.0, 0, 6 / 16.0, 10 / 16.0, 1, 10 / 16.0);
        }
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
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityLightningRod();
    }

    /** Marks a rod for {@link #findRod}; holds nothing. */
    public static class TileEntityLightningRod extends TileEntity {
        @Override
        public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
            return oldState.getBlock() != newState.getBlock();
        }
    }
}
