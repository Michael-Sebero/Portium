package com.michaelsebero.portium.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.michaelsebero.portium.PortiumConfig;
import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.client.ShaderCompat;
import com.michaelsebero.portium.world.waterlog.Waterlogging;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockFluidRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.color.BlockColors;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.13 water: grayscale water textures tinted by the biome, including the underside, which 1.12 left untinted; and
 * waterlogged cells shape the water surface around them as still sources. Under a shader pack, water keeps 1.12's
 * texture and tint, and water drawn for another block is attributed to water (see {@link ShaderCompat}).
 */
@Mixin(BlockFluidRenderer.class)
public abstract class MixinBlockFluidRenderer {

    @Shadow @Final private TextureAtlasSprite[] atlasSpritesWater;

    /** 1.13's grayscale still and flowing water; vanilla's blue ones stay in {@code atlasSpritesWater}. */
    @Unique
    private final TextureAtlasSprite[] portium$newWaterSprites = new TextureAtlasSprite[2];

    @Inject(method = "initAtlasSprites", at = @At("TAIL"))
    private void portium$initNewWaterSprites(CallbackInfo ci) {
        TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
        this.portium$newWaterSprites[0] = map.getAtlasSprite(Tags.MOD_ID + ":blocks/water_still");
        this.portium$newWaterSprites[1] = map.getAtlasSprite(Tags.MOD_ID + ":blocks/water_flow");
    }

    @Redirect(method = "renderFluid", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/renderer/BlockFluidRenderer;atlasSpritesWater:[Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private TextureAtlasSprite[] portium$waterSprites(BlockFluidRenderer self) {
        if (!PortiumConfig.visuals.newWaterColors || this.portium$newWaterSprites[0] == null || ShaderCompat.legacyWater()) return this.atlasSpritesWater;
        return this.portium$newWaterSprites;
    }

    @Inject(method = "renderFluid", at = @At("HEAD"))
    private void portium$beginWater(IBlockAccess world, IBlockState state, BlockPos pos, BufferBuilder buffer, CallbackInfoReturnable<Boolean> cir) {
        if (state.getMaterial() == Material.WATER) ShaderCompat.beginWater(world, pos, buffer);
    }

    @Inject(method = "renderFluid", at = @At("RETURN"))
    private void portium$endWater(IBlockAccess world, IBlockState state, BlockPos pos, BufferBuilder buffer, CallbackInfoReturnable<Boolean> cir) {
        if (state.getMaterial() == Material.WATER) ShaderCompat.endWater(buffer);
    }

    /** Under a shader pack, 1.12's tint goes with 1.12's texture: packs on 1.12 are made for that pair. */
    @WrapOperation(method = "renderFluid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/color/BlockColors;colorMultiplier(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;I)I"))
    private int portium$legacyTintUnderShaders(BlockColors colors, IBlockState state, IBlockAccess world, BlockPos pos, int tintIndex, Operation<Integer> original) {
        if (PortiumConfig.visuals.newWaterColors && state.getMaterial() == Material.WATER && ShaderCompat.legacyWater()) {
            return ShaderCompat.legacyWaterColor(world, pos);
        }
        return original.call(colors, state, world, pos, tintIndex);
    }

    @WrapOperation(method = "renderFluid",
            slice = @Slice(
                    from = @At(value = "INVOKE", target = "Lnet/minecraft/block/state/IBlockState;getPackedLightmapCoords(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;)I", ordinal = 1),
                    to = @At(value = "INVOKE", target = "Lnet/minecraft/block/state/IBlockState;getPackedLightmapCoords(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;)I", ordinal = 2)),
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/BufferBuilder;color(FFFF)Lnet/minecraft/client/renderer/BufferBuilder;"))
    private BufferBuilder portium$tintUnderside(BufferBuilder buffer, float red, float green, float blue, float alpha, Operation<BufferBuilder> original,
                                                @Local(argsOnly = true) IBlockState state,
                                                @Local(ordinal = 0) float tintRed, @Local(ordinal = 1) float tintGreen, @Local(ordinal = 2) float tintBlue) {
        if (PortiumConfig.visuals.newWaterColors && state.getMaterial() == Material.WATER && !ShaderCompat.legacyWater()) {
            return original.call(buffer, red * tintRed, green * tintGreen, blue * tintBlue, alpha);
        }
        return original.call(buffer, red, green, blue, alpha);
    }

    /**
     * A fluid lit at least by its own light, as 1.16 draws fluids (its light read includes the block's emission). 1.12
     * reads only the light stored around it, which the Nether's lava seas often don't have yet (1.12 lights them
     * slowly, near players, as it has no sky light check there), so distant lava showed dark patches.
     */
    @WrapOperation(method = "renderFluid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/state/IBlockState;getPackedLightmapCoords(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;)I"))
    private int portium$ownLight(IBlockState state, IBlockAccess world, BlockPos pos, Operation<Integer> original) {
        int packed = original.call(state, world, pos);
        @SuppressWarnings("deprecation")
        int own = state.getLightValue();
        if (own <= 0) return packed;
        int block = Math.max(packed >> 4 & 15, own);
        return packed & ~(15 << 4) | block << 4;
    }

    @Redirect(method = "getFluidHeight", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/IBlockAccess;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
    private IBlockState portium$waterloggedIsSource(IBlockAccess world, BlockPos pos) {
        return Waterlogging.isWaterlogged(world, pos) ? Blocks.WATER.getDefaultState() : world.getBlockState(pos);
    }
}
