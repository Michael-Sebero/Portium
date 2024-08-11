package com.michaelsebero.portium.world.spawn;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.entity.passive.EntityGlowSquid;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 1.18's underground water creatures (glow squids) share 1.12's water creature group, so a pack chosen in shallow water
 * would mostly pick glow squids that can't spawn there, crowding out squids and fish. Here they are only offered at
 * least 33 blocks below sea level, and only they are offered there, as 1.18's separate group gives. Axolotls (1.18's
 * own underground group, in lush caves) stay offered there too.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class UndergroundWaterSpawns {

    /** One entry, shared: 1.12 checks its pick is still in a list it asks for again, by identity. */
    public static final Biome.SpawnListEntry GLOW_SQUID = new Biome.SpawnListEntry(EntityGlowSquid.class, 10, 4, 6);

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPotentialSpawns(WorldEvent.PotentialSpawns event) {
        if (event.getType() != EnumCreatureType.WATER_CREATURE) return;
        World world = event.getWorld();
        if (world.isRemote || !event.getList().contains(GLOW_SQUID)) return;
        if (event.getPos().getY() <= world.getSeaLevel() - 33) event.getList().removeIf(entry -> entry != GLOW_SQUID && entry.entityClass != com.michaelsebero.portium.entity.passive.EntityAxolotl.class);
        else event.getList().remove(GLOW_SQUID);
    }

    private UndergroundWaterSpawns() {}
}
