package com.michaelsebero.portium.mods107.api;

import net.minecraft.world.gen.structure.StructureVillagePieces;

import java.util.List;
import java.util.Random;

/** Forge 1.7.10's {@code VillagerRegistry.IVillageCreationHandler}. */
public interface IVillageCreationHandler {

    StructureVillagePieces.PieceWeight getVillagePieceWeight(Random random, int size);

    Class<?> getComponentClass();

    Object buildComponent(StructureVillagePieces.PieceWeight weight, StructureVillagePieces.Start start, List pieces, Random random, int x, int y, int z, int facing, int type);
}
