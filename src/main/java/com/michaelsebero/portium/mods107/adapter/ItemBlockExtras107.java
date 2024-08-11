package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.LegacyBlocks107;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Template (see TraitCopy107): what a copy of the item adapter for a block's item adds: 1.7.10's placing methods, which 1.12's call. */
public abstract class ItemBlockExtras107 extends ItemBlock {

    /**
     * 1.7.10's item block answered {@code setUnlocalizedName} with itself as an item block (a covariant override 1.12's
     * doesn't have); a mod's item block calls that form on its super (Witchery's slabs).
     */
    @Override
    public ItemBlock setTranslationKey(String key) {
        super.setTranslationKey(key);
        return this;
    }

    /**
     * The same under its SRG id, for a normal install: reobfuscation renames only the bridge 1.12's form gets (the one
     * returning Item), not this covariant method, so a mod's call of {@code func_77655_b(String)ItemBlock} found nothing.
     * In the development environment the mod's call is renamed and goes to the method above.
     */
    public ItemBlock func_77655_b(String key) {
        super.setTranslationKey(key);
        return this;
    }


    public ItemBlockExtras107(Block block) {
        super(block);
    }

    /**
     * {@code onItemUse(stack, player, world, x, y, z, side, hx, hy, hz)}: 1.7.10's ItemBlock placed its block here (the
     * item adapter's default, which this replaces, does nothing). Placed by 1.12's ItemBlock, which calls the 1.7.10
     * hooks above (canPlaceItemBlockOnSide, placeBlockAt) and the block's own (placement state, onBlockPlacedBy).
     */
    public boolean func_77648_a(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) {
        EnumHand hand = player.getHeldItem(EnumHand.OFF_HAND) == stack ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND;
        return super.onItemUse(player, world, new BlockPos(x, y, z), hand, EnumFacing.byIndex(side), hx, hy, hz) == EnumActionResult.SUCCESS;
    }

    /** Forge 1.7.10's {@code placeBlockAt(stack, player, world, x, y, z, side, hx, hy, hz, meta)}. */
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
        return super.placeBlockAt(stack, player, world, new BlockPos(x, y, z), EnumFacing.byIndex(side), hx, hy, hz, LegacyBlocks107.stateOf(this.block, meta));
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hx, float hy, float hz, IBlockState state) {
        return placeBlockAt(stack, player, world, pos.getX(), pos.getY(), pos.getZ(), side.getIndex(), hx, hy, hz, this.block.getMetaFromState(state));
    }

    /** {@code canPlaceItemBlockOnSide(world, x, y, z, side, player, stack)} (client-only, as in 1.7.10 and 1.12). */
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack) {
        return super.canPlaceBlockOnSide(world, new BlockPos(x, y, z), EnumFacing.byIndex(side), player, stack);
    }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side, EntityPlayer player, ItemStack stack) {
        return func_150936_a(world, pos.getX(), pos.getY(), pos.getZ(), side.getIndex(), player, stack);
    }
}
