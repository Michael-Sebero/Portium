package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/**
 * Deepslate redstone ore (1.17): glows (light 9) when touched, walked on or clicked, and goes out again on a random tick,
 * as 1.13+'s redstone ore does with its {@code lit} property (1.12 swaps in another block instead).
 */
public class BlockDeepslateRedstoneOre extends BlockModernOre {

    public static final PropertyBool LIT = PropertyBool.create("lit");

    public BlockDeepslateRedstoneOre() {
        super(MapColor.BLACK, PortiumSoundTypes.DEEPSLATE, 4.5F, 3.0F, 2, () -> new ItemStack(Items.REDSTONE), 4, 5, 1, 5, true);
        this.setDefaultState(this.blockState.getBaseState().withProperty(LIT, false));
        this.setTickRandomly(true);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, LIT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(LIT, (meta & 1) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(LIT) ? 1 : 0;
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    protected ItemStack getSilkTouchDrop(IBlockState state) {
        return new ItemStack(this);
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, net.minecraft.util.math.RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(this);
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(LIT) ? 9 : 0;
    }

    @Override
    public void onBlockClicked(World world, BlockPos pos, EntityPlayer player) {
        this.interact(world, pos);
        super.onBlockClicked(world, pos, player);
    }

    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        this.interact(world, pos);
        super.onEntityWalk(world, pos, entity);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        this.interact(world, pos);
        // Like 1.16: lights up but lets a held block be placed against it.
        return false;
    }

    private void interact(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != this) return;
        if (world.isRemote) {
            spawnParticles(world, pos);
        } else if (!state.getValue(LIT)) {
            world.setBlockState(pos, state.withProperty(LIT, true), 3);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (state.getValue(LIT)) world.setBlockState(pos, state.withProperty(LIT, false), 3);
    }

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        this.updateTick(world, pos, state, random);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (state.getValue(LIT)) spawnParticles(world, pos);
    }

    /** 1.12's BlockRedstoneOre particles: a red dust on each open face. */
    private static void spawnParticles(World world, BlockPos pos) {
        Random random = world.rand;
        for (EnumFacing side : EnumFacing.values()) {
            BlockPos next = pos.offset(side);
            if (world.getBlockState(next).isOpaqueCube()) continue;
            double x = side.getAxis() == EnumFacing.Axis.X ? 0.5 + 0.5625 * side.getXOffset() : random.nextFloat();
            double y = side.getAxis() == EnumFacing.Axis.Y ? 0.5 + 0.5625 * side.getYOffset() : random.nextFloat();
            double z = side.getAxis() == EnumFacing.Axis.Z ? 0.5 + 0.5625 * side.getZOffset() : random.nextFloat();
            world.spawnParticle(EnumParticleTypes.REDSTONE, pos.getX() + x, pos.getY() + y, pos.getZ() + z, 0.0, 0.0, 0.0);
        }
    }
}
