package com.michaelsebero.portium.mods116.adapter;

import com.google.common.collect.Multimap;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.common.util.EnumHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * What the 1.16 tools (sword, pickaxe, axe, shovel, hoe) share here: 1.16 describes their material with an
 * {@code IItemTier}, a class of Minecraft 1.16.5's own taken as an object (a mod's own, or 1.12's {@code ToolMaterial}
 * standing for vanilla's tiers, which are used as they are); Portium makes a 1.12 material of the same values for a
 * mod's. 1.16's attack damage (the tier's plus the item's) and speed replace 1.12's, which are fixed per kind of tool.
 */
final class Tools116 {

    private static final Map<Object, Item.ToolMaterial> MATERIALS = new ConcurrentHashMap<>();
    private static final AtomicInteger COUNTER = new AtomicInteger();

    private Tools116() {}

    /** The 1.12 material of a 1.16 tier. */
    static Item.ToolMaterial material(Object tier) {
        if (tier instanceof Item.ToolMaterial) return (Item.ToolMaterial) tier;
        return MATERIALS.computeIfAbsent(tier, Tools116::make);
    }

    private static Item.ToolMaterial make(Object tier) {
        String name = "PORTIUM_TIER_" + COUNTER.incrementAndGet() + "_" + (tier instanceof Enum ? ((Enum<?>) tier).name() : "CUSTOM").replaceAll("[^A-Za-z0-9_]", "_");
        Item.ToolMaterial made = EnumHelper.addToolMaterial(name, number(tier, "func_200925_d").intValue(), number(tier, "func_200926_a").intValue(),
                number(tier, "func_200928_b").floatValue(), number(tier, "func_200929_c").floatValue(), number(tier, "func_200927_e").intValue());
        if (made == null) throw new IllegalStateException("Couldn't make a 1.12 tool material for " + tier);
        return made;
    }

    /** The tier's own durability, unless the item's properties gave one. */
    static int durability(Object tier) {
        return tier instanceof Item.ToolMaterial ? ((Item.ToolMaterial) tier).getMaxUses() : number(tier, "func_200926_a").intValue();
    }

    static float tierDamage(Object tier) {
        return tier instanceof Item.ToolMaterial ? ((Item.ToolMaterial) tier).getAttackDamage() : number(tier, "func_200929_c").floatValue();
    }

    static int enchantability(Object tier, int fallback) {
        return tier instanceof Item.ToolMaterial ? fallback : number(tier, "func_200927_e").intValue();
    }

    /** Whether the tier's repair material accepts the stack (a mod's tier only; 1.12's materials repair as 1.12 does). */
    static boolean repairs(Object tier, ItemStack repair) {
        if (tier instanceof Item.ToolMaterial) return false;
        Object ingredient = call(tier, "func_200924_f");
        return ingredient instanceof Ingredient && ((Ingredient) ingredient).apply(repair);
    }

    /** 1.16's weapon modifiers, in place of 1.12's, on the main hand. */
    static Multimap<String, AttributeModifier> modifiers(Multimap<String, AttributeModifier> modifiers, EntityEquipmentSlot slot, float damage, float speed,
                                                         UUID damageId, UUID speedId) {
        if (slot == EntityEquipmentSlot.MAINHAND) {
            modifiers.removeAll(SharedMonsterAttributes.ATTACK_DAMAGE.getName());
            modifiers.removeAll(SharedMonsterAttributes.ATTACK_SPEED.getName());
            modifiers.put(SharedMonsterAttributes.ATTACK_DAMAGE.getName(), new AttributeModifier(damageId, "Weapon modifier", damage, 0));
            modifiers.put(SharedMonsterAttributes.ATTACK_SPEED.getName(), new AttributeModifier(speedId, "Weapon modifier", speed, 0));
        }
        return modifiers;
    }

    private static Number number(Object tier, String srg) {
        Object value = call(tier, srg);
        return value instanceof Number ? (Number) value : 0;
    }

    @Nullable
    private static Object call(Object tier, String srg) {
        for (Method method : tier.getClass().getMethods()) {
            if (!method.getName().equals(srg) || method.getParameterCount() != 0) continue;
            try {
                method.setAccessible(true);
                return method.invoke(tier);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Couldn't read " + srg + " of tool tier " + tier, e);
            }
        }
        throw new IllegalStateException("Tool tier " + tier + " has no " + srg);
    }
}
