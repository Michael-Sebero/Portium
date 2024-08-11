package com.michaelsebero.portium.mods116.host;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Keyable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;

import java.lang.invoke.CallSite;
import java.lang.invoke.ConstantCallSite;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.stream.Stream;

/**
 * 1.16's registries are codecs of what they hold, by name. Portium's registries (its stand-in, which 1.16's registry
 * classes become) can't be: DataFixerUpper 4 is the mods' library, not 1.12's. The translator turns a codec method
 * called on a registry into an {@code invokedynamic} bootstrapped here, which calls it on a codec made for that
 * registry as 1.16 makes its own.
 */
public final class RegistryGlue {

    private static final Map<Object, Codec<Object>> CODECS = Collections.synchronizedMap(new WeakHashMap<>());

    /** Bootstraps {@code registry.name(arguments)}, a method of {@code Codec} (or {@code Keyable}), on the registry's codec. */
    public static CallSite codecCall(MethodHandles.Lookup lookup, String name, MethodType type) throws ReflectiveOperationException {
        MethodType call = type.dropParameterTypes(0, 1);
        MethodHandle target;
        MethodHandle convert;
        try {
            target = MethodHandles.publicLookup().findVirtual(Codec.class, name, call);
            convert = MethodHandles.lookup().findStatic(RegistryGlue.class, "codec", MethodType.methodType(Codec.class, Object.class));
        } catch (NoSuchMethodException e) {
            target = MethodHandles.publicLookup().findVirtual(Keyable.class, name, call);
            convert = MethodHandles.lookup().findStatic(RegistryGlue.class, "keyable", MethodType.methodType(Keyable.class, Object.class));
        }
        return new ConstantCallSite(MethodHandles.filterArguments(target, 0, convert).asType(type));
    }

    /** The registry's codec: its values by registry name. */
    @SuppressWarnings("unchecked")
    public static Codec<Object> codec(Object registry) {
        return CODECS.computeIfAbsent(registry, key -> make((Registry<Object>) key));
    }

    private static Codec<Object> make(Registry<Object> registry) {
        Codec<ResourceLocation> names = Codec.STRING.comapFlatMap(RegistryGlue::location, ResourceLocation::toString);
        return names.flatXmap(name -> {
            Optional<Object> value = registry.func_241873_b(name);
            return value.map(DataResult::success).orElseGet(() -> DataResult.error("Unknown registry key: " + name));
        }, value -> {
            ResourceLocation key = registry.func_177774_c(value);
            return key == null ? DataResult.error("Unknown registry element " + value) : DataResult.success(key);
        });
    }

    private static DataResult<ResourceLocation> location(String text) {
        try {
            return DataResult.success(new ResourceLocation(text));
        } catch (RuntimeException e) {
            return DataResult.error("Not a valid resource location: " + text + " " + e.getMessage());
        }
    }

    /** The registry's names, as {@code Keyable}. */
    @SuppressWarnings("unchecked")
    public static Keyable keyable(Object registry) {
        Registry<Object> values = (Registry<Object>) registry;
        return new Keyable() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return values.func_148742_b().stream().map(name -> ops.createString(name.toString()));
            }
        };
    }

    /**
     * Forge 1.16's {@code entry.setRegistryName("name")}: a name without a namespace takes the id of the mod being
     * loaded (Forge 1.12's own would ask its loader, which knows 1.16 mods only as Portium).
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static net.minecraftforge.registries.IForgeRegistryEntry setRegistryName(net.minecraftforge.registries.ForgeRegistryEntry entry, String name) {
        if (name.indexOf(':') >= 0) return (net.minecraftforge.registries.IForgeRegistryEntry) entry.setRegistryName(new ResourceLocation(name));
        String namespace = net.minecraftforge.fml.ModLoadingContext.get().getActiveNamespace();
        return (net.minecraftforge.registries.IForgeRegistryEntry) entry.setRegistryName(new ResourceLocation(namespace, name));
    }

    /**
     * Forge 1.16's private {@code GameData.makeRegistry(key, type, defaultKey)}, which mods reach by reflection (Botania's
     * brew registry; see ReflectShims116): a builder for a registry of that name, type and default.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static net.minecraftforge.registries.RegistryBuilder makeRegistry(net.minecraft.util.RegistryKey key, Class type, String defaultKey) {
        return new net.minecraftforge.registries.RegistryBuilder().setName(key.func_240901_a_()).setType(type).setMaxID(Integer.MAX_VALUE - 1)
                .setDefaultKey(new ResourceLocation(defaultKey));
    }

    /** Forge 1.16's {@code GameData.getWrapper(key, lifecycle, defaultKey)}: the Forge registry of that name as vanilla's. */
    @SuppressWarnings("rawtypes")
    public static net.minecraft.util.registry.DefaultedRegistry getWrapper(net.minecraft.util.RegistryKey key, com.mojang.serialization.Lifecycle lifecycle, String defaultKey) {
        return (net.minecraft.util.registry.DefaultedRegistry) (Object) com.michaelsebero.portium.mods116.shim.RegistryShims116.forgeView(
                key.func_240901_a_(), new ResourceLocation(defaultKey));
    }

    private RegistryGlue() {}

    /** 1.16.2's {@code registry.func_239659_c_()} (its entries, each by a registry key): keys made here from the names. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static java.util.Set<Map.Entry<net.minecraft.util.RegistryKey<Object>, Object>> entrySet(Object registry) {
        com.michaelsebero.portium.modern.mc.util.registry.IRegistry<Object> own = (com.michaelsebero.portium.modern.mc.util.registry.IRegistry<Object>) registry;
        ResourceLocation name = com.michaelsebero.portium.modern.mc.util.registry.IRegistry.REGISTRY.getKey(own);
        net.minecraft.util.RegistryKey root = net.minecraft.util.RegistryKey.func_240904_a_(name == null ? new ResourceLocation("portium", "registry") : name);
        java.util.Map<net.minecraft.util.RegistryKey<Object>, Object> entries = new java.util.LinkedHashMap<>();
        for (ResourceLocation key : own.keySet()) {
            Object value = own.getNullable(key);
            if (value != null) entries.put(net.minecraft.util.RegistryKey.func_240903_a_(root, key), value);
        }
        return entries.entrySet();
    }

    /** {@code registry.getValueForKey(key)} ({@code func_230516_a_}): the value under the key's name, or null. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object valueForKey(Object registry, net.minecraft.util.RegistryKey key) {
        return key == null ? null : ((com.michaelsebero.portium.modern.mc.util.registry.IRegistry) registry).getNullable(key.func_240901_a_());
    }
}
