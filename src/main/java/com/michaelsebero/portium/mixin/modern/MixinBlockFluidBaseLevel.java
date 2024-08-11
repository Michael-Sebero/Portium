package com.michaelsebero.portium.mixin.modern;

import net.minecraftforge.fluids.BlockFluidBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Forge 1.12's fluid block takes its default level from {@code getMaxRenderHeightMeta()} while it's constructed; a
 * 1.7.10 mod's fluid answers that with what 1.7.10 meant by it (Witchery's disease: 16), past the level property's
 * 0..15. The default level is kept within the property; the mod's own answer is left for its drawing.
 */
@Mixin(value = BlockFluidBase.class, remap = false)
public abstract class MixinBlockFluidBaseLevel {

    @ModifyArg(method = "<init>(Lnet/minecraftforge/fluids/Fluid;Lnet/minecraft/block/material/Material;Lnet/minecraft/block/material/MapColor;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/block/state/IBlockState;withProperty(Lnet/minecraft/block/properties/IProperty;Ljava/lang/Comparable;)Lnet/minecraft/block/state/IBlockState;",
                    remap = true), index = 1, require = 0)
    private Comparable<?> portium$levelInRange(Comparable<?> value) {
        return value instanceof Integer ? Integer.valueOf(Math.max(0, Math.min(15, (Integer) value))) : value;
    }
}
