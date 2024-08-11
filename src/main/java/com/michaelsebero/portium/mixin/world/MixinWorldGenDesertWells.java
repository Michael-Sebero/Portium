package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.block.v120.TileEntityBrushable;
import com.michaelsebero.portium.init.Content120;
import com.michaelsebero.portium.world.WorldGeneration;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenDesertWells;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

/**
 * 1.20's desert well (DesertWellFeature) in 1.20.1 worlds: sand under its water instead of sandstone, the base a layer
 * deeper, and two suspicious sands with the desert well's archaeology loot under it.
 */
@Mixin(WorldGenDesertWells.class)
public abstract class MixinWorldGenDesertWells {

    private static final ResourceLocation PORTIUM_DESERT_WELL_ARCHAEOLOGY = new ResourceLocation("minecraft:archaeology/desert_well");

    @Inject(method = "generate", at = @At("RETURN"))
    private void portium$archaeology(World world, Random random, BlockPos position, CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValueZ() || !WorldGeneration.is120(world)) return;
        // The loop at the top walked position down to the sand the well stands on (its water's level).
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) world.setBlockState(position.add(x, -2, z), Blocks.SANDSTONE.getDefaultState(), 2);
        }
        BlockPos below = position.down();
        world.setBlockState(below, Blocks.SAND.getDefaultState(), 2);
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) world.setBlockState(below.offset(facing), Blocks.SAND.getDefaultState(), 2);
        if (Content120.SUSPICIOUS_SAND == null) return;
        BlockPos[] spots = {position, position.east(), position.south(), position.west(), position.north()};
        place(world, spots[random.nextInt(spots.length)].down(1));
        place(world, spots[random.nextInt(spots.length)].down(2));
    }

    private static void place(World world, BlockPos pos) {
        world.setBlockState(pos, Content120.SUSPICIOUS_SAND.getDefaultState(), 3);
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityBrushable) ((TileEntityBrushable) tile).setLootTable(PORTIUM_DESERT_WELL_ARCHAEOLOGY, pos.toLong());
    }
}
