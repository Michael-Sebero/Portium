package com.michaelsebero.portium.block.v120;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Suspicious sand and gravel (BrushableBlock, 1.20): loot inside, brushed out over ten strokes (DUSTED 0-3 shows how
 * far), then the block turns plain. They fall as sand does and are lost doing so; broken, they drop nothing.
 */
public class BlockBrushable extends BlockContainer {

    public static final PropertyInteger DUSTED = PropertyInteger.create("dusted", 0, 3);

    private final Block turnsInto;
    private final SoundEvent brushSound;
    private final SoundEvent brushCompletedSound;

    public BlockBrushable(Block turnsInto, MapColor color, SoundType sound, SoundEvent brushSound, SoundEvent brushCompletedSound) {
        super(Material.SAND, color);
        this.turnsInto = turnsInto;
        this.brushSound = brushSound;
        this.brushCompletedSound = brushCompletedSound;
        this.setHardness(0.25F);
        this.setSoundType(sound);
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
        this.setHarvestLevel("shovel", 0);
        this.setDefaultState(this.blockState.getBaseState().withProperty(DUSTED, 0));
    }

    public Block turnsInto() {
        return this.turnsInto;
    }

    public SoundEvent brushSound() {
        return this.brushSound;
    }

    public SoundEvent brushCompletedSound() {
        return this.brushCompletedSound;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, DUSTED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(DUSTED, meta & 3);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(DUSTED);
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        world.scheduleUpdate(pos, this, 2);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        world.scheduleUpdate(pos, this, 2);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityBrushable) ((TileEntityBrushable) tile).checkReset();
        if (!world.isRemote && pos.getY() > 0 && BlockFalling.canFallThrough(world.getBlockState(pos.down()))) {
            EntityFallingBlock falling = new EntityFallingBlock(world, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, state.withProperty(DUSTED, 0));
            falling.shouldDropItem = false;
            world.spawnEntity(falling);
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return net.minecraft.init.Items.AIR;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(16) == 0 && BlockFalling.canFallThrough(world.getBlockState(pos.down()))) {
            world.spawnParticle(EnumParticleTypes.FALLING_DUST, pos.getX() + random.nextDouble(), pos.getY() - 0.05D, pos.getZ() + random.nextDouble(),
                    0.0D, 0.0D, 0.0D, Block.getStateId(state));
        }
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityBrushable();
    }
}
