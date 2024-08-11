package com.michaelsebero.portium.mods107.api;

import net.minecraft.util.EnumFacing;

/** Forge 1.7.10's {@code ForgeDirection}: the six sides by 1.7.10's numbering (the order 1.12's {@code EnumFacing} keeps) and UNKNOWN, with offsets as fields. */
public enum ForgeDirection {
    DOWN(0, -1, 0), UP(0, 1, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1), WEST(-1, 0, 0), EAST(1, 0, 0), UNKNOWN(0, 0, 0);

    public final int offsetX;
    public final int offsetY;
    public final int offsetZ;
    public final int flag;
    public static final ForgeDirection[] VALID_DIRECTIONS = {DOWN, UP, NORTH, SOUTH, WEST, EAST};
    public static final int[] OPPOSITES = {1, 0, 3, 2, 5, 4, 6};
    public static final int[][] ROTATION_MATRIX = {
            {0, 1, 4, 5, 3, 2, 6}, {0, 1, 5, 4, 2, 3, 6}, {4, 5, 2, 3, 0, 1, 6}, {5, 4, 2, 3, 1, 0, 6}, {1, 0, 2, 3, 4, 5, 6}, {1, 0, 2, 3, 4, 5, 6}};

    ForgeDirection(int x, int y, int z) {
        this.offsetX = x;
        this.offsetY = y;
        this.offsetZ = z;
        this.flag = 1 << ordinal();
    }

    public static ForgeDirection getOrientation(int id) {
        return id >= 0 && id < values().length ? values()[id] : UNKNOWN;
    }

    public ForgeDirection getOpposite() {
        return getOrientation(OPPOSITES[ordinal()]);
    }

    public ForgeDirection getRotation(ForgeDirection axis) {
        return getOrientation(ROTATION_MATRIX[axis.ordinal()][ordinal()]);
    }

    /** The side as 1.12 has it (UP for UNKNOWN). */
    public EnumFacing facing() {
        return this == UNKNOWN ? EnumFacing.UP : EnumFacing.byIndex(ordinal());
    }

    public static ForgeDirection of(EnumFacing facing) {
        return facing == null ? UNKNOWN : getOrientation(facing.getIndex());
    }
}
