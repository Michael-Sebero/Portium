package com.michaelsebero.portium.block.v120;

import com.michaelsebero.portium.entity.passive.EntitySniffer;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/** 1.20's sniffer egg (SnifferEggBlock): cracks twice and hatches in 20 minutes, 10 on moss. */
public class BlockSnifferEgg extends Block {

    public static final PropertyInteger HATCH = PropertyInteger.create("hatch", 0, 2);
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(1.0D / 16, 0.0D, 2.0D / 16, 15.0D / 16, 1.0D, 14.0D / 16);

    public BlockSnifferEgg() {
        super(Material.DRAGON_EGG, MapColor.RED);
        setHardness(0.5F);
        setSoundType(net.minecraft.block.SoundType.METAL);
        setCreativeTab(CreativeTabs.MISC);
        setDefaultState(this.blockState.getBaseState().withProperty(HATCH, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HATCH);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(HATCH, MathHelper.clamp(meta, 0, 2));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HATCH);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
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
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    /** {@code sniffer_egg_hatch_boost}: moss. */
    public static boolean hatchBoost(IBlockAccess world, BlockPos pos) {
        Block below = world.getBlockState(pos.down()).getBlock();
        return below.getRegistryName() != null && below.getRegistryName().getPath().equals("moss_block");
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        boolean boost = hatchBoost(world, pos);
        if (!world.isRemote && boost) world.playEvent(2005, pos, 0);
        world.scheduleUpdate(pos, this, (boost ? 12000 : 24000) / 3 + world.rand.nextInt(300));
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        int hatch = state.getValue(HATCH);
        if (hatch < 2) {
            world.playSound(null, pos, PortiumSounds.BLOCK_SNIFFER_EGG_CRACK, SoundCategory.BLOCKS, 0.7F, 0.9F + random.nextFloat() * 0.2F);
            world.setBlockState(pos, state.withProperty(HATCH, hatch + 1), 2);
            world.scheduleUpdate(pos, this, (hatchBoost(world, pos) ? 12000 : 24000) / 3 + random.nextInt(300));
            return;
        }
        world.playSound(null, pos, PortiumSounds.BLOCK_SNIFFER_EGG_HATCH, SoundCategory.BLOCKS, 0.7F, 0.9F + random.nextFloat() * 0.2F);
        world.destroyBlock(pos, false);
        EntitySniffer sniffer = new EntitySniffer(world);
        sniffer.makeBaby();
        sniffer.setLocationAndAngles(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, MathHelper.wrapDegrees(random.nextFloat() * 360.0F), 0.0F);
        world.spawnEntity(sniffer);
    }
}
