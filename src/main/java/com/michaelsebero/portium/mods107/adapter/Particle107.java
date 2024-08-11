package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.api.Tessellator107;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What a 1.7.10 mod's particles extend: 1.7.10's particle was an entity, 1.12's isn't. This is 1.12's particle with what the mods used of the entity
 * (its 1.7.10 ids: the fields are 1.12's particle's, renamed in Redirects107), its update under a name of its own (see Translator107.particles) and its
 * 1.7.10 drawing method, which is only called while the 1.7.10 mods' drawing is on.
 */
@SideOnly(Side.CLIENT)
public abstract class Particle107 extends Particle {

    /** Entity fields of 1.7.10 a mod's particle uses: collided (horizontally, vertically, at all), in a web, step height, model offset, the
     * camera size offset, distances walked, what it rides, its rotation and its icon (1.12 particles have none of these). */
    public boolean field_70123_F, field_70124_G, field_70132_H, field_70134_J, field_70135_K;
    public float field_70138_W, field_70139_V, field_70140_Q, field_82151_R, field_70129_M, field_70125_A, field_70177_z;
    public Entity field_70154_o;
    /** 1.7.10's entity {@code renderDistanceWeight} and {@code prevDistanceWalkedModified} (Ars Magica 2's particles set them). */
    public double field_70155_l = 1.0D;
    public float field_70141_P;
    /** 1.7.10's entity prevRotationYaw/Pitch and lastTickPosX/Y/Z. */
    public float field_70126_B, field_70127_C;
    public double field_70142_S, field_70137_T, field_70136_U;

    /** 1.7.10's entity {@code getBrightness(partialTicks)}: the light where the particle is, 0..1. */
    public float func_70013_c(float partialTicks) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(this.posX, this.posY, this.posZ);
        return this.world.isBlockLoaded(pos) ? this.world.getLightBrightness(pos) : 0.0F;
    }
    public com.michaelsebero.portium.mods107.api.IIcon field_70550_a;

    /** {@code setParticleIcon(icon)}. */
    public void func_110125_a(com.michaelsebero.portium.mods107.api.IIcon icon) {
        this.field_70550_a = icon;
    }

    /** {@code setVelocity(x, y, z)}. */
    public void func_70016_h(double x, double y, double z) {
        this.motionX = x;
        this.motionY = y;
        this.motionZ = z;
    }

    /** {@code setLocationAndAngles(x, y, z, yaw, pitch)}. */
    public void func_70012_b(double x, double y, double z, float yaw, float pitch) {
        setPosition(x, y, z);
        this.prevPosX = x;
        this.prevPosY = y;
        this.prevPosZ = z;
        this.field_70177_z = yaw;
        this.field_70125_A = pitch;
    }

    /** {@code getDistanceSq(x, y, z)}. */
    /** 1.7.10's entity {@code addVelocity(x, y, z)}. */
    public void func_70024_g(double x, double y, double z) {
        this.motionX += x;
        this.motionY += y;
        this.motionZ += z;
    }

    public double func_70092_e(double x, double y, double z) {
        double dx = this.posX - x, dy = this.posY - y, dz = this.posZ - z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** {@code pushOutOfBlocks(x, y, z)}: 1.12's particles don't. */
    public boolean func_145771_j(double x, double y, double z) {
        return false;
    }

    /** {@code doBlockCollisions()}, {@code canTriggerWalking()}, {@code updateFallState(distance, onGround)}, {@code isSneaking()}, {@code addEntityCrashInfo(category)}. */
    public void func_145775_I() {}

    public boolean func_70041_e_() {
        return false;
    }

    public void func_70064_a(double distance, boolean onGround) {}

    public boolean func_70093_af() {
        return false;
    }

    public void func_85029_a(net.minecraft.crash.CrashReportCategory category) {}

    /** {@code noClip}. */
    public boolean field_70145_X;
    /** {@code ticksExisted}. */
    public int field_70173_aa;

    protected Particle107(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    protected Particle107(World world, double x, double y, double z, double mx, double my, double mz) {
        super(world, x, y, z, mx, my, mz);
    }

    /** {@code setPosition(x, y, z)} by 1.7.10's id (1.12's particle has its own). */
    public void func_70107_b(double x, double y, double z) {
        setPosition(x, y, z);
    }

    /** {@code getBrightnessForRender(partialTicks)} by 1.7.10's id: a mod's override has it; 1.12's calls it. */
    public int func_70070_b(float partialTicks) {
        return super.getBrightnessForRender(partialTicks);
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return func_70070_b(partialTicks);
    }

    /** 1.7.10's {@code onUpdate()} (a mod's override has this name). */
    public void portium$particleUpdate() {
        super.onUpdate();
    }

    @Override
    public void onUpdate() {
        this.field_70173_aa++;
        portium$particleUpdate();
    }

    /** {@code renderParticle(tessellator, partialTicks, rotX, rotXZ, rotZ, rotYZ, rotXY)}. */
    public void func_70539_a(Tessellator107 tessellator, float partialTicks, float rotX, float rotXZ, float rotZ, float rotYZ, float rotXY) {}

    /**
     * 1.12's particle manager draws its batch with this particle in it. A 1.7.10 particle with its own drawing writes
     * into the batch through 1.7.10's tessellator (Tessellator107's particle sink); one that draws itself (Thaumcraft's
     * lightning) ends the batch and begins its own, and the batch is begun again after. Without its own drawing, 1.12's
     * billboard (the same fields: icon, scale, colour). 1.12 passes the view's rotations in 1.7.10's order.
     */
    @Override
    public void renderParticle(BufferBuilder buffer, Entity entity, float partialTicks, float a, float b, float c, float d, float e) {
        if (!DRAWS_ITSELF.get(getClass())) {
            super.renderParticle(buffer, entity, partialTicks, a, b, c, d, e);
            return;
        }
        Tessellator107.portium$particles(buffer, getFXLayer() != 3);
        try {
            func_70539_a(Tessellator107.field_78398_a, partialTicks, a, b, c, d, e);
        } catch (RuntimeException | LinkageError failure) {
            if (FAILED.add(getClass())) org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").warn("Drawing the 1.7.10 particle {} failed", getClass().getName(), failure);
        } finally {
            Tessellator107.portium$endParticles();
        }
    }

    private static final java.util.Set<Class<?>> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Whether a particle class has 1.7.10 drawing of its own ({@code renderParticle} declared by the mod). */
    private static final ClassValue<Boolean> DRAWS_ITSELF = new ClassValue<Boolean>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("func_70539_a", Tessellator107.class, float.class, float.class, float.class, float.class, float.class, float.class)
                        .getDeclaringClass() != Particle107.class;
            } catch (NoSuchMethodException ex) {
                return false;
            }
        }
    };

    /** {@code setDead()}. */
    public void func_70106_y() {
        setExpired();
    }

    /** {@code moveEntity(x, y, z)}. */
    public void func_70091_d(double x, double y, double z) {
        move(x, y, z);
    }

    /** {@code setSize(width, height)}. */
    public void func_70105_a(float width, float height) {
        setSize(width, height);
    }

    /** {@code getDistanceSqToEntity(entity)}. */
    public double func_70068_e(Entity entity) {
        double dx = this.posX - entity.posX, dy = this.posY - entity.posY, dz = this.posZ - entity.posZ;
        return dx * dx + dy * dy + dz * dz;
    }

    /** {@code getDistanceToEntity(entity)}. */
    public float func_70032_d(Entity entity) {
        return (float) Math.sqrt(func_70068_e(entity));
    }
}
