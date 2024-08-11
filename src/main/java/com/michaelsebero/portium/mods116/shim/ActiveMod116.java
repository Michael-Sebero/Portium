package com.michaelsebero.portium.mods116.shim;

import net.minecraftforge.fml.common.DummyModContainer;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.ModMetadata;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The mod a 1.16 mod's registrations are made for. Forge names an entry given without a namespace
 * ({@code setRegistryName("glow")}) after the active mod, which while a 1.16 mod's event is posted is Portium (the 1.12 mod
 * running the stage); the mod's own is made active for the event, a container of nothing but its id.
 */
public final class ActiveMod116 {

    private static final Map<String, ModContainer> CONTAINERS = new ConcurrentHashMap<>();

    private ActiveMod116() {}

    /** Makes the mod active; returns what was active, for {@link #leave}. */
    @Nullable
    public static Object enter(String modId) {
        Loader loader = Loader.instance();
        ModContainer previous = loader.activeModContainer();
        loader.setActiveModContainer(CONTAINERS.computeIfAbsent(modId, id -> {
            ModMetadata metadata = new ModMetadata();
            metadata.modId = id;
            metadata.name = id;
            return new DummyModContainer(metadata);
        }));
        return previous;
    }

    public static void leave(@Nullable Object previous) {
        Loader.instance().setActiveModContainer((ModContainer) previous);
    }
}
