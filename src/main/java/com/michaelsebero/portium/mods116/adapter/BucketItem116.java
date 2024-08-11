package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.adapter.IItemPropertyHolder;
import com.michaelsebero.portium.modern.adapter.ModernItems;
import com.michaelsebero.portium.modern.mc.item.Item$Properties;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;

import java.util.function.Supplier;

/**
 * What a 1.16 mod's {@code BucketItem} subclasses extend, and what {@code new BucketItem(fluid, properties)} makes: a
 * 1.12 bucket holding a 1.16 fluid, which Forge 1.16's {@code getFluid} returns. It doesn't pick up fluids as 1.12's
 * empty bucket would.
 */
public class BucketItem116 extends ItemBucket {

    /** The 1.16 fluid's supplier (Minecraft 1.16.5's own fluid classes, which 1.12 lacks). */
    public final Supplier<?> portium$fluid;

    /** 1.16's vanilla constructor, with the fluid itself. */
    public BucketItem116(com.michaelsebero.portium.modern.mc.fluid.Fluid fluid, Item$Properties properties) {
        this(() -> fluid, properties);
    }

    public BucketItem116(Supplier<?> fluid, Item$Properties properties) {
        super(Blocks.AIR);
        this.portium$fluid = fluid;
        ((IItemPropertyHolder) this).portium$applyItemProperties(properties);
    }

    /** The block state a 1.16 fluid's source makes ({@code fluid.getDefaultState().getBlockState()}), or null. */
    @javax.annotation.Nullable
    private net.minecraft.block.state.IBlockState fluidBlock() {
        Object fluid = this.portium$fluid.get();
        if (!(fluid instanceof com.michaelsebero.portium.modern.mc.fluid.Fluid)) return null;
        return ((com.michaelsebero.portium.modern.mc.fluid.Fluid) fluid).getDefaultState().getBlockState();
    }

    /** Pours the fluid where the player looks, as a bucket does (a mod's fluid is a block of its own here). */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        net.minecraft.util.math.RayTraceResult hit = rayTrace(world, player, false);
        if (hit == null || hit.typeOfHit != net.minecraft.util.math.RayTraceResult.Type.BLOCK) return new ActionResult<>(EnumActionResult.PASS, stack);
        net.minecraft.util.math.BlockPos pos = hit.getBlockPos();
        net.minecraft.block.state.IBlockState hitState = world.getBlockState(pos);
        net.minecraft.util.math.BlockPos target = hitState.getBlock().isReplaceable(world, pos) ? pos : pos.offset(hit.sideHit);
        net.minecraft.block.state.IBlockState fluid = fluidBlock();
        if (fluid == null || !player.canPlayerEdit(target, hit.sideHit, stack)) return new ActionResult<>(EnumActionResult.PASS, stack);
        net.minecraft.block.state.IBlockState there = world.getBlockState(target);
        if (!there.getBlock().isAir(there, world, target) && !there.getBlock().isReplaceable(world, target)) return new ActionResult<>(EnumActionResult.PASS, stack);
        if (!world.isRemote) {
            world.setBlockState(target, fluid, 11);
            world.playSound(null, target, net.minecraft.init.SoundEvents.ITEM_BUCKET_EMPTY, net.minecraft.util.SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
        ItemStack result = player.capabilities.isCreativeMode ? stack : new ItemStack(net.minecraft.init.Items.BUCKET);
        return new ActionResult<>(EnumActionResult.SUCCESS, result);
    }

    @Override
    public String getTranslationKey() {
        return ModernItems.translationKey(this, super.getTranslationKey());
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return getTranslationKey();
    }

    /** 1.13/1.16's {@code getDisplayName(stack)}, which 1.12's display name asks (mods override it). */
    @com.michaelsebero.portium.modern.Srg("func_200295_i")
    public net.minecraft.util.text.ITextComponent getDisplayName(ItemStack stack) {
        return new net.minecraft.util.text.TextComponentTranslation(getTranslationKey(stack));
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return com.michaelsebero.portium.modern.adapter.ModernItems.displayName(getDisplayName(stack));
    }
}
