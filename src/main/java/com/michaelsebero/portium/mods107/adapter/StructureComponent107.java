package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.LegacyBlocks107;
import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.template.TemplateManager;
import net.minecraft.world.storage.loot.LootTableList;

import java.util.Random;

/** Template (see TraitCopy107) for a 1.7.10 mod's structure pieces: 1.7.10's helpers, by block and metadata, on 1.12's by state. */
public abstract class StructureComponent107 extends StructureComponent {

    /** {@code placeBlockAtCurrentPosition(world, block, meta, x, y, z, box)}. */
    protected void func_151550_a(World world, Block block, int meta, int x, int y, int z, StructureBoundingBox box) {
        setBlockState(world, LegacyBlocks107.stateOf(block, meta), x, y, z, box);
    }

    /** {@code getBlockAtCurrentPosition(world, x, y, z, box)}. */
    protected Block func_151548_a(World world, int x, int y, int z, StructureBoundingBox box) {
        return getBlockStateFromPos(world, x, y, z, box).getBlock();
    }

    /** {@code fillWithBlocks(world, box, x0, y0, z0, x1, y1, z1, block, inside, keep)}. */
    protected void func_151549_a(World world, StructureBoundingBox box, int x0, int y0, int z0, int x1, int y1, int z1, Block block, Block inside, boolean keep) {
        fillWithBlocks(world, box, x0, y0, z0, x1, y1, z1, block.getDefaultState(), inside.getDefaultState(), keep);
    }

    /** {@code fillWithMetadataBlocks(world, box, x0, y0, z0, x1, y1, z1, block, meta, inside, insideMeta, keep)}. */
    protected void func_151556_a(World world, StructureBoundingBox box, int x0, int y0, int z0, int x1, int y1, int z1, Block block, int meta, Block inside, int insideMeta, boolean keep) {
        fillWithBlocks(world, box, x0, y0, z0, x1, y1, z1, LegacyBlocks107.stateOf(block, meta), LegacyBlocks107.stateOf(inside, insideMeta), keep);
    }

    /** {@code func_151554_b(world, block, meta, x, y, z, box)}: replace air and liquid downwards. */
    protected void func_151554_b(World world, Block block, int meta, int x, int y, int z, StructureBoundingBox box) {
        replaceAirAndLiquidDownwards(world, LegacyBlocks107.stateOf(block, meta), x, y, z, box);
    }

    /** {@code getMetadataWithOffset(block, meta)}: 1.12 turns states by the piece's facing itself. */
    protected int func_151555_a(Block block, int meta) {
        return meta;
    }

    /** {@code generateStructureChestContents(world, box, random, x, y, z, contents, count)}: a chest of the village blacksmith's loot. */
    protected boolean func_74879_a(World world, StructureBoundingBox box, Random random, int x, int y, int z, com.michaelsebero.portium.mods107.api.WeightedRandomChestContent[] contents, int count) {
        return generateChest(world, box, random, x, y, z, LootTableList.CHESTS_VILLAGE_BLACKSMITH);
    }

    /** {@code readStructureFromNBT(tag)} of 1.7.10. */
    protected void func_143011_b(NBTTagCompound tag) {}


    @Override
    protected void readStructureFromNBT(NBTTagCompound tag, TemplateManager templates) {
        func_143011_b(tag);
    }

    /**
     * {@code writeStructureToNBT(tag)}: 1.7.10's has the same SRG id and descriptor as 1.12's ({@code func_143012_a}),
     * so in a production game a mod's own method overrides this directly (and declaring a 1.7.10 bridge of that name
     * here made the method twice: ClassFormatError). In a development game, where 1.12's is named, the mod's is called
     * by its id.
     */
    @Override
    protected void writeStructureToNBT(NBTTagCompound tag) {
        com.michaelsebero.portium.mods107.shim.ReflectShims107.devBridge(this, StructureComponent107.class, "func_143012_a",
                new Class<?>[]{NBTTagCompound.class}, tag);
    }
}
