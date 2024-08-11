package com.michaelsebero.portium.mods107.api;

/** 1.7.10's {@code ChunkCoordinates}: three ints. */
public class ChunkCoordinates implements Comparable<ChunkCoordinates> {

    public int field_71574_a;
    public int field_71572_b;
    public int field_71573_c;

    public ChunkCoordinates() {}

    public ChunkCoordinates(int x, int y, int z) {
        this.field_71574_a = x;
        this.field_71572_b = y;
        this.field_71573_c = z;
    }

    public ChunkCoordinates(ChunkCoordinates other) {
        this(other.field_71574_a, other.field_71572_b, other.field_71573_c);
    }

    public void func_71571_b(int x, int y, int z) {
        this.field_71574_a = x;
        this.field_71572_b = y;
        this.field_71573_c = z;
    }

    public float func_71569_e(int x, int y, int z) {
        float dx = this.field_71574_a - x;
        float dy = this.field_71572_b - y;
        float dz = this.field_71573_c - z;
        return dx * dx + dy * dy + dz * dz;
    }

    public float func_82371_e(ChunkCoordinates other) {
        return func_71569_e(other.field_71574_a, other.field_71572_b, other.field_71573_c);
    }

    @Override
    public int compareTo(ChunkCoordinates other) {
        if (this.field_71572_b != other.field_71572_b) return this.field_71572_b - other.field_71572_b;
        return this.field_71573_c != other.field_71573_c ? this.field_71573_c - other.field_71573_c : this.field_71574_a - other.field_71574_a;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ChunkCoordinates && compareTo((ChunkCoordinates) other) == 0;
    }

    @Override
    public int hashCode() {
        return this.field_71574_a + this.field_71573_c << 8 + this.field_71572_b << 16;
    }
}
