package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.world.biome.Biome118;
import com.michaelsebero.portium.world.v118.gen.ChunkGenerator118;
import com.michaelsebero.portium.world.v118.gen.Generation118Events;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Snow and ice in worlds of 1.18.2 generation: 1.18's air cools from y 80 (1.12's from y 64), and its terrain stands
 * 64 blocks higher here, so freezing and snowfall take the temperature 1.18 gives the block.
 */
@Mixin(World.class)
public abstract class MixinWorldTemperature118 {

    private float portium$temperature(Biome biome, BlockPos pos) {
        if (!Generation118Events.is118((World) (Object) this)) return biome.getTemperature(pos);
        float base = biome.getTemperature(new BlockPos(pos.getX(), 0, pos.getZ()));
        return Biome118.temperature118(base, pos.getX(), pos.getY() - ChunkGenerator118.OFFSET, pos.getZ());
    }

    @Redirect(method = "canBlockFreezeBody", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/biome/Biome;getTemperature(Lnet/minecraft/util/math/BlockPos;)F"))
    private float portium$freezeTemperature(Biome biome, BlockPos pos) {
        return this.portium$temperature(biome, pos);
    }

    @Redirect(method = "canSnowAtBody", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/biome/Biome;getTemperature(Lnet/minecraft/util/math/BlockPos;)F"))
    private float portium$snowTemperature(Biome biome, BlockPos pos) {
        return this.portium$temperature(biome, pos);
    }
}
