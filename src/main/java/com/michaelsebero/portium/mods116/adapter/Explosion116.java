package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import net.minecraft.entity.Entity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What a 1.16 mod's explosions extend (Ars Nouveau's spell explosion) in place of 1.16's {@code Explosion}: 1.12's, made
 * with 1.16's constructors, whose mode (none, break, destroy) 1.12 has as whether the terrain is damaged, and whose
 * damage source and context 1.16's explosion keeps and 1.12's doesn't.
 */
public class Explosion116 extends Explosion {

    private static final Map<Explosion, Object> CONTEXTS = Collections.synchronizedMap(new WeakHashMap<>());

    @Nullable
    private final DamageSource source116;

    public Explosion116(World world, Entity exploder, double x, double y, double z, float size, List<BlockPos> affected) {
        // 1.12's constructor taking the affected blocks is the client's alone: both sides' one, and the blocks added.
        super(world, exploder, x, y, z, size, false, true);
        getAffectedBlockPositions().addAll(affected);
        this.source116 = null;
    }

    public Explosion116(World world, Entity exploder, double x, double y, double z, float size, boolean fire, Object mode, List<BlockPos> affected) {
        super(world, exploder, x, y, z, size, fire, damages(mode));
        getAffectedBlockPositions().addAll(affected);
        this.source116 = null;
    }

    public Explosion116(World world, Entity exploder, double x, double y, double z, float size, boolean fire, Object mode) {
        super(world, exploder, x, y, z, size, fire, damages(mode));
        this.source116 = null;
    }

    public Explosion116(World world, Entity exploder, @Nullable DamageSource source, @Nullable Object context, double x, double y, double z, float size,
                        boolean fire, Object mode) {
        super(world, exploder, x, y, z, size, fire, damages(mode));
        this.source116 = source;
        if (context != null) CONTEXTS.put(this, context);
    }

    private static boolean damages(Object mode) {
        return !"NONE".equals(String.valueOf(mode));
    }

    /** The context the explosion was made with, if any (1.16's {@code field_234893_k_}). */
    @Nullable
    public static Object contextOf(Explosion explosion) {
        return CONTEXTS.get(explosion);
    }

    /** 1.16's {@code getDamageSource()}. */
    @Srg("func_199591_b")
    public DamageSource getDamageSource116() {
        return this.source116 != null ? this.source116 : DamageSource.causeExplosionDamage(this);
    }

    /** 1.16's static {@code getExposure(vec, entity)}: how much of the entity is in the open from the point. */
    @Srg("func_222259_a")
    public static float getExposure116(Vec3d from, Entity entity) {
        return entity.world.getBlockDensity(from, entity.getEntityBoundingBox());
    }
}
