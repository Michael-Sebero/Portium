package com.michaelsebero.portium.mods116.host;

import com.mojang.serialization.Codec;
import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Direction;

/**
 * Codecs 1.16 keeps on Minecraft's classes that 1.12's same classes lack, and the codecs Minecraft 1.16.5's own classes
 * build as they load (ForgePatches116 routes their static initialisers here): one that can't be built, because it names
 * something 1.12 has in another form, is an empty codec, so the class still loads.
 */
public final class CodecGlue {

    private static final Codec<Direction.Axis> AXIS = Codec.STRING.comapFlatMap(name -> {
        Direction.Axis axis = Direction.Axis.func_176717_a(name);
        return axis == null ? DataResult.error("Unknown axis " + name) : DataResult.success(axis);
    }, Direction.Axis::func_176719_a);

    /** {@code Direction.Axis.CODEC}. */
    public static Codec<Direction.Axis> axis() {
        return AXIS;
    }

    /** 1.16's {@code EntityClassification.CODEC}, over 1.12's creature types by 1.16's names ("monster", "water_creature"). */
    private static final Codec<Object> CLASSIFICATION = Codec.STRING.comapFlatMap(name -> {
        for (Object type : creatureTypes()) {
            if (((Enum<?>) type).name().equalsIgnoreCase(name)) return DataResult.success(type);
        }
        return DataResult.error("Unknown creature type " + name);
    }, type -> ((Enum<?>) type).name().toLowerCase(java.util.Locale.ROOT));

    /** 1.12's creature types (this glue is compiled against 1.16, which has none). */
    private static Object[] creatureTypes() {
        try {
            return Class.forName("net.minecraft.entity.EnumCreatureType").getEnumConstants();
        } catch (ClassNotFoundException e) {
            return new Object[0];
        }
    }

    public static Codec<Object> classification() {
        return CLASSIFICATION;
    }

    @SuppressWarnings("unchecked")
    public static <O> Codec<O> create(java.util.function.Function<RecordCodecBuilder.Instance<O>, ? extends App<RecordCodecBuilder.Mu<O>, O>> builder) {
        try {
            return RecordCodecBuilder.create(builder);
        } catch (LinkageError | RuntimeException e) {
            return Codec.unit((O) null);
        }
    }

    @SuppressWarnings("unchecked")
    public static <O> MapCodec<O> mapCodec(java.util.function.Function<RecordCodecBuilder.Instance<O>, ? extends App<RecordCodecBuilder.Mu<O>, O>> builder) {
        try {
            return RecordCodecBuilder.mapCodec(builder);
        } catch (LinkageError | RuntimeException e) {
            return MapCodec.unit((O) null);
        }
    }

    private CodecGlue() {}
}
