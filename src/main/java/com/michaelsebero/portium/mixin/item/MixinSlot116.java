package com.michaelsebero.portium.mixin.item;

import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;

/** Forge 1.16's {@code Slot.setBackground(atlas, sprite)}, which a 1.16 mod's menu calls on its slots (Curios'): 1.12 names the sprite alone. */
@Mixin(Slot.class)
public abstract class MixinSlot116 {

    public Slot setBackground(ResourceLocation atlas, ResourceLocation sprite) {
        Slot self = (Slot) (Object) this;
        self.setBackgroundLocation(sprite);
        return self;
    }
}
