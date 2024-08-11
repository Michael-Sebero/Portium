package com.michaelsebero.portium.mixin.client;

import com.michaelsebero.portium.world.biome.Biome118;
import com.michaelsebero.portium.world.v118.gen.ChunkGenerator118;
import com.michaelsebero.portium.world.v118.gen.Generation118Events;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Rain or snow as 1.18 draws it in an Overworld of 1.18.2 generation: by the temperature 1.18 gives the height (its
 * air cools from y 80 there, y 144 here), not 1.12's, which would turn the raised land's taigas to snow.
 */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRendererWeather118 {

    @Shadow @Final private Minecraft mc;

    private float portium$temperature(Biome biome, BlockPos pos) {
        World world = this.mc.world;
        if (world == null || !Generation118Events.is118(world)) return biome.getTemperature(pos);
        float base = biome.getTemperature(new BlockPos(pos.getX(), 0, pos.getZ()));
        return Biome118.temperature118(base, pos.getX(), pos.getY() - ChunkGenerator118.OFFSET, pos.getZ());
    }

    @Redirect(method = "addRainParticles", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/biome/Biome;getTemperature(Lnet/minecraft/util/math/BlockPos;)F"))
    private float portium$rainParticles(Biome biome, BlockPos pos) {
        return this.portium$temperature(biome, pos);
    }

    @Redirect(method = "renderRainSnow", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/biome/Biome;getTemperature(Lnet/minecraft/util/math/BlockPos;)F"))
    private float portium$rainSnow(Biome biome, BlockPos pos) {
        return this.portium$temperature(biome, pos);
    }
}
