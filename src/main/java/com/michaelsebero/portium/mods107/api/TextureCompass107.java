package com.michaelsebero.portium.mods107.api;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * 1.7.10's {@code TextureCompass} (an animated sprite turning to a point), which 1.9 replaced with item model
 * properties. Mods' own needles extend it (Witchery's entity locator, overriding {@link #func_94241_a}); the frame is
 * picked from the angle as 1.7.10 did, on 1.12's sprite.
 */
public class TextureCompass107 extends TextureAtlasSprite {

    /** 1.7.10's {@code currentAngle} and {@code angleDelta}. */
    public double field_94244_i;
    public double field_94242_j;

    public TextureCompass107(String name) {
        super(name);
    }

    @Override
    public void updateAnimation() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world != null && minecraft.player != null) {
            func_94241_a(minecraft.world, minecraft.player.posX, minecraft.player.posZ, minecraft.player.rotationYaw, false, false);
        } else {
            func_94241_a(null, 0.0D, 0.0D, 0.0D, true, false);
        }
    }

    /** 1.7.10's {@code updateCompass(world, x, z, yaw, noTarget, instant)}: toward the world's spawn here. */
    public void func_94241_a(World world, double x, double z, double yaw, boolean noTarget, boolean instant) {
        if (this.framesTextureData.isEmpty()) return;
        double target = 0.0D;
        if (world != null && !noTarget) {
            net.minecraft.util.math.BlockPos spawn = world.getSpawnPoint();
            target = (yaw - 90.0D) * Math.PI / 180.0D - Math.atan2(spawn.getZ() - z, spawn.getX() - x);
            if (!world.provider.isSurfaceWorld()) target = Math.random() * Math.PI * 2.0D;
        }
        if (instant) {
            this.field_94244_i = target;
        } else {
            double delta = target - this.field_94244_i;
            while (delta < -Math.PI) delta += Math.PI * 2.0D;
            while (delta >= Math.PI) delta -= Math.PI * 2.0D;
            delta = MathHelper.clamp(delta, -1.0D, 1.0D);
            this.field_94242_j += delta * 0.1D;
            this.field_94242_j *= 0.8D;
            this.field_94244_i += this.field_94242_j;
        }
        int frame = (int) ((this.field_94244_i / (Math.PI * 2.0D) + 1.0D) * this.framesTextureData.size()) % this.framesTextureData.size();
        frame = (frame + this.framesTextureData.size()) % this.framesTextureData.size();
        if (frame != this.frameCounter) {
            this.frameCounter = frame;
            TextureUtil.uploadTextureMipmap(this.framesTextureData.get(this.frameCounter), this.width, this.height, this.originX, this.originY, false, false);
        }
    }
}
