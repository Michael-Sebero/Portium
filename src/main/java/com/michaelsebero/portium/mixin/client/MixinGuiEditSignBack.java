package com.michaelsebero.portium.mixin.client;

import com.michaelsebero.portium.block.sign.SignSides;
import net.minecraft.block.BlockSign;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20: the sign editor opened from behind a sign edits its back. 1.12's editor edits {@code signText}, so the back's
 * lines stand in for the front's while it's open; what it sends on closing are those, which the server puts on the back
 * (MixinNetHandlerPlayServerSign decides the side as the server did when the player clicked: the side they face).
 */
@Mixin(GuiEditSign.class)
public abstract class MixinGuiEditSignBack {

    @Shadow
    @Final
    private TileEntitySign tileSign;

    @Unique
    private ITextComponent[] portium$front;

    @Inject(method = "initGui", at = @At("HEAD"))
    private void portium$editBack(CallbackInfo ci) {
        if (this.portium$front != null || !(this.tileSign instanceof SignSides.Sided) || this.tileSign.getWorld() == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        IBlockState state = this.tileSign.getWorld().getBlockState(this.tileSign.getPos());
        if (mc.player == null || !(state.getBlock() instanceof BlockSign)
                || SignSides.isFacingFront(this.tileSign.getWorld(), this.tileSign.getPos(), state, mc.player)) return;
        this.portium$front = this.tileSign.signText.clone();
        ITextComponent[] back = ((SignSides.Sided) this.tileSign).portium$getBackText();
        System.arraycopy(back, 0, this.tileSign.signText, 0, Math.min(back.length, this.tileSign.signText.length));
    }

    @Inject(method = "onGuiClosed", at = @At("RETURN"))
    private void portium$restoreFront(CallbackInfo ci) {
        if (this.portium$front == null) return;
        ITextComponent[] back = ((SignSides.Sided) this.tileSign).portium$getBackText();
        System.arraycopy(this.tileSign.signText, 0, back, 0, Math.min(back.length, this.tileSign.signText.length));
        System.arraycopy(this.portium$front, 0, this.tileSign.signText, 0, this.portium$front.length);
        this.portium$front = null;
    }
}
