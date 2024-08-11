package com.michaelsebero.portium.client.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.nio.ByteOrder;

/**
 * The Nether biomes' ambient particles (ash and spores), at 1.16's full density (thousands alive in a basalt delta)
 * and made cheap enough for 1.12's main thread, which ticks and draws every particle itself. What they look like and
 * how they move is 1.16's; what changes is the cost:
 * <ul>
 * <li>light is looked up once a tick, and only when the particle enters another block (or every half second), not
 * every frame with a new block position each time;</li>
 * <li>moving adds to the position (these particles don't collide, as in 1.16) instead of making a new box each tick;</li>
 * <li>a quad goes into the vertex buffer as one bulk copy of its 28 ints, not 16 builder calls with four new vectors.</li>
 * </ul>
 * Where the fast path can't be used (another vertex format, a rotated particle, a big-endian machine), 1.12's own
 * drawing is used.
 */
public abstract class ParticleAmbient116 extends Particle {

    private static final boolean LITTLE_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;
    private static final BlockPos.MutableBlockPos SCRATCH = new BlockPos.MutableBlockPos();
    /** One quad of PARTICLE_POSITION_TEX_COLOR_LMAP (7 ints a vertex), reused: drawing is on the client thread only. */
    private static final int[] QUAD = new int[28];

    private int lightX = Integer.MIN_VALUE;
    private int lightY;
    private int lightZ;
    private int lightTimer;
    private int light;

    protected ParticleAmbient116(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    protected ParticleAmbient116(World world, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        super(world, x, y, z, xSpeed, ySpeed, zSpeed);
    }

    /** Moves by the given amounts, as 1.12's move does for a particle that doesn't collide, without a new box. */
    protected void drift(double x, double y, double z) {
        this.posX += x;
        this.posY += y;
        this.posZ += z;
    }

    /** The light where the particle is, refreshed when it enters another block or every ten ticks. */
    protected void updateLight() {
        int x = MathHelper.floor(this.posX);
        int y = MathHelper.floor(this.posY);
        int z = MathHelper.floor(this.posZ);
        if (x == this.lightX && y == this.lightY && z == this.lightZ && --this.lightTimer > 0) return;
        this.lightX = x;
        this.lightY = y;
        this.lightZ = z;
        this.lightTimer = 10;
        SCRATCH.setPos(x, y, z);
        this.light = this.world.isBlockLoaded(SCRATCH) ? this.world.getCombinedLight(SCRATCH, 0) : 0;
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        if (this.lightX == Integer.MIN_VALUE) updateLight();
        return this.light;
    }

    /** 1.12's particle quad, written in one copy: the same corners, texture, colour and light as {@code super}. */
    @Override
    public void renderParticle(BufferBuilder buffer, Entity entity, float partialTicks, float rotationX, float rotationZ, float rotationYZ,
                               float rotationXY, float rotationXZ) {
        if (!LITTLE_ENDIAN || this.particleAngle != 0.0F || buffer.getVertexFormat() != DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP) {
            super.renderParticle(buffer, entity, partialTicks, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
            return;
        }
        float minU = (float) this.particleTextureIndexX / 16.0F;
        float maxU = minU + 0.0624375F;
        float minV = (float) this.particleTextureIndexY / 16.0F;
        float maxV = minV + 0.0624375F;
        if (this.particleTexture != null) {
            minU = this.particleTexture.getMinU();
            maxU = this.particleTexture.getMaxU();
            minV = this.particleTexture.getMinV();
            maxV = this.particleTexture.getMaxV();
        }
        float size = 0.1F * this.particleScale;
        float x = (float) (this.prevPosX + (this.posX - this.prevPosX) * (double) partialTicks - interpPosX);
        float y = (float) (this.prevPosY + (this.posY - this.prevPosY) * (double) partialTicks - interpPosY);
        float z = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * (double) partialTicks - interpPosZ);
        int brightness = getBrightnessForRender(partialTicks);
        // 1.12's lightmap(sky, block) stores block then sky as shorts: little-endian, that's the packed brightness as is.
        int lightmap = brightness;
        int color = channel(this.particleAlpha) << 24 | channel(this.particleBlue) << 16 | channel(this.particleGreen) << 8 | channel(this.particleRed);
        float ax = rotationX * size;
        float ay = rotationZ * size;
        float az = rotationYZ * size;
        float bx = rotationXY * size;
        float bz = rotationXZ * size;
        vertex(0, x - ax - bx, y - ay, z - az - bz, maxU, maxV, color, lightmap);
        vertex(7, x - ax + bx, y + ay, z - az + bz, maxU, minV, color, lightmap);
        vertex(14, x + ax + bx, y + ay, z + az + bz, minU, minV, color, lightmap);
        vertex(21, x + ax - bx, y - ay, z + az - bz, minU, maxV, color, lightmap);
        buffer.addVertexData(QUAD);
    }

    private static void vertex(int at, float x, float y, float z, float u, float v, int color, int lightmap) {
        QUAD[at] = Float.floatToRawIntBits(x);
        QUAD[at + 1] = Float.floatToRawIntBits(y);
        QUAD[at + 2] = Float.floatToRawIntBits(z);
        QUAD[at + 3] = Float.floatToRawIntBits(u);
        QUAD[at + 4] = Float.floatToRawIntBits(v);
        QUAD[at + 5] = color;
        QUAD[at + 6] = lightmap;
    }

    /** A colour channel as 1.12's builder stores it: the float times 255, as a byte. */
    private static int channel(float value) {
        return ((int) (value * 255.0F)) & 0xFF;
    }
}
