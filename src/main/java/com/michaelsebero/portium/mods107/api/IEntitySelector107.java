package com.michaelsebero.portium.mods107.api;

import com.google.common.base.Predicate;
import net.minecraft.entity.Entity;

/** 1.7.10's {@code IEntitySelector}: 1.12 takes a predicate of entities, which this is. */
public interface IEntitySelector107 extends Predicate<Entity> {

    /** {@code isEntityApplicable(entity)}. */
    boolean func_82704_a(Entity entity);

    @Override
    default boolean apply(Entity entity) {
        return func_82704_a(entity);
    }
}
