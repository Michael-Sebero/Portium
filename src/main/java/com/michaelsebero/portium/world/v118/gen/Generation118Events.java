package com.michaelsebero.portium.world.v118.gen;

import com.michaelsebero.portium.network.Generation118Message;
import com.michaelsebero.portium.network.PortiumNetwork;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.DimensionType;
import com.michaelsebero.portium.init.PortiumBiomes;
import com.michaelsebero.portium.world.biome.Biome118;
import com.michaelsebero.portium.world.v118.biome.BiomeProvider118;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.OreGenEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

/**
 * Worlds of 1.18.2 generation: 1.12's ores give way to 1.18's (Ores118 places them), and clients are told which
 * Overworld they are in, for the horizon, clouds, rain and snow that go with its heights.
 */
public final class Generation118Events {

    /** On a client: whether the server's Overworld is of 1.18.2 generation (from {@link Generation118Message}). */
    public static volatile boolean clientOverworld118;

    public static void register() {
        MinecraftForge.ORE_GEN_BUS.register(Generation118Events.class);
        MinecraftForge.EVENT_BUS.register(Generation118Events.class);
        Structures118.register();
    }

    public static boolean is118Generator(World world) {
        return world instanceof WorldServer && ((ChunkProviderServer) world.getChunkProvider()).chunkGenerator instanceof ChunkGenerator118;
    }

    /** A world of 1.18.2 generation, on the server or (as the server said) on a client. */
    public static boolean is118(World world) {
        if (!world.isRemote) return is118Generator(world);
        return clientOverworld118 && world.provider.getDimensionType() == DimensionType.OVERWORLD;
    }

    @SubscribeEvent
    public static void onOre(OreGenEvent.GenerateMinable event) {
        if (is118Generator(event.getWorld())) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            WorldServer overworld = DimensionManager.getWorld(0);
            PortiumNetwork.CHANNEL.sendTo(new Generation118Message(overworld != null && is118Generator(overworld)), (EntityPlayerMP) event.player);
        }
    }

    /**
     * Spawns below the ground of a 1.18.2 Overworld come from 1.18's biome there, in three dimensions, as in 1.18:
     * lush caves (axolotls in their pools) and dripstone caves, which 1.12's column biome never is.
     */
    @SubscribeEvent
    public static void onPotentialSpawns(WorldEvent.PotentialSpawns event) {
        World world = event.getWorld();
        if (!is118Generator(world) || !(world.provider.getBiomeProvider() instanceof BiomeProvider118)) return;
        BlockPos pos = event.getPos();
        if (pos.getY() >= world.getHeight(pos.getX(), pos.getZ()) - 8) return;
        String id = ((BiomeProvider118) world.provider.getBiomeProvider()).cellId(pos.getX() >> 2, (pos.getY() - ChunkGenerator118.OFFSET) >> 2, pos.getZ() >> 2);
        Biome118.Kind kind = "lush_caves".equals(id) ? Biome118.Kind.LUSH_CAVES : "dripstone_caves".equals(id) ? Biome118.Kind.DRIPSTONE_CAVES
                : "deep_dark".equals(id) ? Biome118.Kind.DEEP_DARK : null;
        Biome biome = kind == null ? null : PortiumBiomes.BIOMES_118.get(kind);
        if (biome == null) return;
        event.getList().clear();
        event.getList().addAll(biome.getSpawnableList(event.getType()));
    }

    /** A new connection forgets the last server's answer (a server without Portium sends none). */
    @SubscribeEvent
    public static void onConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        clientOverworld118 = false;
    }

    private Generation118Events() {}
}
