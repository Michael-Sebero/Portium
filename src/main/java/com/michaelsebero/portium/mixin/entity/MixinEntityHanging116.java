package com.michaelsebero.portium.mixin.entity;

import net.minecraft.entity.EntityHanging;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16's hanging entities face south until told otherwise; 1.12's face nowhere, so a frame a 1.16 mod makes by
 * type (the world loading it, a spawn packet) would fail on its first tick and on every save.
 */
@Mixin(EntityHanging.class)
public abstract class MixinEntityHanging116 {

    @Shadow
    public EnumFacing facingDirection;

    @Inject(method = "<init>(Lnet/minecraft/world/World;)V", at = @At("RETURN"))
    private void portium$defaultFacing(World world, CallbackInfo ci) {
        if (this.facingDirection == null) this.facingDirection = EnumFacing.SOUTH;
    }
}
