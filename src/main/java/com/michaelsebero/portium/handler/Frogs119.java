package com.michaelsebero.portium.handler;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.entity.passive.EntityFrog;
import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 1.19's loot for what frogs eat: a small magma cube gives the froglight of the frog's variant (temperate ochre, warm
 * pearlescent, cold verdant) instead of its own drops; a small slime gives exactly one slime ball.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class Frogs119 {

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getSource().getTrueSource() instanceof EntityFrog) || !(event.getEntityLiving() instanceof EntitySlime)) return;
        EntitySlime slime = (EntitySlime) event.getEntityLiving();
        EntityFrog frog = (EntityFrog) event.getSource().getTrueSource();
        ItemStack drop;
        if (slime instanceof EntityMagmaCube) {
            Block light = PortiumBlocks.WOODS_120.get(froglight(frog.getVariant()) + "_froglight");
            if (light == null) return;
            drop = new ItemStack(light);
        } else if (slime.getSlimeSize() == 1) {
            drop = new ItemStack(Items.SLIME_BALL);
        } else {
            return;
        }
        event.getDrops().clear();
        event.getDrops().add(new EntityItem(slime.world, slime.posX, slime.posY, slime.posZ, drop));
    }

    static String froglight(EntityFrog.Variant variant) {
        switch (variant) {
            case WARM: return "pearlescent";
            case COLD: return "verdant";
            default: return "ochre";
        }
    }

    private Frogs119() {}
}
