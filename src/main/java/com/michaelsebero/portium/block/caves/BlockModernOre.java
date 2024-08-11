package com.michaelsebero.portium.block.caves;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;
import java.util.function.Supplier;

/**
 * 1.17's ores (copper ore and the deepslate ores): a drop item and count, with 1.17's fortune bonus (ore drops, or one
 * more per level for redstone), and experience in a range. 1.12's BlockOre only knows vanilla's blocks by identity.
 */
public class BlockModernOre extends Block {

    private final Supplier<ItemStack> drop;
    private final int minCount, maxCount, minXp, maxXp;
    /** Redstone's fortune: up to one more per level, instead of a multiplier. */
    private final boolean uniformBonus;

    public BlockModernOre(MapColor mapColor, SoundType sound, float hardness, float resistance116, int harvestLevel, Supplier<ItemStack> drop,
                          int minCount, int maxCount, int minXp, int maxXp, boolean uniformBonus) {
        super(Material.ROCK, mapColor);
        this.drop = drop;
        this.minCount = minCount;
        this.maxCount = maxCount;
        this.minXp = minXp;
        this.maxXp = maxXp;
        this.uniformBonus = uniformBonus;
        this.setSoundType(sound);
        this.setHardness(hardness).setResistance(resistance116 * 5.0F / 3.0F);
        this.setHarvestLevel("pickaxe", harvestLevel);
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    /** 1.16's ore_drops bonus: the count times 1 to fortune + 1 (1 twice as likely). */
    public static int oreDrops(int count, int fortune, Random random) {
        return fortune > 0 ? count * Math.max(1, random.nextInt(fortune + 2)) : count;
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        Random random = world instanceof World ? ((World) world).rand : RANDOM;
        ItemStack stack = this.drop.get().copy();
        if (stack.isEmpty()) return;
        int count = this.minCount + random.nextInt(this.maxCount - this.minCount + 1);
        count = this.uniformBonus ? count + random.nextInt(Math.max(fortune, 0) + 1) : oreDrops(count, fortune, random);
        stack.setCount(count);
        drops.add(stack);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return this.drop.get().getItem();
    }

    @Override
    public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        return true;
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        if (this.maxXp <= 0) return 0;
        Random random = world instanceof World ? ((World) world).rand : RANDOM;
        return this.minXp + random.nextInt(this.maxXp - this.minXp + 1);
    }
}
