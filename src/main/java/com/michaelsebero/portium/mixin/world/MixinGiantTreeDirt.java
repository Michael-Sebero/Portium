package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.world.WorldGeneration;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenCanopyTree;
import net.minecraft.world.gen.feature.WorldGenMegaJungle;
import net.minecraft.world.gen.feature.WorldGenMegaPineTree;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

/**
 * A giant tree's 2x2 trunk stands on dirt in 1.13+ (1.16's GiantTrunkPlacer, MegaJungleTrunkPlacer and
 * DarkOakTrunkPlacer): each of the four blocks under it becomes dirt unless it's dirt, podzol or coarse dirt already,
 * air included, so a tree on a slope's edge sits on dirt. 1.12 checked one corner and only turned grass to dirt, so
 * the trunk's other columns hung over the drop. In 1.13.2 and 1.16.5 worlds only; 1.12 worlds keep 1.12's trees.
 */
@Mixin({WorldGenMegaPineTree.class, WorldGenMegaJungle.class, WorldGenCanopyTree.class})
public abstract class MixinGiantTreeDirt {

    @Inject(method = "generate", at = @At("RETURN"))
    private void portium$dirtUnderTrunk(World world, Random random, BlockPos position, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || !WorldGeneration.isModern(world)) return;
        BlockPos below = position.down();
        for (BlockPos pos : new BlockPos[] {below, below.east(), below.south(), below.south().east()}) {
            // Dirt, podzol and coarse dirt are all 1.12's dirt block; grass, mycelium, air and the rest become dirt.
            if (world.getBlockState(pos).getBlock() != Blocks.DIRT) world.setBlockState(pos, Blocks.DIRT.getDefaultState(), 2);
        }
    }
}
