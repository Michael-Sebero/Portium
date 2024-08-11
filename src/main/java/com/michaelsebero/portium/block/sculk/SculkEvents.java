package com.michaelsebero.portium.block.sculk;

import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * The sculk catalyst's listener (1.19's ENTITY_DIE game event): the experience a dying mob would drop within 8 blocks
 * of a catalyst goes to the nearest one instead. 1.12 drops experience 20 ticks after death, so the bloom comes then.
 */
@Mod.EventBusSubscriber
public final class SculkEvents {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (event.isCanceled() || entity.world.isRemote || event.getDroppedExperience() <= 0) return;
        TileEntitySculkCatalyst catalyst = TileEntitySculkCatalyst.nearest(entity.world, entity.posX, entity.posY, entity.posZ);
        if (catalyst == null) return;
        catalyst.consume(entity, event.getDroppedExperience());
        if (event.getAttackingPlayer() instanceof net.minecraft.entity.player.EntityPlayerMP) {
            com.michaelsebero.portium.advancements.Triggers120.KILL_MOB_NEAR_SCULK_CATALYST.fire(new com.michaelsebero.portium.advancements.Triggers120.Event(
                    (net.minecraft.entity.player.EntityPlayerMP) event.getAttackingPlayer()).entity(entity));
        }
        event.setDroppedExperience(0);
    }

    private SculkEvents() {}
}
