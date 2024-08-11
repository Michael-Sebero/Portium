package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import net.minecraft.block.BlockDoor;

/**
 * What a 1.16 mod's doors are, made or extended: 1.12's (with Portium's additions to blocks) made from 1.16's
 * properties.
 */
public class DoorBlock116 extends BlockDoor {

    public DoorBlock116(Block$Properties properties) {
        super(properties.getMaterial());
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
    }

    /** The door's own item: 1.12's door gives an oak door for any door it doesn't know (Macaw's, Supplementaries'). */
    private net.minecraft.item.Item ownItem() {
        return net.minecraft.item.Item.getItemFromBlock(this);
    }

    @Override
    public net.minecraft.item.Item getItemDropped(net.minecraft.block.state.IBlockState state, java.util.Random rand, int fortune) {
        return state.getValue(HALF) == EnumDoorHalf.UPPER ? net.minecraft.init.Items.AIR : ownItem();
    }

    @Override
    public net.minecraft.item.ItemStack getItem(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos, net.minecraft.block.state.IBlockState state) {
        return new net.minecraft.item.ItemStack(ownItem());
    }

    /** By the door's loot table, as 1.16 drops it, if it has one. */
    @Override
    public void getDrops(net.minecraft.util.NonNullList<net.minecraft.item.ItemStack> drops, net.minecraft.world.IBlockAccess world,
            net.minecraft.util.math.BlockPos pos, net.minecraft.block.state.IBlockState state, int fortune) {
        if (world instanceof net.minecraft.world.World) {
            java.util.List<net.minecraft.item.ItemStack> table = com.michaelsebero.portium.loot.BlockLoot116.drops(this, null, state,
                    (net.minecraft.world.World) world, pos, fortune);
            if (table != null) {
                drops.addAll(table);
                return;
            }
        }
        super.getDrops(drops, world, pos, state, fortune);
    }
}
