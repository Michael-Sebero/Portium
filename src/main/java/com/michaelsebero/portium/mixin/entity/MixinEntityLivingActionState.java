package com.michaelsebero.portium.mixin.entity;

import com.michaelsebero.portium.mods107.api.ActionState107;
import com.michaelsebero.portium.mods107.api.LegacyCreature107;
import com.michaelsebero.portium.mods107.shim.LegacyAI107;
import net.minecraft.entity.EntityLiving;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs a 1.7.10 mob's {@code updateEntityActionState} override after 1.12's (which is final, so the override can't be one); for a
 * creature without one, 1.7.10's old AI (find a target, attack it, path to it, wander), which 1.12 doesn't have.
 */
@Mixin(EntityLiving.class)
public abstract class MixinEntityLivingActionState {

    @Inject(method = "updateEntityActionState", at = @At("TAIL"))
    private void portium$legacyActionState(CallbackInfo ci) {
        Object self = this;
        if (!(self instanceof ActionState107) && !(self instanceof LegacyCreature107)) return;
        // 1.7.10 ran it only for mobs without AI (isAIEnabled false); an AI mob's (a golem's) is old code that 1.7.10 never ran.
        if (self instanceof ActionState107) {
            if (!LegacyAI107.aiEnabled((EntityLiving) self)) ((ActionState107) self).portium$actionState();
        } else if (LegacyAI107.oldAi((EntityLiving) self)) {
            ((LegacyCreature107) self).portium$legacyAI();
        }
    }
}
