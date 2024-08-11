package com.michaelsebero.portium.mods107.api;

/** 1.7.10's {@code ChunkPosition}: a block position by its three coordinates. */
public class ChunkPosition {

    public final int field_151329_a;
    public final int field_151327_b;
    public final int field_151328_c;

    public ChunkPosition(int x, int y, int z) {
        this.field_151329_a = x;
        this.field_151327_b = y;
        this.field_151328_c = z;
    }

    public ChunkPosition(net.minecraft.util.math.Vec3d vec) {
        this((int) Math.floor(vec.x), (int) Math.floor(vec.y), (int) Math.floor(vec.z));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ChunkPosition && ((ChunkPosition) other).field_151329_a == this.field_151329_a && ((ChunkPosition) other).field_151327_b == this.field_151327_b
                && ((ChunkPosition) other).field_151328_c == this.field_151328_c;
    }

    @Override
    public int hashCode() {
        return (this.field_151329_a * 8976890 + this.field_151327_b * 981131) + this.field_151328_c;
    }
}
