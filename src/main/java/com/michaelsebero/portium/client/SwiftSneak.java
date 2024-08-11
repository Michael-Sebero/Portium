package com.michaelsebero.portium.client;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.enchantment.EnchantmentSwiftSneak;
import com.michaelsebero.portium.init.PortiumEnchantments;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** 1.19's Swift Sneak: 1.12 sneaks at 0.3 of the input (MovementInputFromOptions); this scales it to the enchantment's speed. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class SwiftSneak {

    @SubscribeEvent
    public static void onInput(InputUpdateEvent event) {
        if (!event.getMovementInput().sneak || PortiumEnchantments.SWIFT_SNEAK.getRegistryName() == null) return;
        int level = EnchantmentHelper.getMaxEnchantmentLevel(PortiumEnchantments.SWIFT_SNEAK, event.getEntityPlayer());
        if (level <= 0) return;
        float scale = EnchantmentSwiftSneak.sneakingSpeed(level) / 0.3F;
        event.getMovementInput().moveStrafe *= scale;
        event.getMovementInput().moveForward *= scale;
    }

    private SwiftSneak() {}
}
