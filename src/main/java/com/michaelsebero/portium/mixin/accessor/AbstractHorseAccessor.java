package com.michaelsebero.portium.mixin.accessor;

import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.inventory.ContainerHorseChest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractHorse.class)
public interface AbstractHorseAccessor {

    @Accessor("horseChest")
    ContainerHorseChest portium$getHorseChest();

    @Accessor("horseChest")
    void portium$setHorseChest(ContainerHorseChest chest);
}
