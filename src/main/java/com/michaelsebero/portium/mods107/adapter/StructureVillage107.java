package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureVillagePieces;

import java.util.Random;

/** Template (see TraitCopy107) for a 1.7.10 mod's village buildings. */
public abstract class StructureVillage107 extends StructureVillagePieces.Village {

    /** {@code placeDoorAtCurrentPosition(world, box, random, x, y, z, meta)} (not villager spawning, which is {@code func_74893_a} as in 1.12). */
    protected void func_74881_a(World world, StructureBoundingBox box, Random random, int x, int y, int z, int meta) {
        com.michaelsebero.portium.mods107.shim.ApiShims107.placeDoor(this, world, box, random, x, y, z, meta);
    }
}
