package com.michaelsebero.portium.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Forge 1.16's {@code Screen.getMinecraft()}, on 1.12's screens (a 1.16 mod holding a chest screen asks it). */
@Mixin(GuiScreen.class)
@SideOnly(Side.CLIENT)
public abstract class MixinGuiScreen116 {

    @Shadow
    protected Minecraft mc;

    public Minecraft getMinecraft() {
        return this.mc;
    }
}
