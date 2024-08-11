package com.michaelsebero.portium.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge 1.12's entity factory answers null when a mob's constructor throws (it logs the error); 1.12's spawners then
 * use the null and the world's tick crashes. A spawn that made nothing is treated as the failure it is: an exception,
 * which both spawners already catch and skip (a broken mod's mob doesn't spawn, the world goes on).
 */
@Mixin(WorldEntitySpawner.class)
public abstract class MixinWorldEntitySpawnerNull {

    @WrapOperation(method = {"findChunksForSpawning", "performWorldGenSpawning"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/biome/Biome$SpawnListEntry;newInstance(Lnet/minecraft/world/World;)Lnet/minecraft/entity/EntityLiving;"))
    private static EntityLiving portium$noNullSpawn(Biome.SpawnListEntry entry, World world, Operation<EntityLiving> original) throws Exception {
        EntityLiving made = original.call(entry, world);
        if (made == null) throw new InstantiationException("Couldn't make a " + entry.entityClass.getName() + " to spawn");
        return made;
    }
}
