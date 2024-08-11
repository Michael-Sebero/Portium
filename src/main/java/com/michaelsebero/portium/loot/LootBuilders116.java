package com.michaelsebero.portium.loot;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.16's loot context builder on 1.12's: 1.12's takes a few fixed things (the looted entity, the player, the damage),
 * 1.16's any parameter by name (the block entity, the tool, the block's state). Those are kept beside the 1.12
 * builder, and beside the context it builds, where 1.16 code reads them back ({@link ModernLootTypes#parameter}).
 */
public final class LootBuilders116 {

    private LootBuilders116() {}

    private static final Map<Object, Map<String, Object>> BUILDERS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Map<String, Object>> CONTEXTS = Collections.synchronizedMap(new WeakHashMap<>());

    private static Map<String, Object> of(Object builder) {
        return BUILDERS.computeIfAbsent(builder, key -> new HashMap<>());
    }

    /** A 1.16 loot parameter's name (its id's path: {@code block_entity}, {@code tool}). */
    public static String name(Object parameter) {
        for (Class<?> c = parameter.getClass(); c != null; c = c.getSuperclass()) {
            for (java.lang.reflect.Field field : c.getDeclaredFields()) {
                if (field.getType() == ResourceLocation.class && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    try {
                        field.setAccessible(true);
                        return ((ResourceLocation) field.get(parameter)).getPath();
                    } catch (IllegalAccessException e) {
                        break;
                    }
                }
            }
        }
        return String.valueOf(parameter);
    }

    /** A parameter 1.16 code put on the builder by name (Portium's block drops put the block's own). */
    public static LootContext.Builder put(LootContext.Builder builder, String name, @Nullable Object value) {
        if (value != null) of(builder).put(name, value);
        return builder;
    }

    // 1.16's builder methods (the translator points calls here).

    public static LootContext.Builder with(LootContext.Builder builder, Object parameter, @Nullable Object value) {
        return put(builder, name(parameter), value);
    }

    @Nullable
    public static Object get(LootContext.Builder builder, Object parameter) {
        Map<String, Object> params = BUILDERS.get(builder);
        return params == null ? null : params.get(name(parameter));
    }

    /** A parameter put on the builder, by its name ({@code origin}, {@code tool}). */
    @Nullable
    public static Object param(LootContext.Builder builder, String name) {
        Map<String, Object> params = BUILDERS.get(builder);
        return params == null ? null : params.get(name);
    }

    public static WorldServer world(LootContext.Builder builder) {
        Map<String, Object> params = BUILDERS.get(builder);
        if (params != null && params.get("world") instanceof WorldServer) return (WorldServer) params.get("world");
        for (java.lang.reflect.Field field : LootContext.Builder.class.getDeclaredFields()) {
            if (field.getType() == WorldServer.class) {
                try {
                    field.setAccessible(true);
                    return (WorldServer) field.get(builder);
                } catch (IllegalAccessException e) {
                    break;
                }
            }
        }
        throw new IllegalStateException("A loot builder without its world");
    }

    public static LootContext.Builder random(LootContext.Builder builder, java.util.Random random) {
        return put(builder, "random", random);
    }

    public static LootContext.Builder seed(LootContext.Builder builder, long seed) {
        return seed == 0L ? builder : put(builder, "random", new java.util.Random(seed));
    }

    public static LootContext.Builder seed(LootContext.Builder builder, long seed, java.util.Random random) {
        return put(builder, "random", seed == 0L ? random : new java.util.Random(seed));
    }

    public static LootContext.Builder dynamicDrop(LootContext.Builder builder, Object name, Object provider) {
        return builder;
    }

    /** 1.16's {@code build(parameterSet)}: 1.12's context, with what 1.12's builder takes, and the rest remembered. */
    public static LootContext build(LootContext.Builder builder, Object parameterSet) {
        Map<String, Object> params = BUILDERS.get(builder);
        if (params != null) {
            if (params.get("this_entity") instanceof Entity) builder.withLootedEntity((Entity) params.get("this_entity"));
            if (params.get("last_damage_player") instanceof EntityPlayer) builder.withPlayer((EntityPlayer) params.get("last_damage_player"));
            if (params.get("damage_source") instanceof DamageSource) builder.withDamageSource((DamageSource) params.get("damage_source"));
        }
        LootContext context = builder.build();
        if (params != null) CONTEXTS.put(context, new HashMap<>(params));
        return context;
    }

    /** A parameter remembered for a context 1.16's builder built, or null. */
    @Nullable
    static Object contextParameter(Object context, String name) {
        Map<String, Object> params = CONTEXTS.get(context);
        return params == null ? null : params.get(name);
    }
}
