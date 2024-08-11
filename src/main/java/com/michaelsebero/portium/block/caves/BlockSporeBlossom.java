package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/**
 * Spore blossom (1.17): hangs under a block and sheds spores: a falling one under it, and fourteen drifting in the
 * air around it (1.17 draws its own spore particles; here, 1.12's falling dust in the blossom's colour).
 */
public class BlockSporeBlossom extends BlockHanging {

    public BlockSporeBlossom() {
        super(Material.PLANTS, MapColor.PINK, PortiumSoundTypes.SPORE_BLOSSOM, new AxisAlignedBB(2 / 16.0, 13 / 16.0, 2 / 16.0, 14 / 16.0, 1, 14 / 16.0));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        int id = net.minecraft.block.Block.getStateId(state);
        double x = pos.getX() + random.nextDouble(), y = pos.getY() + 0.7, z = pos.getZ() + random.nextDouble();
        world.spawnParticle(EnumParticleTypes.FALLING_DUST, x, y, z, 0.0, 0.0, 0.0, id);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 14; i++) {
            at.setPos(pos.getX() + random.nextInt(21) - 10, pos.getY() - random.nextInt(10), pos.getZ() + random.nextInt(21) - 10);
            if (!world.getBlockState(at).isFullCube()) {
                world.spawnParticle(EnumParticleTypes.SUSPENDED_DEPTH, at.getX() + random.nextDouble(), at.getY() + random.nextDouble(),
                        at.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
            }
        }
    }
}
