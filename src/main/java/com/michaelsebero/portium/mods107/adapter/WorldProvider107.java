package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.WorldShims107;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldProvider;

/** What a 1.7.10 mod's world providers extend: 1.12's asks for its dimension type, which is the one registered for its class. */
public abstract class WorldProvider107 extends WorldProvider {

    @Override
    public DimensionType getDimensionType() {
        DimensionType type = WorldShims107.dimensionTypeOf(getClass());
        return type != null ? type : DimensionType.OVERWORLD;
    }

    /** 1.7.10's {@code canSnowAt(x, y, z, checkLight)} (Thaumcraft's Outer Lands has none). */
    public boolean canSnowAt(int x, int y, int z, boolean checkLight) {
        return super.canSnowAt(new net.minecraft.util.math.BlockPos(x, y, z), checkLight);
    }

    @Override
    public boolean canSnowAt(net.minecraft.util.math.BlockPos pos, boolean checkLight) {
        return canSnowAt(pos.getX(), pos.getY(), pos.getZ(), checkLight);
    }

    /** 1.7.10's {@code canBlockFreeze(x, y, z, byWater)}. */
    public boolean canBlockFreeze(int x, int y, int z, boolean byWater) {
        return super.canBlockFreeze(new net.minecraft.util.math.BlockPos(x, y, z), byWater);
    }

    @Override
    public boolean canBlockFreeze(net.minecraft.util.math.BlockPos pos, boolean byWater) {
        return canBlockFreeze(pos.getX(), pos.getY(), pos.getZ(), byWater);
    }

    /** 1.7.10's {@code isBlockHighHumidity(x, y, z)}. */
    public boolean isBlockHighHumidity(int x, int y, int z) {
        return super.isBlockHighHumidity(new net.minecraft.util.math.BlockPos(x, y, z));
    }

    @Override
    public boolean isBlockHighHumidity(net.minecraft.util.math.BlockPos pos) {
        return isBlockHighHumidity(pos.getX(), pos.getY(), pos.getZ());
    }
}
