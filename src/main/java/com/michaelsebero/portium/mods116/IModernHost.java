package com.michaelsebero.portium.mods116;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * What 1.12 code asks of Forge 1.13.2's side. Implemented by Portium's glue ({@code modern.host}), which is loaded by
 * the 1.13 mods' class loader; arguments are Minecraft or Portium types both sides share.
 */
public interface IModernHost {

    /** Reads the 1.13 mods in these jars and constructs them. Returns their ids. */
    List<String> construct(List<File> jars);

    /** The loaded mods for 1.12's mod list: id, name, version, description, authors and url, by those keys. */
    List<Map<String, String>> describeMods();

    /** Forge 1.13's registry creation stage. */
    void createRegistries();

    /**
     * Forge 1.13's registry event for one of 1.12's registries, as 1.12 fires its own; then fills 1.13 mods' object
     * holders from it.
     */
    void register(ResourceLocation name, IForgeRegistry<?> registry);

    /** Common, then client or server setup. */
    void setup();

    /** Mods send, then process, their inter-mod messages. */
    void interModComms();

    void complete();

    /** Loads the mods' server configs from the server's world. */
    void serverAboutToStart(MinecraftServer server);

    /** Whether a data pack recipe's Forge 1.13 conditions hold, by Forge 1.13's and mods' condition serializers. */
    boolean conditionsMet(com.google.gson.JsonObject recipe);

    /** A server is starting: 1.13 mods register their commands. */
    void serverStarting(net.minecraft.server.MinecraftServer server);

    void serverStarted(net.minecraft.server.MinecraftServer server);

    void serverStopping(net.minecraft.server.MinecraftServer server);

    void serverStopped(net.minecraft.server.MinecraftServer server);

    /** Hands one of Forge 1.12's events to every 1.16 mod's own event bus (events 1.16 posts there, such as model baking). */
    void postToMods(Object event);

    /** Tick kinds for {@link #tick}: Forge's client, server, world, player and render ticks. */
    int TICK_CLIENT = 0, TICK_SERVER = 1, TICK_WORLD = 2, TICK_PLAYER = 3, TICK_RENDER = 4;

    /**
     * One of Forge 1.12's tick events as Forge 1.16's of that kind, on the main bus (1.16 moved them to another
     * class, which nothing else posts): Create's client tick turns its animations and asks for Ponder's W key.
     *
     * @param subject the world of a world tick, the player of a player tick; else null
     */
    void tick(int kind, boolean start, @javax.annotation.Nullable Object subject, float partialTicks);

    /**
     * Posts one of Forge 1.16's events that Forge 1.12 has under another class or not at all (see the glue's
     * {@code EventGlue} for the names and arguments).
     *
     * @return TRUE if a cancellable event was cancelled, a changed value for events that carry one, else null
     */
    @javax.annotation.Nullable
    Object postEvent(String name, Object... arguments);

    /** The data packs were loaded again: recipes and the like are read anew. */
    void dataReloaded();

    /**
     * World rendering hooks 1.16's render libraries (Flywheel) add to 1.16's world renderer with mixins, which can't
     * reach 1.12's: the frame begins, a block layer has been drawn (1.12's layer by ordinal, the camera's position),
     * the renderers are reloaded. Client only.
     */
    void beginFrame();

    /** Light changed in these chunk sections of the client world (packed by {@link Mods116#section}) since the last frame. */
    default void lightChanged(java.util.Collection<Long> sections) {}

    void renderLayer(int layer, double cameraX, double cameraY, double cameraZ);

    void reloadRenderers();

    /**
     * World generation for 1.16 mods: the features they add to a biome (through Forge 1.16's biome loading), placed
     * in a chunk 1.12 populates (the biome by 1.12's registry name). Asked of the biomes again after {@link #resetFeatures}.
     */
    void generateFeatures(Object world, String biome, int chunkX, int chunkZ, long seed);

    void resetFeatures();
}
