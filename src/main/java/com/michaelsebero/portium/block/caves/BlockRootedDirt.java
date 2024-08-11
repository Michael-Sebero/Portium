package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.event.entity.player.UseHoeEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Random;

/**
 * Rooted dirt (1.17): dirt that bone meal grows hanging roots under; a hoe turns it to dirt and pulls out hanging
 * roots.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = com.michaelsebero.portium.Tags.MOD_ID)
public class BlockRootedDirt extends Block implements IGrowable {

    public BlockRootedDirt() {
        super(Material.GROUND, MapColor.DIRT);
        this.setHardness(0.5F);
        this.setSoundType(PortiumSoundTypes.ROOTED_DIRT);
        this.setHarvestLevel("shovel", 0);
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    @Override
    public boolean canSustainPlant(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos, net.minecraft.util.EnumFacing direction,
                                   IPlantable plantable) {
        return Blocks.DIRT.canSustainPlant(Blocks.DIRT.getDefaultState(), world, pos, direction, plantable);
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return world.isAirBlock(pos.down());
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        if (PortiumBlocks.HANGING_ROOTS != null) world.setBlockState(pos.down(), PortiumBlocks.HANGING_ROOTS.getDefaultState(), 3);
    }

    /** The hoe on rooted dirt (1.17's HoeItem table). */
    @SubscribeEvent
    public static void onHoe(UseHoeEvent event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        if (PortiumBlocks.ROOTED_DIRT == null || world.getBlockState(pos).getBlock() != PortiumBlocks.ROOTED_DIRT) return;
        world.playSound(event.getEntityPlayer(), pos, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!world.isRemote) {
            world.setBlockState(pos, Blocks.DIRT.getDefaultState(), 11);
            if (PortiumBlocks.HANGING_ROOTS != null) {
                EntityItem item = new EntityItem(world, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, new ItemStack(PortiumBlocks.HANGING_ROOTS));
                item.setDefaultPickupDelay();
                world.spawnEntity(item);
            }
        }
        event.setResult(Event.Result.ALLOW);
    }
}
