package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.world.WorldGeneration;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.IChunkGenerator;
import com.michaelsebero.portium.world.v118.biome.BiomeProvider118;
import com.michaelsebero.portium.world.v118.gen.ChunkGenerator118;
import com.michaelsebero.portium.world.v118.terrain.NoiseRouter118;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells world generation hooks which world they are for while its biome source and chunk generator are built, since
 * Forge's biome layer and map generator events don't say.
 */
@Mixin(WorldProvider.class)
public abstract class MixinWorldProvider {

    @Shadow protected World world;
    @Shadow protected BiomeProvider biomeProvider;

    @Inject(method = "init", at = @At("HEAD"))
    private void portium$startInit(CallbackInfo ci) {
        WorldGeneration.startBuilding(this.world.getWorldInfo());
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void portium$endInit(CallbackInfo ci) {
        WorldGeneration.stopBuilding();
        // 1.18.2's Overworld for worlds of 1.18.2 generation (default world type; the client keeps the biomes chunks bring).
        if (!this.world.isRemote && (Object) this instanceof WorldProviderSurface && this.world.getWorldType() == WorldType.DEFAULT
                && WorldGeneration.is118(this.world)) {
            long seed = this.world.getSeed();
            this.biomeProvider = new BiomeProvider118(new NoiseRouter118(seed), seed, WorldGeneration.is120(this.world));
        }
    }

    /** 1.18's horizon is its sea level (y 63 there, 127 here): the sky's lower half darkens below it. */
    @Inject(method = "getHorizon", at = @At("HEAD"), cancellable = true, remap = false)
    private void portium$horizon118(CallbackInfoReturnable<Double> cir) {
        if ((Object) this instanceof WorldProviderSurface && this.world != null
                && com.michaelsebero.portium.world.v118.gen.Generation118Events.is118(this.world)) {
            cir.setReturnValue((double) com.michaelsebero.portium.network.Generation118Message.SEA_LEVEL);
        }
    }

    @Inject(method = "createChunkGenerator", at = @At("HEAD"), cancellable = true)
    private void portium$generator118(CallbackInfoReturnable<IChunkGenerator> cir) {
        if (this.biomeProvider instanceof BiomeProvider118) {
            cir.setReturnValue(new ChunkGenerator118(this.world, this.world.getSeed(), this.world.getWorldInfo().isMapFeaturesEnabled(),
                    (BiomeProvider118) this.biomeProvider));
        }
    }

    @Inject(method = "createChunkGenerator", at = @At("HEAD"))
    private void portium$startGenerator(CallbackInfoReturnable<?> cir) {
        WorldGeneration.startBuilding(this.world.getWorldInfo());
    }

    @Inject(method = "createChunkGenerator", at = @At("RETURN"))
    private void portium$endGenerator(CallbackInfoReturnable<?> cir) {
        WorldGeneration.stopBuilding();
    }
}
