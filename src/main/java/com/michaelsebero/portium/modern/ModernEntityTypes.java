package com.michaelsebero.portium.modern;

import com.michaelsebero.portium.modern.mc.entity.EntityType;
import com.michaelsebero.portium.modern.mc.util.registry.IRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;
import net.minecraftforge.registries.IForgeRegistryInternal;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.13's entity types ({@code minecraft:entitytypes}, so 1.13 mods' registry events for them fire with the rest).
 * Each type registered is registered with Forge 1.12's entities too: its class, factory and tracking settings, under
 * its name, so 1.12 spawns, saves, tracks and sends it.
 */
public final class ModernEntityTypes {

    private static final Logger LOGGER = LogManager.getLogger("Portium/1.13.2");
    public static final ResourceLocation NAME = new ResourceLocation("minecraft", "entitytypes");
    private static final Map<Class<?>, EntityType<?>> BY_CLASS = new ConcurrentHashMap<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void create() {
        if (RegistryManager.ACTIVE.getRegistry(NAME) != null) return;
        RegistryBuilder builder = new RegistryBuilder().setName(NAME).setType(EntityType.class).setMaxID(Short.MAX_VALUE).disableSaving();
        builder.add(new IForgeRegistry.AddCallback() {
            @Override
            public void onAdd(IForgeRegistryInternal owner, RegistryManager stage, int id, IForgeRegistryEntry entry, IForgeRegistryEntry old) {
                if (stage == RegistryManager.ACTIVE) added((EntityType<?>) entry);
            }
        });
        builder.create();
    }

    /** For {@code EntityType.register}: into Portium's registry, which registers it with 1.12. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register(EntityType<?> type) {
        IForgeRegistry registry = RegistryManager.ACTIVE.getRegistry(NAME);
        if (registry instanceof net.minecraftforge.registries.ForgeRegistry && ((net.minecraftforge.registries.ForgeRegistry) registry).isLocked()) {
            // Made after the registries froze: 1.16's vanilla types (EntityType.FOX...) are made when 1.16 code first
            // touches them, which may be late (Ars Nouveau's berry bush asks on an entity's collision). Known for
            // lookups, as a 1.12 entity of that name already is; not registered (that throws once frozen).
            late(type);
            return;
        }
        if (registry != null && !registry.containsKey(type.getRegistryName())) {
            registry.register(type);
        } else if (registry == null) {
            added(type);
        }
    }

    private static synchronized void late(EntityType<?> type) {
        ResourceLocation name = type.getRegistryName();
        Class<? extends Entity> entityClass = type.getEntityClass();
        if (name == null) return;
        if (!IRegistry.ENTITY_TYPE.containsKey(name)) IRegistry.ENTITY_TYPE.put(name, type);
        if (entityClass != null) BY_CLASS.putIfAbsent(entityClass, type);
    }

    private static synchronized void added(EntityType<?> type) {
        ResourceLocation name = type.getRegistryName();
        Class<? extends Entity> entityClass = type.getEntityClass();
        if (name == null || entityClass == null) return;
        IRegistry.ENTITY_TYPE.put(name, type);
        BY_CLASS.put(entityClass, type);
        if (ForgeRegistries.ENTITIES.containsKey(name)) return;
        int networkId = com.michaelsebero.portium.init.PortiumEntities.nextModernNetworkId();
        EntityEntry entry = EntityEntryBuilder.create().entity(entityClass).id(name, networkId).name(name.getNamespace() + "." + name.getPath())
                .tracker(type.getTrackingRange(), type.getUpdateFrequency(), type.shouldSendVelocityUpdates()).factory(type::create).build();
        try {
            ForgeRegistries.ENTITIES.register(entry);
        } catch (RuntimeException e) {
            LOGGER.error("Couldn't register entity type {} with 1.12", name, e);
        }
    }

    /** 1.13's {@code entity.getType()}: the type registered for its class, or a vanilla type by its 1.12 name. */
    @Nullable
    public static EntityType<?> typeOf(Entity entity) {
        EntityType<?> type = BY_CLASS.get(entity.getClass());
        if (type != null) return type;
        // Players and lightning aren't in 1.12's entity list; 1.13+ code compares every joining entity's type (Wither
        // Storm's goal injection), so they answer with their 1.13 types rather than null.
        if (entity instanceof net.minecraft.entity.player.EntityPlayer) return EntityType.getById("minecraft:player");
        if (entity instanceof net.minecraft.entity.effect.EntityLightningBolt) return EntityType.getById("minecraft:lightning_bolt");
        ResourceLocation id = net.minecraft.entity.EntityList.getKey(entity);
        if (id != null) {
            if (!"minecraft".equals(id.getNamespace())) {
                EntityType<?> own = EntityType.getById(id.toString());
                if (own != null) return own;
            }
            EntityType<?> vanilla = EntityType.getById("minecraft:" + id.getPath());
            if (vanilla != null) return vanilla;
        }
        // Every entity has a type in 1.13+, and mods' handlers for every joining entity compare it (Wither Storm's, with
        // Thaumcraft's or Witchery's mobs about): a 1.12 or 1.7.10 mod's entity gets a type of its own, made once per
        // class under the entity's own name (not registered: 1.13+ code can't make one from it).
        return STAND_INS.computeIfAbsent(entity.getClass(), entityClass -> {
            @SuppressWarnings("unchecked")
            EntityType<Entity> standIn = new EntityType<Entity>((Class<? extends Entity>) entityClass, null, true, false, null);
            String path = entityClass.getSimpleName().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
            standIn.setRegistryName(id != null ? id : new ResourceLocation("portium", "unregistered/" + path));
            return standIn;
        });
    }

    private static final java.util.Map<Class<?>, EntityType<?>> STAND_INS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Whether a type is a stand-in for a non-1.13+ entity's (its size and classification are the entity's own, not the type's). */
    public static boolean isStandIn(@Nullable EntityType<?> type) {
        return type != null && STAND_INS.get(type.knownEntityClass()) == type;
    }

    private ModernEntityTypes() {}
}
