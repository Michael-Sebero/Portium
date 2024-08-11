package com.michaelsebero.portium.mods116.host;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;

import java.util.function.BiFunction;

/** 1.16's entity type building, onto Portium's entity types. The translator points the calls here. */
public final class EntityGlue {

    /** {@code EntityType.Builder.create(factory, classification)}: 1.16's factory takes the type it makes for. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static EntityType.Builder create(EntityType.IFactory factory, EntityClassification classification) {
        BiFunction<Object, Object, Object> made = (type, world) -> factory.create((EntityType) type, (World) world);
        return (EntityType.Builder) com.michaelsebero.portium.mods116.shim.EntityShims116.builder(made, classification);
    }

    /** {@code entity.getPose()}: 1.16's pose for 1.12's state (1.12's entities have no pose data). */
    public static net.minecraft.entity.Pose pose(Object entity) {
        net.minecraft.entity.Pose set = POSES.get(entity);
        if (set != null) return set;
        return net.minecraft.entity.Pose.valueOf(com.michaelsebero.portium.mods116.shim.EntityShims116.poseName(entity));
    }

    /** Poses 1.16 mods set on their own entities (Cataclysm's bosses, as they die), which 1.12's entities don't keep. */
    private static final java.util.Map<Object, net.minecraft.entity.Pose> POSES = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** {@code entity.setPose(pose)}: kept for {@link #pose} (standing goes back to the pose 1.12's state gives). */
    public static void setPose(Object entity, net.minecraft.entity.Pose pose) {
        if (pose == null || pose == net.minecraft.entity.Pose.STANDING) POSES.remove(entity);
        else POSES.put(entity, pose);
    }

    /** {@code entity.areEyesInFluid(tag)}: water or lava (by the tag's name) at the entity's eyes. */
    public static boolean eyesInFluid(net.minecraft.entity.Entity entity, net.minecraft.tags.ITag<?> tag) {
        String name = tag instanceof net.minecraft.tags.ITag.INamedTag ? ((net.minecraft.tags.ITag.INamedTag<?>) tag).func_230234_a_().func_110623_a() : "water";
        return com.michaelsebero.portium.mods116.shim.EntityShims116.eyesIn(entity, name.contains("lava"));
    }

    /** 1.16's {@code getFluidHeight(tag)}: how far the fluid of the tag (water or lava) reaches above the entity's feet. */
    public static double fluidHeight(net.minecraft.entity.Entity entity, net.minecraft.tags.ITag<?> tag) {
        String name = tag instanceof net.minecraft.tags.ITag.INamedTag ? ((net.minecraft.tags.ITag.INamedTag<?>) tag).func_230234_a_().func_110623_a() : "water";
        return com.michaelsebero.portium.mods116.shim.EntityShims116.fluidHeight(entity, name.contains("lava"));
    }

    /** {@code entityType.getSize()}: the type's dimensions as 1.16's size object. */
    public static net.minecraft.entity.EntitySize size(Object type) {
        return net.minecraft.entity.EntitySize.func_220314_b(com.michaelsebero.portium.mods116.shim.EntityShims116.typeWidth(type),
                com.michaelsebero.portium.mods116.shim.EntityShims116.typeHeight(type));
    }

    private EntityGlue() {}

    /** 1.16's {@code AttributeModifier.getOperation()}: the enum for 1.12's number. */
    public static net.minecraft.entity.ai.attributes.AttributeModifier.Operation modifierOperation(net.minecraft.entity.ai.attributes.AttributeModifier modifier) {
        return net.minecraft.entity.ai.attributes.AttributeModifier.Operation.func_220372_a(
                com.michaelsebero.portium.mods116.shim.MiscShims116.operationOf(modifier));
    }

    /** 1.16's {@code Effect.getCategory()}: a 1.16 mod's effect's own, else from 1.12's bad and beneficial flags. */
    public static net.minecraft.potion.EffectType effectType(net.minecraft.potion.Effect effect) {
        Object potion = effect;
        if (potion instanceof com.michaelsebero.portium.mods116.adapter.Effect116) {
            return (net.minecraft.potion.EffectType) ((com.michaelsebero.portium.mods116.adapter.Effect116) potion).getEffectType();
        }
        if (com.michaelsebero.portium.mods116.shim.MiscShims116.isBadEffect(potion)) return net.minecraft.potion.EffectType.valueOf("HARMFUL");
        if (com.michaelsebero.portium.mods116.shim.MiscShims116.isBeneficialEffect(potion)) return net.minecraft.potion.EffectType.valueOf("BENEFICIAL");
        return net.minecraft.potion.EffectType.valueOf("NEUTRAL");
    }

    /** Forge 1.16's chorus fruit teleport event (Forge 1.12 has none): posted to 1.16 mods, and returned to see if it's cancelled. */
    public static net.minecraftforge.event.entity.living.EntityTeleportEvent.ChorusFruit onChorusFruitTeleport(net.minecraft.entity.LivingEntity entity,
            double x, double y, double z) {
        net.minecraftforge.event.entity.living.EntityTeleportEvent.ChorusFruit event = new net.minecraftforge.event.entity.living.EntityTeleportEvent.ChorusFruit(entity, x, y, z);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    /** 1.16's {@code getSize(pose)} as the entity's own classes leave it (a mod's override calls it as super). */
    public static net.minecraft.entity.EntitySize baseSize(net.minecraft.entity.Entity entity, net.minecraft.entity.Pose pose) {
        float[] size = com.michaelsebero.portium.mods116.shim.EntityShims116.baseSize(entity, pose);
        return net.minecraft.entity.EntitySize.func_220311_c(size[0], size[1]);
    }

    /** 1.16's {@code cart.getMinecartType()}: 1.12's kind, by name. */
    public static net.minecraft.entity.item.minecart.AbstractMinecartEntity.Type minecartType(Object cart) {
        return net.minecraft.entity.item.minecart.AbstractMinecartEntity.Type.valueOf(
                com.michaelsebero.portium.mods116.shim.EntityShims116.minecartTypeName(cart));
    }
}
