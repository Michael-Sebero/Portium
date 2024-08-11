package com.michaelsebero.portium.mixin.entity;

import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Forge 1.16's {@code Entity.remove(keepData)}, which does the removing there ({@code remove()} calls it): a 1.16 entity's
 * own removal ends in it. In 1.12 removal is {@code setDead}, which a 1.16 entity's {@code remove()} override is, so this
 * only marks the entity dead (calling {@code setDead} from here would loop).
 */
@Mixin(Entity.class)
public abstract class MixinEntityRemove116 {

    @Shadow
    public boolean isDead;

    public void remove(boolean keepData) {
        this.isDead = true;
    }

    /** 1.16's {@code Entity.func_241204_bJ_()} (what removing an entity does inside: it is dead). */
    public void func_241204_bJ_() {
        this.isDead = true;
    }

    /** 1.16's {@code entity.entityDropItem(stack)} ({@code func_199701_a_}): an item entity dropped at the entity. */
    public net.minecraft.entity.item.EntityItem func_199701_a_(net.minecraft.item.ItemStack stack) {
        return ((Entity) (Object) this).entityDropItem(stack, 0.0F);
    }
}
