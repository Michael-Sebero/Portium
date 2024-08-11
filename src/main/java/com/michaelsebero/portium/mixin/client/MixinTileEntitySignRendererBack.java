package com.michaelsebero.portium.mixin.client;

import com.michaelsebero.portium.block.sign.SignSides;
import com.michaelsebero.portium.client.render.SignText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySignRenderer;
import net.minecraft.tileentity.TileEntitySign;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.20's back text on standing and wall signs: drawn on the board's other face, after the front's. */
@Mixin(TileEntitySignRenderer.class)
public abstract class MixinTileEntitySignRendererBack {

    @Inject(method = "render(Lnet/minecraft/tileentity/TileEntitySign;DDDFIF)V", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/GlStateManager;depthMask(Z)V"))
    private void portium$backText(TileEntitySign sign, double x, double y, double z, float partialTicks, int destroyStage, float alpha, CallbackInfo ci) {
        if (destroyStage >= 0 || !(sign instanceof SignSides.Sided)) return;
        SignSides.Sided sides = (SignSides.Sided) sign;
        GlStateManager.pushMatrix();
        // Back from the front text's matrix to the sign's, turned round, and into the same place on the other face.
        GlStateManager.scale(96.0F, -96.0F, 96.0F);
        GlStateManager.translate(0.0F, -0.33333334F, -0.046666667F);
        GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(0.0F, 0.33333334F, 0.046666667F);
        GlStateManager.scale(0.010416667F, -0.010416667F, 0.010416667F);
        GlStateManager.glNormal3f(0.0F, 0.0F, -0.010416667F);
        SignText.draw(Minecraft.getMinecraft().fontRenderer, sides.portium$getBackText(), 90, 10, sides.portium$getBackColor(), sides.portium$isBackGlowing());
        GlStateManager.popMatrix();
    }
}
