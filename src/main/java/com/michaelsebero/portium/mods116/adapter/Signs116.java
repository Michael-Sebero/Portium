package com.michaelsebero.portium.mods116.adapter;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.List;

/** What the sign adapters share: a 1.16 mod's sign drops by its loot table and picks as its own item, not 1.12's sign. */
final class Signs116 {

    private Signs116() {}

    /** The loot table's drops, or null to drop as 1.12 does. */
    static boolean tableDrops(Block block, NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        if (!(world instanceof World)) return false;
        List<ItemStack> table = com.michaelsebero.portium.loot.BlockLoot116.drops(block, null, state, (World) world, pos, fortune);
        if (table == null) return false;
        drops.addAll(table);
        return true;
    }

    /** The sign's own item (its standing block's, which the sign item is registered for), or null if it has none. */
    static ItemStack ownItem(Block block, World world, BlockPos pos, IBlockState state) {
        Item item = Item.getItemFromBlock(block);
        if (item != net.minecraft.init.Items.AIR) return new ItemStack(item);
        NonNullList<ItemStack> drops = NonNullList.create();
        if (tableDrops(block, drops, world, pos, state, 0) && !drops.isEmpty()) return drops.get(0).copy();
        return null;
    }
}
