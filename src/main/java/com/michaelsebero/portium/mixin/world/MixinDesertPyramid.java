package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.block.v120.TileEntityBrushable;
import com.michaelsebero.portium.init.Content120;
import com.michaelsebero.portium.world.WorldGeneration;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockSandStone;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 1.20's desert pyramid (DesertPyramidPiece.addCellar, DesertPyramidStructure.afterPlace) in 1.20.1 worlds: stairs down
 * from the main hall, under sand, to a sand-filled cellar with a terracotta floor and a collapsed roof; five to seven of
 * the cellar's sands (and one under its roof) are suspicious, with the desert pyramid's archaeology loot. Extends the
 * piece's superclass for its placing helpers, which keep the piece's rotation.
 */
@Mixin(targets = "net.minecraft.world.gen.structure.ComponentScatteredFeaturePieces$DesertPyramid")
public abstract class MixinDesertPyramid extends StructureComponent {

    private static final ResourceLocation PORTIUM_PYRAMID_ARCHAEOLOGY = new ResourceLocation("minecraft:archaeology/desert_pyramid");

    @Inject(method = "addComponentParts", at = @At("RETURN"))
    private void portium$cellar(World world, Random random, StructureBoundingBox box, CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValueZ() || !WorldGeneration.is120(world)) return;
        // Every chunk the pyramid crosses draws the same rolls.
        StructureBoundingBox own = this.getBoundingBox();
        Random pieceRandom = new Random(world.getSeed() ^ (own.minX * 341873128712L + own.minZ * 132897987541L));
        List<BlockPos> sands = new ArrayList<>();
        int i = 16, j = -4, k = 13;
        // addCellarStairs
        IBlockState stairs = Blocks.SANDSTONE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.WEST);
        this.setBlockState(world, stairs, 13, -1, 17, box);
        this.setBlockState(world, stairs, 14, -2, 17, box);
        this.setBlockState(world, stairs, 15, -3, 17, box);
        IBlockState sand = Blocks.SAND.getDefaultState();
        IBlockState sandstone = Blocks.SANDSTONE.getDefaultState();
        boolean flag = pieceRandom.nextBoolean();
        for (int x = i - 4; x <= i; x++) this.setBlockState(world, sand, x, j + 4, k + 4, box);
        this.setBlockState(world, sand, i - 2, j + 3, k + 4, box);
        this.setBlockState(world, flag ? sand : sandstone, i - 1, j + 3, k + 4, box);
        this.setBlockState(world, !flag ? sand : sandstone, i, j + 3, k + 4, box);
        this.setBlockState(world, sand, i - 1, j + 2, k + 4, box);
        this.setBlockState(world, sandstone, i, j + 2, k + 4, box);
        this.setBlockState(world, sand, i, j + 1, k + 4, box);
        // addCellarRoom
        IBlockState cut = Blocks.SANDSTONE.getDefaultState().withProperty(BlockSandStone.TYPE, BlockSandStone.EnumType.SMOOTH);
        IBlockState chiseled = Blocks.SANDSTONE.getDefaultState().withProperty(BlockSandStone.TYPE, BlockSandStone.EnumType.CHISELED);
        for (int y = j + 1; y <= j + 2; y++) {
            IBlockState wall = y == j + 1 ? cut : chiseled;
            this.fillWithBlocks(world, box, i - 3, y, k - 3, i - 3, y, k + 2, wall, wall, true);
            this.fillWithBlocks(world, box, i + 3, y, k - 3, i + 3, y, k + 2, wall, wall, true);
            this.fillWithBlocks(world, box, i - 3, y, k - 3, i + 3, y, k - 2, wall, wall, true);
            this.fillWithBlocks(world, box, i - 3, y, k + 3, i + 3, y, k + 3, wall, wall, true);
        }
        this.fillWithBlocks(world, box, i - 3, -1, k - 3, i - 3, -1, k + 2, cut, cut, true);
        this.fillWithBlocks(world, box, i + 3, -1, k - 3, i + 3, -1, k + 2, cut, cut, true);
        this.fillWithBlocks(world, box, i - 3, -1, k - 3, i + 3, -1, k - 2, cut, cut, true);
        this.fillWithBlocks(world, box, i - 3, -1, k + 3, i + 3, -1, k + 3, cut, cut, true);
        for (int y = j + 1; y <= j + 3; y++) {
            for (int x = i - 2; x <= i + 2; x++) {
                for (int z = k - 2; z <= k + 2; z++) sands.add(this.portium$worldPos(x, y, z));
            }
        }
        // placeCollapsedRoof
        for (int x = i - 2; x <= i + 2; x++) {
            for (int z = k - 2; z <= k + 2; z++) this.setBlockState(world, pieceRandom.nextFloat() < 0.33F ? sandstone : sand, x, j + 4, z, box);
        }
        BlockPos roof = this.portium$worldPos(i - 2 + pieceRandom.nextInt(5), j + 4, k - 2 + pieceRandom.nextInt(5));
        IBlockState orange = Blocks.STAINED_HARDENED_CLAY.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.ORANGE);
        IBlockState blue = Blocks.STAINED_HARDENED_CLAY.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.BLUE);
        this.setBlockState(world, blue, i, j, k, box);
        int[][] oranges = {{1, -1}, {1, 1}, {-1, -1}, {-1, 1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}};
        for (int[] o : oranges) this.setBlockState(world, orange, i + o[0], j, k + o[1], box);
        for (int[] side : new int[][] {{3, 0}, {-3, 0}, {0, 3}, {0, -3}}) {
            sands.add(this.portium$worldPos(i + side[0], j + 1, k + side[1]));
            sands.add(this.portium$worldPos(i + side[0], j + 2, k + side[1]));
        }
        this.setBlockState(world, cut, i + 4, j + 1, k, box);
        this.setBlockState(world, chiseled, i + 4, j + 2, k, box);
        this.setBlockState(world, cut, i - 4, j + 1, k, box);
        this.setBlockState(world, chiseled, i - 4, j + 2, k, box);
        this.setBlockState(world, cut, i, j + 1, k - 4, box);
        this.setBlockState(world, chiseled, i, -2, k - 4, box);
        // afterPlace: the cellar's sands, five to seven of them suspicious; and one under the collapsed roof.
        Collections.sort(sands);
        Random sandRandom = new Random(world.getSeed() ^ (new BlockPos((own.minX + own.maxX) / 2, (own.minY + own.maxY) / 2, (own.minZ + own.maxZ) / 2).toLong() * 31L));
        Collections.shuffle(sands, sandRandom);
        int suspicious = Math.min(sands.size(), 5 + sandRandom.nextInt(3));
        portium$suspicious(world, box, roof);
        for (BlockPos pos : sands) {
            if (suspicious > 0) {
                suspicious--;
                portium$suspicious(world, box, pos);
            } else if (box.isVecInside(pos)) {
                world.setBlockState(pos, sand, 2);
            }
        }
    }

    private BlockPos portium$worldPos(int x, int y, int z) {
        return new BlockPos(this.getXWithOffset(x, z), this.getYWithOffset(y), this.getZWithOffset(x, z));
    }

    private static void portium$suspicious(World world, StructureBoundingBox box, BlockPos pos) {
        if (!box.isVecInside(pos)) return;
        if (Content120.SUSPICIOUS_SAND == null) {
            world.setBlockState(pos, Blocks.SAND.getDefaultState(), 2);
            return;
        }
        world.setBlockState(pos, Content120.SUSPICIOUS_SAND.getDefaultState(), 2);
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityBrushable) ((TileEntityBrushable) tile).setLootTable(PORTIUM_PYRAMID_ARCHAEOLOGY, pos.toLong());
    }
}
