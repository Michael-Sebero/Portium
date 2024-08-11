package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.world.World;

import java.util.Random;

/** 1.7.10's {@code generate(world, random, x, y, z)} of a mod's world generator (WorldGen107 and its copies). */
public interface LegacyWorldGen107 {

    boolean func_76484_a(World world, Random random, int x, int y, int z);
}
