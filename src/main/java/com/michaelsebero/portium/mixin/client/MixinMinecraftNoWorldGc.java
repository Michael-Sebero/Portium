package com.michaelsebero.portium.mixin.client;

import com.michaelsebero.portium.PortiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@code Minecraft.loadWorld} ends with {@code System.gc()}, run at every dimension change and world load. On a large heap
 * that full collection pauses everything for a second or two on all cores; the JVM collects by itself when it must.
 */
@Mixin(Minecraft.class)
@SideOnly(Side.CLIENT)
public abstract class MixinMinecraftNoWorldGc {

    @Redirect(method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V", at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"))
    private void portium$noForcedCollection() {
        if (!PortiumConfig.mechanics.skipWorldChangeGc) System.gc();
    }
}
