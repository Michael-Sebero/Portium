package com.michaelsebero.portium.world.v118.feature;

import com.michaelsebero.portium.block.caves.Tags117;
import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** 1.18.2's configured cave features (CaveFeatures), as Portium builds them. */
public final class Features118 {

    /** MOSS_VEGETATION: flowering azalea 4, azalea 7, moss carpet 25, grass 50, tall grass 10. */
    public static boolean mossVegetation(World world, BlockPos pos, Random random) {
        if (!world.isAirBlock(pos)) return false;
        int roll = random.nextInt(96);
        IBlockState state;
        if (roll < 4) state = PortiumBlocks.FLOWERING_AZALEA.getDefaultState();
        else if (roll < 11) state = PortiumBlocks.AZALEA.getDefaultState();
        else if (roll < 36) state = PortiumBlocks.MOSS_CARPET.getDefaultState();
        else if (roll < 86) state = Blocks.TALLGRASS.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS);
        else {
            if (!world.isAirBlock(pos.up())) return false;
            Blocks.DOUBLE_PLANT.placeAt(world, pos, BlockDoublePlant.EnumPlantType.GRASS, 2);
            return true;
        }
        // SimpleBlockFeature checks the block can stay.
        if (!state.getBlock().canPlaceBlockAt(world, pos)) return false;
        return world.setBlockState(pos, state, 2);
    }

    private static VegetationPatch moss(Random random) {
        VegetationPatch patch = new VegetationPatch();
        patch.replaceable = Tags117::mossReplaceable;
        patch.ground = () -> PortiumBlocks.MOSS_BLOCK.getDefaultState();
        patch.vegetation = (world, pos) -> mossVegetation(world, pos, random);
        return patch;
    }

    /** MOSS_PATCH_BONEMEAL. */
    public static VegetationPatch mossPatchBonemeal() {
        Random random = new Random();
        VegetationPatch patch = moss(random);
        patch.vegetationChance = 0.6F;
        patch.xzRadiusMin = 1;
        patch.xzRadiusMax = 2;
        patch.extraEdgeColumnChance = 0.75F;
        return patch;
    }

    /** MOSS_PATCH (lush caves' floors). */
    public static VegetationPatch mossPatch(Random random) {
        VegetationPatch patch = moss(random);
        patch.vegetationChance = 0.8F;
        patch.xzRadiusMin = 4;
        patch.xzRadiusMax = 7;
        patch.extraEdgeColumnChance = 0.3F;
        return patch;
    }

    private Features118() {}
}
