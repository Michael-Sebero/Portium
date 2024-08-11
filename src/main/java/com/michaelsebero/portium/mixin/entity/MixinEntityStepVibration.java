package com.michaelsebero.portium.mixin.entity;

import com.michaelsebero.portium.block.sculk.Vibration;
import com.michaelsebero.portium.block.sculk.Vibrations;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.17's STEP and SWIM vibrations: an entity's footstep and swimming sounds are the moments 1.17 sends them. */
@Mixin(Entity.class)
public abstract class MixinEntityStepVibration {

    @Inject(method = "playStepSound", at = @At("HEAD"))
    private void portium$stepVibration(BlockPos pos, Block block, CallbackInfo ci) {
        Vibrations.emit((Entity) (Object) this, Vibration.STEP);
    }

    @Inject(method = "getSwimSound", at = @At("HEAD"))
    private void portium$swimVibration(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.util.SoundEvent> cir) {
        Vibrations.emit((Entity) (Object) this, Vibration.SWIM);
    }
}
