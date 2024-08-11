package com.michaelsebero.portium.mods116.adapter;

import com.google.common.collect.Multimap;
import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.adapter.IItemPropertyHolder;
import com.michaelsebero.portium.modern.mc.item.Item$Properties;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;

/**
 * What a 1.16 mod's pickaxe extends, and what {@code new PickaxeItem(...)} in 1.16 code makes: 1.12's pickaxe over a 1.12
 * material made from 1.16's tier (see {@link Tools116}), with 1.16's attack damage and speed.
 */
public class PickaxeItem116 extends ItemPickaxe implements Tiered116 {

    @Override
    public Object portium$tier116() {
        return this.tier;
    }


    protected final Object tier;
    private final float attackDamage116;
    private final float attackSpeed116;

    public PickaxeItem116(Object tier, int damage, float speed, Item$Properties properties) {
        super(Tools116.material(tier));
        this.tier = tier;
        this.attackDamage116 = damage + Tools116.tierDamage(tier);
        this.attackSpeed116 = speed;
        ((IItemPropertyHolder) this).portium$applyItemProperties(properties);
        // 1.16 gives a tool its tier's durability unless its properties set one.
        if (properties.getMaxDamage() <= 0) setMaxDamage(Tools116.durability(tier));
    }

    /** 1.16's: the tier. */
    @Srg("func_200891_e")
    public Object getTier116() {
        return this.tier;
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return Tools116.repairs(this.tier, repair) || super.getIsRepairable(toRepair, repair);
    }

    @Override
    public int getItemEnchantability() {
        return Tools116.enchantability(this.tier, super.getItemEnchantability());
    }

    @Override
    public Multimap<String, AttributeModifier> getItemAttributeModifiers(EntityEquipmentSlot slot) {
        return Tools116.modifiers(super.getItemAttributeModifiers(slot), slot, this.attackDamage116, this.attackSpeed116, ATTACK_DAMAGE_MODIFIER, ATTACK_SPEED_MODIFIER);
    }

    /** 1.16's key, from the registry name, as Portium's other 1.16 items have. */
    @Override
    public String getTranslationKey() {
        return com.michaelsebero.portium.modern.adapter.ModernItems.translationKey(this, super.getTranslationKey());
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return getTranslationKey();
    }
}
