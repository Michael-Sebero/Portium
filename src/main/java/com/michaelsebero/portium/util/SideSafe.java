package com.michaelsebero.portium.util;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3i;

import java.lang.reflect.Field;

/**
 * 1.12 members that exist on the client only (@SideOnly(CLIENT): a dedicated server has no such method), for code that
 * runs on the server too: the same answers from what both sides have (Forge or Cleanroom alike).
 */
public final class SideSafe {

    private SideSafe() {}

    /**
     * Where a 1.16 mod's code reaches a client class on a dedicated server (see mods116.ModernDist: only the
     * instructions that use one are replaced by this, so the rest of the method runs).
     */
    public static void clientCode(String where) {
        throw new IllegalStateException(where);
    }

    /** {@code MathHelper.getPositionRandom(pos)}. */
    public static long positionRandom(Vec3i pos) {
        long i = (long) (pos.getX() * 3129871) ^ (long) pos.getZ() * 116129781L ^ (long) pos.getY();
        i = i * i * 42317861L + i * 11L;
        return i >> 16;
    }

    /** {@code MathHelper.frac(value)}. */
    public static double frac(double value) {
        return value - (double) MathHelper.lfloor(value);
    }

    private static final Field SLEEP_TIMER = field(net.minecraft.entity.player.EntityPlayer.class, "field_71076_b", "sleepTimer");
    private static final Field PACKET_NBT = field(net.minecraft.network.play.server.SPacketUpdateTileEntity.class, "field_148860_e", "nbt");
    private static final Field BENEFICIAL = field(net.minecraft.potion.Potion.class, "field_188415_h", "beneficial");
    private static final Field BIOME_NAME = field(net.minecraft.world.biome.Biome.class, "field_76791_y", "biomeName");
    private static final Field ATTRIBUTE_MODIFIERS = field(net.minecraft.potion.Potion.class, "field_111188_I", "attributeModifierMap");
    private static final Field DYE_COLOR = field(net.minecraft.item.EnumDyeColor.class, "field_193351_w", "colorValue");

    private static Field field(Class<?> owner, String srg, String name) {
        for (String each : new String[] {srg, name}) {
            try {
                Field f = owner.getDeclaredField(each);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                // The other name.
            }
        }
        throw new IllegalStateException("No field " + name + " in " + owner.getName());
    }

    private static Object get(Field field, Object target) {
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** {@code player.getSleepTimer()}. */
    public static int sleepTimer(net.minecraft.entity.player.EntityPlayer player) {
        return (Integer) get(SLEEP_TIMER, player);
    }

    /** {@code packet.getNbtCompound()}. */
    public static net.minecraft.nbt.NBTTagCompound packetNbt(net.minecraft.network.play.server.SPacketUpdateTileEntity packet) {
        return (net.minecraft.nbt.NBTTagCompound) get(PACKET_NBT, packet);
    }

    /** {@code potion.getAttributeModifierMap()} (client-only in 1.12; the field is on both sides). */
    @SuppressWarnings("unchecked")
    public static java.util.Map<net.minecraft.entity.ai.attributes.IAttribute, net.minecraft.entity.ai.attributes.AttributeModifier> attributeModifiers(
            net.minecraft.potion.Potion potion) {
        return (java.util.Map<net.minecraft.entity.ai.attributes.IAttribute, net.minecraft.entity.ai.attributes.AttributeModifier>) get(ATTRIBUTE_MODIFIERS, potion);
    }

    /** {@code potion.isBeneficial()}. */
    public static boolean beneficial(net.minecraft.potion.Potion potion) {
        return (Boolean) get(BENEFICIAL, potion);
    }

    /** {@code biome.getBiomeName()}. */
    public static String biomeName(net.minecraft.world.biome.Biome biome) {
        return (String) get(BIOME_NAME, biome);
    }

    /** {@code color.getColorValue()}. */
    public static int dyeColor(net.minecraft.item.EnumDyeColor color) {
        return (Integer) get(DYE_COLOR, color);
    }

    /** {@code sound.getSoundName()}: its registry name. */
    public static net.minecraft.util.ResourceLocation soundName(net.minecraft.util.SoundEvent sound) {
        net.minecraft.util.ResourceLocation name = sound.getRegistryName();
        return name != null ? name : net.minecraft.util.SoundEvent.REGISTRY.getNameForObject(sound);
    }

    /** {@code world.getMoonPhase()}. */
    public static int moonPhase(net.minecraft.world.World world) {
        return world.provider.getMoonPhase(world.getWorldTime());
    }

    /** {@code world.getBiome(pos)} through {@code IBlockAccess} (the interface's is the client's; a world's own is both sides'). */
    public static net.minecraft.world.biome.Biome biome(net.minecraft.world.IBlockAccess access, BlockPos pos) {
        if (access instanceof net.minecraft.world.World) return ((net.minecraft.world.World) access).getBiome(pos);
        if (access instanceof net.minecraft.world.ChunkCache) {
            net.minecraft.world.World world = com.michaelsebero.portium.util.SideSafe.cacheWorld((net.minecraft.world.ChunkCache) access);
            if (world != null) return world.getBiome(pos);
        }
        return access.getBiome(pos);
    }

    private static final Field CACHE_WORLD = field(net.minecraft.world.ChunkCache.class, "field_72815_e", "world");

    @javax.annotation.Nullable
    static net.minecraft.world.World cacheWorld(net.minecraft.world.ChunkCache cache) {
        return (net.minecraft.world.World) get(CACHE_WORLD, cache);
    }
}
