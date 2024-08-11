package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

/** What a 1.7.10 mod's ray trace results extend: 1.7.10's constructors, and the block's coordinates and side as int fields. */
public class RayTraceResult107 extends RayTraceResult {

    public int field_72311_b;
    public int field_72312_c;
    public int field_72309_d;
    public int field_72310_e;

    public RayTraceResult107(int x, int y, int z, int side, Vec3d hit) {
        super(hit, side < 0 ? EnumFacing.UP : EnumFacing.byIndex(side), new BlockPos(x, y, z));
        this.field_72311_b = x;
        this.field_72312_c = y;
        this.field_72309_d = z;
        this.field_72310_e = side;
    }

    public RayTraceResult107(int x, int y, int z, int side, Vec3d hit, boolean isBlock) {
        this(x, y, z, side, hit);
        if (!isBlock) this.typeOfHit = Type.MISS;
    }

    public RayTraceResult107(net.minecraft.entity.Entity entity) {
        super(entity);
    }

    public RayTraceResult107(net.minecraft.entity.Entity entity, Vec3d hit) {
        super(entity, hit);
    }
}
