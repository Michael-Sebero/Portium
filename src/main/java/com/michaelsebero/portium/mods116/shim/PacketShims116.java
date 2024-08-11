package com.michaelsebero.portium.mods116.shim;

import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;
import net.minecraftforge.registries.RegistryManager;

/**
 * Forge 1.16's registry entries in packets ({@code PacketBuffer.writeRegistryId} and the like). Forge writes numeric
 * ids; Portium writes names (both sides are the same game, so only the pairing matters).
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class PacketShims116 {

    private PacketShims116() {}

    /**
     * 1.16's {@code new SChangeGameStatePacket(state, value)}: 1.12's, by the state's number (the same numbers; 1.16's
     * state class is its own here).
     */
    public static net.minecraft.network.play.server.SPacketChangeGameState gameState(Object state, float value) {
        int id;
        try {
            java.lang.reflect.Field field = state.getClass().getDeclaredField("field_241778_b_");
            field.setAccessible(true);
            id = field.getInt(state);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Can't read 1.16's game state " + state, e);
        }
        return new net.minecraft.network.play.server.SPacketChangeGameState(id, value);
    }

    public static void writeRegistryId(PacketBuffer buffer, IForgeRegistryEntry entry) {
        IForgeRegistry registry = RegistryManager.ACTIVE.getRegistry(entry.getRegistryType());
        buffer.writeResourceLocation(RegistryManager.ACTIVE.getName(registry));
        buffer.writeResourceLocation(entry.getRegistryName());
    }

    public static IForgeRegistryEntry readRegistryId(PacketBuffer buffer) {
        IForgeRegistry registry = RegistryManager.ACTIVE.getRegistry(buffer.readResourceLocation());
        return registry.getValue(buffer.readResourceLocation());
    }

    public static IForgeRegistryEntry readRegistryIdSafe(PacketBuffer buffer, Class type) {
        IForgeRegistryEntry entry = readRegistryId(buffer);
        if (!type.isInstance(entry)) throw new IllegalArgumentException("Registry entry " + entry + " isn't a " + type.getName());
        return entry;
    }

    public static void writeRegistryIdUnsafe(PacketBuffer buffer, IForgeRegistry registry, IForgeRegistryEntry entry) {
        buffer.writeResourceLocation(entry.getRegistryName());
    }

    public static void writeRegistryIdUnsafe(PacketBuffer buffer, IForgeRegistry registry, ResourceLocation name) {
        buffer.writeResourceLocation(name);
    }

    public static IForgeRegistryEntry readRegistryIdUnsafe(PacketBuffer buffer, IForgeRegistry registry) {
        return registry.getValue(buffer.readResourceLocation());
    }
}
