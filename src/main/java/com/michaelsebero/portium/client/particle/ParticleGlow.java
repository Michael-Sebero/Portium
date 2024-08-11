package com.michaelsebero.portium.client.particle;

import com.michaelsebero.portium.Tags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * 1.17's glow particle as a glow squid gives off: a small speck, pale green or dark teal, drifting slowly, which grows
 * brighter (block light up to 15) over its short life.
 */
public class ParticleGlow extends Particle {

    public static final ResourceLocation SPRITE = new ResourceLocation(Tags.MOD_ID, "particle/glow");

    public ParticleGlow(World world, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        super(world, x, y, z, 0.5D - Math.random(), ySpeed, 0.5D - Math.random());
        // As 1.17's GlowSquidProvider: sideways speed random, vertical damped, and nearly still when given no sideways speed.
        this.motionY *= 0.2D;
        if (xSpeed == 0.0D && zSpeed == 0.0D) {
            this.motionX *= 0.1D;
            this.motionZ *= 0.1D;
        }
        if (this.rand.nextBoolean()) this.setRBGColorF(0.6F, 1.0F, 0.8F);
        else this.setRBGColorF(0.08F, 0.4F, 0.4F);
        this.particleScale *= 0.75F;
        this.canCollide = false;
        this.particleMaxAge = (int) (8.0D / (this.rand.nextDouble() * 0.8D + 0.2D));
        this.setParticleTexture(Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(SPRITE.toString()));
    }

    @Override
    public int getFXLayer() {
        return 1;
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        float age = MathHelper.clamp((this.particleAge + partialTicks) / this.particleMaxAge, 0.0F, 1.0F);
        int packed = super.getBrightnessForRender(partialTicks);
        int block = Math.min(240, (packed & 255) + (int) (age * 15.0F * 16.0F));
        return block | (packed >> 16 & 255) << 16;
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        double motionYBefore = this.motionY;
        this.move(this.motionX, this.motionY, this.motionZ);
        // 1.17's speedUpWhenYMotionIsBlocked.
        if (motionYBefore != 0.0D && this.posY == this.prevPosY) {
            this.motionX *= 1.1D;
            this.motionZ *= 1.1D;
        }
        this.motionX *= 0.96D;
        this.motionY *= 0.96D;
        this.motionZ *= 0.96D;
    }
}
