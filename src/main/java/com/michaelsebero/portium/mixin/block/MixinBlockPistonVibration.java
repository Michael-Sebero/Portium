package com.michaelsebero.portium.mixin.block;

import com.michaelsebero.portium.block.sculk.Vibration;
import com.michaelsebero.portium.block.sculk.Vibrations;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.17's PISTON_EXTEND and PISTON_CONTRACT vibrations, when a piston's block event runs (event 0 extends, 1 and 2 retract). */
@Mixin(BlockPistonBase.class)
public abstract class MixinBlockPistonVibration {

    @Inject(method = "eventReceived", at = @At("RETURN"))
    private void portium$pistonVibration(IBlockState state, World world, BlockPos pos, int id, int param, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) Vibrations.emit(world, pos, id == 0 ? Vibration.PISTON_EXTEND : Vibration.PISTON_CONTRACT, null);
    }
}
