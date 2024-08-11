package com.michaelsebero.portium.mods116.adapter;

import net.minecraft.entity.Entity;

/** What 1.12 draws a 1.16 mod's entity renderer through: its 1.16 {@code render} (see {@link EntityRenderer116}, {@link LivingRenderer116}). */
public interface Renderer116 {

    void draw116(Entity entity, float yaw, float partialTicks, Object matrixStack, Object buffers, int light);

    /** Where 1.16 draws the entity from, off its position (the renderer's {@code getRenderOffset}). */
    net.minecraft.util.math.Vec3d offset116(Entity entity, float partialTicks);

    /** The light 1.16 draws the entity at (the renderer's {@code getPackedLight}, from its block and sky light). */
    int light116(Entity entity, float partialTicks);

    /** 1.16's block and sky light an entity is drawn at, packed as 1.12 packs a light value. */
    static int packedLight(int block, int sky) {
        return sky << 20 | block << 4;
    }

    static net.minecraft.util.math.BlockPos lightPos(Entity entity, float partialTicks) {
        return new net.minecraft.util.math.BlockPos(entity.getPositionEyes(partialTicks));
    }

    static int blockLight(Entity entity, net.minecraft.util.math.BlockPos pos) {
        return entity.isBurning() ? 15 : entity.world.getLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, pos);
    }

    static int skyLight(Entity entity, net.minecraft.util.math.BlockPos pos) {
        return entity.world.getLightFor(net.minecraft.world.EnumSkyBlock.SKY, pos);
    }
}
