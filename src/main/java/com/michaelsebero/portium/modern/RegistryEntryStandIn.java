package com.michaelsebero.portium.modern;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistryEntry;
import net.minecraftforge.registries.IRegistryDelegate;

import javax.annotation.Nullable;

/**
 * What Portium's stand-ins for classes newer Forges register extend (fluids, particle types, stat types): a Forge
 * registry entry, with the methods Forge's {@code ForgeRegistryEntry} gives them and the same erased descriptors.
 * Both Forges have {@code IForgeRegistryEntry}, so the 1.13 glue compiles against this as well.
 */
public abstract class RegistryEntryStandIn<T extends IForgeRegistryEntry<T>> implements IForgeRegistryEntry<T> {

    public final IRegistryDelegate<T> delegate = new Delegate();
    @Nullable
    private ResourceLocation registryName;

    @SuppressWarnings("unchecked")
    public final T setRegistryName(ResourceLocation name) {
        if (this.registryName != null) {
            throw new IllegalStateException("Attempted to set registry name with existing registry name! New: " + name + " Old: " + this.registryName);
        }
        this.registryName = name;
        return (T) this;
    }

    public final T setRegistryName(String name) {
        if (name.indexOf(':') >= 0) return setRegistryName(new ResourceLocation(name));
        return setRegistryName(new ResourceLocation(activeNamespace(), name));
    }

    /**
     * The namespace a name without one takes, as Forge gives it: the mod being loaded (a 1.16 mod while its events are posted, see
     * ActiveMod116), else Minecraft's (Portium's own entries, and anything made outside a mod's loading).
     */
    private static String activeNamespace() {
        net.minecraftforge.fml.common.ModContainer active = net.minecraftforge.fml.common.Loader.instance().activeModContainer();
        if (active == null) return "minecraft";
        String id = active.getModId().toLowerCase(java.util.Locale.ROOT);
        return id.equals("portium") || id.equals("fml") || id.equals("forge") ? "minecraft" : id;
    }

    public final T setRegistryName(String modId, String name) {
        return setRegistryName(new ResourceLocation(modId, name));
    }

    @Nullable
    public final ResourceLocation getRegistryName() {
        return this.registryName;
    }

    private final class Delegate implements IRegistryDelegate<T> {

        @Override
        @SuppressWarnings("unchecked")
        public T get() {
            return (T) RegistryEntryStandIn.this;
        }

        @Override
        public ResourceLocation name() {
            return RegistryEntryStandIn.this.registryName;
        }

        @Override
        public Class<T> type() {
            return getRegistryType();
        }
    }
}
