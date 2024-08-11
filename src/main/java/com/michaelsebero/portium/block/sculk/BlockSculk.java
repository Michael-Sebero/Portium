package com.michaelsebero.portium.block.sculk;

import java.util.Random;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSoundTypes;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Sculk (1.19, a SculkBehaviour): where a charge comes to rest far enough from its catalyst it may grow a sculk sensor,
 * or one time in eleven a shrieker (one that can summon wardens only when world generation grew it). Drops itself
 * only to silk touch, else 1 experience.
 */
public class BlockSculk extends Block implements SculkBehaviour {

    public BlockSculk() {
        super(Material.GROUND, MapColor.BLACK);
        this.setHardness(0.2F);
        this.setSoundType(PortiumSoundTypes.SCULK);
        this.setCreativeTab(net.minecraft.creativetab.CreativeTabs.BUILDING_BLOCKS);
    }

    @Override
    public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, World world, BlockPos origin, Random random, SculkSpreader spreader, boolean spread) {
        int charge = cursor.getCharge();
        if (charge == 0 || random.nextInt(spreader.chargeDecayRate()) != 0) return charge;
        BlockPos pos = cursor.getPos();
        boolean near = pos.distanceSq(origin) < (double) spreader.noGrowthRadius() * spreader.noGrowthRadius();
        if (!near && canPlaceGrowth(world, pos)) {
            int cost = spreader.growthSpawnCost();
            if (random.nextInt(cost) < charge) {
                IBlockState growth = randomGrowthState(random, spreader.isWorldGeneration());
                if (growth != null) {
                    world.setBlockState(pos.up(), growth, 3);
                    if (!spreader.isWorldGeneration()) {
                        world.playSound(null, pos, growth.getBlock().getSoundType().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 1.0F);
                    }
                }
            }
            return Math.max(0, charge - cost);
        }
        return random.nextInt(spreader.additionalDecayRate()) != 0 ? charge : charge - (near ? 1 : decayPenalty(spreader, pos, origin, charge));
    }

    private static int decayPenalty(SculkSpreader spreader, BlockPos pos, BlockPos origin, int charge) {
        int radius = spreader.noGrowthRadius();
        float d = (float) Math.sqrt(pos.distanceSq(origin)) - radius;
        float f = Math.min(1.0F, d * d / (float) ((SculkSpreader.MAX_GROWTH_RATE_RADIUS - radius) * (SculkSpreader.MAX_GROWTH_RATE_RADIUS - radius)));
        return Math.max(1, (int) (charge * f * 0.5F));
    }

    @javax.annotation.Nullable
    private static IBlockState randomGrowthState(Random random, boolean worldGen) {
        boolean shrieker = random.nextInt(11) == 0;
        if ((shrieker || PortiumBlocks.SCULK_SENSOR == null) && PortiumBlocks.SCULK_SHRIEKER != null) {
            return PortiumBlocks.SCULK_SHRIEKER.getDefaultState().withProperty(BlockSculkShrieker.CAN_SUMMON, worldGen);
        }
        return PortiumBlocks.SCULK_SENSOR == null ? null : PortiumBlocks.SCULK_SENSOR.getDefaultState();
    }

    private static boolean canPlaceGrowth(World world, BlockPos pos) {
        IBlockState above = world.getBlockState(pos.up());
        if (!above.getBlock().isAir(above, world, pos.up()) && above.getMaterial() != Material.WATER) return false;
        int count = 0;
        for (BlockPos at : BlockPos.getAllInBoxMutable(pos.add(-4, 0, -4), pos.add(4, 2, 4))) {
            Block block = world.getBlockState(at).getBlock();
            if (block == PortiumBlocks.SCULK_SENSOR || block == PortiumBlocks.SCULK_SHRIEKER) {
                if (++count > 2) return false;
            }
        }
        return true;
    }

    @Override
    public boolean canChangeBlockStateOnSpread() {
        return false;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        return 1;
    }
}
