package com.michaelsebero.portium.mixin.entity;

import com.michaelsebero.portium.modern.mc.entity.EntityType;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells an entity type which class its 1.16 factory makes, as soon as the entity's base constructor has run: the factory is
 * called without a world to learn the class, and a 1.16 constructor that uses the world after that (to add its goals,
 * say) fails, which would otherwise leave the class unknown and the entity unregistered.
 */
@Mixin(Entity.class)
public abstract class MixinEntityLearnClass {

    @Inject(method = "<init>(Lnet/minecraft/world/World;)V", at = @At("RETURN"))
    private void portium$learnClass(World world, CallbackInfo ci) {
        EntityType.learning((Entity) (Object) this);
    }
}
