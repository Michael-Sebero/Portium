package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * 1.16's {@code FlowerPotBlock}: a block of its own for a pot with a given plant in it (a mod's {@code potted_<flower>}), which
 * Forge lets a mod add to the empty pot's table of plants. 1.12 has one pot block with a block entity; here the empty pot a 1.16
 * mod names ({@code Blocks.FLOWER_POT}) is a stand-in that only keeps that table.
 */
public class FlowerPotBlock116 extends Block {

    private static final AxisAlignedBB POT = new AxisAlignedBB(0.3125D, 0.0D, 0.3125D, 0.6875D, 0.375D, 0.6875D);
    private static final Map<ResourceLocation, Supplier<? extends Block>> FULL_POTS = new ConcurrentHashMap<>();
    private static final FlowerPotBlock116 EMPTY = new FlowerPotBlock116();

    @Nullable
    private final Supplier<? extends Block> flower;

    private FlowerPotBlock116() {
        super(Material.CIRCUITS);
        this.flower = null;
    }

    public FlowerPotBlock116(Supplier<?> emptyPot, Supplier<? extends Block> flower, Block$Properties properties) {
        super(properties.getMaterial());
        this.flower = flower;
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
    }

    /** Vanilla 1.16's: a pot with that plant (Forge's empty pot is vanilla's; Biomes O' Plenty makes its pots so). */
    public FlowerPotBlock116(Block flower, Block$Properties properties) {
        this(() -> EMPTY, () -> flower, properties);
    }

    /** Forge's: the pot with nothing in it. */
    public FlowerPotBlock116 getEmptyPot() {
        return EMPTY;
    }

    /** 1.16's: the plant in the pot. */
    public Block getFlower() {
        return this.flower == null ? net.minecraft.init.Blocks.AIR : this.flower.get();
    }

    /** Forge's: a pot with that plant in it, made by this mod, which the empty pot's table lists. */
    public void addPlant(ResourceLocation flower, Supplier<? extends Block> fullPot) {
        FULL_POTS.put(flower, fullPot);
    }

    public Map<ResourceLocation, Supplier<? extends Block>> getFullPotsView() {
        return Collections.unmodifiableMap(FULL_POTS);
    }

    /** A cast to this class of any block: the empty pot's stand-in for 1.12's own pot. */
    public static FlowerPotBlock116 cast(Object block) {
        return block instanceof FlowerPotBlock116 ? (FlowerPotBlock116) block : EMPTY;
    }

    public static boolean isPot(Object block) {
        return block instanceof FlowerPotBlock116 || block instanceof net.minecraft.block.BlockFlowerPot;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return POT;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }
}
