package com.michaelsebero.portium.mixin.world;

import net.minecraft.world.gen.structure.StructureOceanMonumentPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** The monument's rooms, which it draws itself (its offset doesn't move them). */
@Mixin(StructureOceanMonumentPieces.MonumentBuilding.class)
public interface MonumentBuildingAccessor {

    @Accessor("childPieces")
    List<StructureOceanMonumentPieces.Piece> portium$getChildPieces();
}
