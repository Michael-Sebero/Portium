package com.michaelsebero.portium.modern.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.mc.item.Item$Properties;
import com.michaelsebero.portium.modern.mc.item.ItemUseContext;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;

/**
 * What a 1.13 mod's {@code Item} subclasses extend instead of 1.12's {@code Item}, and what {@code new Item(...)} in
 * 1.13 code makes: 1.12's item made from 1.13's properties, with 1.13's {@code onItemUse} and names.
 */
public class ModernItem extends Item {

    /** 1.14's food, if the item is one. */
    @javax.annotation.Nullable
    private final FoodValues food;

    public ModernItem(Item$Properties properties) {
        ((IItemPropertyHolder) this).portium$applyItemProperties(properties);
        this.food = properties.getFood();
    }

    @javax.annotation.Nullable
    public FoodValues portium$getFood() {
        return this.food;
    }

    // Eating, as 1.14's items with food do.

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return this.food == null ? super.getMaxItemUseDuration(stack) : this.food.fast ? 16 : 32;
    }

    @Override
    public net.minecraft.item.EnumAction getItemUseAction(ItemStack stack) {
        return this.food == null ? super.getItemUseAction(stack) : net.minecraft.item.EnumAction.EAT;
    }

    @Override
    public net.minecraft.util.ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (this.food == null) return super.onItemRightClick(world, player, hand);
        ItemStack stack = player.getHeldItem(hand);
        if (!player.canEat(this.food.alwaysEdible)) return new net.minecraft.util.ActionResult<>(EnumActionResult.FAIL, stack);
        player.setActiveHand(hand);
        return new net.minecraft.util.ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, net.minecraft.entity.EntityLivingBase entity) {
        if (this.food == null) return super.onItemUseFinish(stack, world, entity);
        ModernItems.eat(this.food, stack, world, entity);
        return stack;
    }

    @Srg("func_195939_a")
    public EnumActionResult onItemUse(ItemUseContext context) {
        return EnumActionResult.PASS;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                      float hitZ) {
        EnumActionResult overridden = com.michaelsebero.portium.mods116.shim.ItemOverrides116.use(this, player, world, pos, hand);
        if (overridden != null) return overridden;
        return onItemUse(ModernItems.context(player, world, pos, hand, facing, hitX, hitY, hitZ));
    }

    /** Forge's {@code onItemUseFirst(stack, context)} (before the block is used), which mods override (Create's cogwheels): asked from 1.12's. */
    public EnumActionResult onItemUseFirst(net.minecraft.item.ItemStack stack, com.michaelsebero.portium.modern.mc.item.ItemUseContext context) {
        return EnumActionResult.PASS;
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hitX, float hitY, float hitZ, EnumHand hand) {
        return onItemUseFirst(player.getHeldItem(hand), ModernItems.context(player, world, pos, hand, side, hitX, hitY, hitZ));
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
