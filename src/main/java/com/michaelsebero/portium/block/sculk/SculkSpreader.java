package com.michaelsebero.portium.block.sculk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import javax.annotation.Nullable;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSounds;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSand;
import net.minecraft.block.BlockSandStone;
import net.minecraft.block.BlockStone;
import net.minecraft.block.BlockRedSandstone;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

/**
 * 1.19's SculkSpreader: charge cursors that crawl over sculk, turning the blocks they pass into sculk with veins
 * around it, and growing sensors and shriekers. A catalyst feeds one with the experience of mobs dying near it; the
 * deep dark's sculk patches use the world generation one.
 */
public class SculkSpreader {

    public static final int MAX_GROWTH_RATE_RADIUS = 24;
    public static final int MAX_CHARGE = 1000;
    private static final int MAX_CURSORS = 32;

    final boolean isWorldGeneration;
    private final int growthSpawnCost;
    private final int noGrowthRadius;
    private final int chargeDecayRate;
    private final int additionalDecayRate;
    private List<ChargeCursor> cursors = new ArrayList<>();
    /** World generation only: the area (x0, z0, x1, z1, inclusive) cursors may work in, so population stays in its chunks. */
    @Nullable
    int[] bounds;

    public SculkSpreader(boolean worldGen, int growthSpawnCost, int noGrowthRadius, int chargeDecayRate, int additionalDecayRate) {
        this.isWorldGeneration = worldGen;
        this.growthSpawnCost = growthSpawnCost;
        this.noGrowthRadius = noGrowthRadius;
        this.chargeDecayRate = chargeDecayRate;
        this.additionalDecayRate = additionalDecayRate;
    }

    public static SculkSpreader createLevelSpreader() {
        return new SculkSpreader(false, 10, 4, 10, 5);
    }

    public static SculkSpreader createWorldGenSpreader(int x0, int z0, int x1, int z1) {
        SculkSpreader spreader = new SculkSpreader(true, 50, 1, 5, 10);
        spreader.bounds = new int[] {x0, z0, x1, z1};
        return spreader;
    }

    public int growthSpawnCost() {
        return this.growthSpawnCost;
    }

    public int noGrowthRadius() {
        return this.noGrowthRadius;
    }

    public int chargeDecayRate() {
        return this.chargeDecayRate;
    }

    public int additionalDecayRate() {
        return this.additionalDecayRate;
    }

    public boolean isWorldGeneration() {
        return this.isWorldGeneration;
    }

    public List<ChargeCursor> getCursors() {
        return this.cursors;
    }

    public void clear() {
        this.cursors.clear();
    }

    /** 1.19's sculk_replaceable tag (with world generation, sculk_replaceable_world_gen, which adds deepslate's bricks and tiles). */
    public boolean replaceable(IBlockState state) {
        return isReplaceable(state, this.isWorldGeneration);
    }

    public static boolean isReplaceable(IBlockState state, boolean worldGen) {
        Block block = state.getBlock();
        if (block == Blocks.AIR) return false;
        if (block == Blocks.STONE) return state.getValue(BlockStone.VARIANT) != BlockStone.EnumType.GRANITE_SMOOTH
                && state.getValue(BlockStone.VARIANT) != BlockStone.EnumType.DIORITE_SMOOTH && state.getValue(BlockStone.VARIANT) != BlockStone.EnumType.ANDESITE_SMOOTH;
        if (block == Blocks.DIRT || block == Blocks.GRASS || block == Blocks.MYCELIUM || block == Blocks.HARDENED_CLAY || block == Blocks.STAINED_HARDENED_CLAY
                || block == Blocks.NETHERRACK || block == Blocks.SAND || block == Blocks.GRAVEL || block == Blocks.SOUL_SAND || block == Blocks.CLAY
                || block == Blocks.END_STONE) return true;
        if (block == Blocks.SANDSTONE) return state.getValue(BlockSandStone.TYPE) == BlockSandStone.EnumType.DEFAULT;
        if (block == Blocks.RED_SANDSTONE) return state.getValue(BlockRedSandstone.TYPE) == BlockRedSandstone.EnumType.DEFAULT;
        if (block == null) return false;
        if (block == PortiumBlocks.DEEPSLATE || block == PortiumBlocks.TUFF || block == PortiumBlocks.CALCITE || block == PortiumBlocks.SMOOTH_BASALT
                || block == PortiumBlocks.DRIPSTONE_BLOCK || block == PortiumBlocks.ROOTED_DIRT || block == PortiumBlocks.MOSS_BLOCK || block == PortiumBlocks.MUD
                || block == PortiumBlocks.MUDDY_MANGROVE_ROOTS || block == PortiumBlocks.CRIMSON_NYLIUM || block == PortiumBlocks.WARPED_NYLIUM
                || block == PortiumBlocks.BASALT || block == PortiumBlocks.BLACKSTONE || block == PortiumBlocks.SOUL_SOIL) return true;
        return worldGen && (block == PortiumBlocks.DEEPSLATE_BRICKS || block == PortiumBlocks.DEEPSLATE_TILES || block == PortiumBlocks.COBBLED_DEEPSLATE
                || block == PortiumBlocks.CRACKED_DEEPSLATE_BRICKS || block == PortiumBlocks.CRACKED_DEEPSLATE_TILES || block == PortiumBlocks.POLISHED_DEEPSLATE);
    }

    public void load(NBTTagCompound tag) {
        if (!tag.hasKey("cursors", 9)) return;
        this.cursors.clear();
        NBTTagList list = tag.getTagList("cursors", 10);
        for (int i = 0; i < Math.min(list.tagCount(), MAX_CURSORS); i++) {
            NBTTagCompound c = list.getCompoundTagAt(i);
            Set<EnumFacing> facings = null;
            if (c.hasKey("facings", 11)) {
                facings = EnumSet.noneOf(EnumFacing.class);
                for (int f : c.getIntArray("facings")) if (f >= 0 && f < 6) facings.add(EnumFacing.byIndex(f));
            }
            int[] pos = c.getIntArray("pos");
            if (pos.length != 3) continue;
            this.addCursor(new ChargeCursor(new BlockPos(pos[0], pos[1], pos[2]), Math.max(0, Math.min(MAX_CHARGE, c.getInteger("charge"))),
                    c.hasKey("decay_delay") ? c.getInteger("decay_delay") : 1, c.getInteger("update_delay"), facings));
        }
    }

    public void save(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (ChargeCursor cursor : this.cursors) {
            NBTTagCompound c = new NBTTagCompound();
            c.setIntArray("pos", new int[] {cursor.pos.getX(), cursor.pos.getY(), cursor.pos.getZ()});
            c.setInteger("charge", cursor.charge);
            c.setInteger("decay_delay", cursor.decayDelay);
            c.setInteger("update_delay", cursor.updateDelay);
            if (cursor.facings != null) {
                int[] facings = new int[cursor.facings.size()];
                int i = 0;
                for (EnumFacing facing : cursor.facings) facings[i++] = facing.getIndex();
                c.setIntArray("facings", facings);
            }
            list.appendTag(c);
        }
        tag.setTag("cursors", list);
    }

    public void addCursors(BlockPos pos, int charge) {
        while (charge > 0) {
            int amount = Math.min(charge, MAX_CHARGE);
            this.addCursor(new ChargeCursor(pos, amount));
            charge -= amount;
        }
    }

    private void addCursor(ChargeCursor cursor) {
        if (this.cursors.size() < MAX_CURSORS) this.cursors.add(cursor);
    }

    public void updateCursors(World world, BlockPos origin, Random random, boolean spread) {
        if (this.cursors.isEmpty()) return;
        List<ChargeCursor> kept = new ArrayList<>();
        Map<BlockPos, ChargeCursor> byPos = new HashMap<>();
        for (ChargeCursor cursor : this.cursors) {
            cursor.update(world, origin, random, this, spread);
            if (cursor.charge <= 0) continue;
            BlockPos pos = cursor.getPos();
            ChargeCursor there = byPos.get(pos);
            if (there == null) {
                byPos.put(pos, cursor);
                kept.add(cursor);
            } else if (!this.isWorldGeneration && cursor.charge + there.charge <= MAX_CHARGE) {
                there.mergeWith(cursor);
            } else {
                kept.add(cursor);
                if (cursor.charge < there.charge) byPos.put(pos, cursor);
            }
        }
        this.cursors = kept;
    }

    public static class ChargeCursor {

        private static final List<Vec3i> NON_CORNER_NEIGHBOURS = new ArrayList<>(18);

        static {
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if ((x == 0 || y == 0 || z == 0) && !(x == 0 && y == 0 && z == 0)) NON_CORNER_NEIGHBOURS.add(new Vec3i(x, y, z));
                    }
                }
            }
        }

        private BlockPos pos;
        int charge;
        private int updateDelay;
        private int decayDelay;
        @Nullable
        private Set<EnumFacing> facings;

        ChargeCursor(BlockPos pos, int charge, int decayDelay, int updateDelay, @Nullable Set<EnumFacing> facings) {
            this.pos = pos;
            this.charge = charge;
            this.decayDelay = decayDelay;
            this.updateDelay = updateDelay;
            this.facings = facings;
        }

        public ChargeCursor(BlockPos pos, int charge) {
            this(pos, charge, 1, 0, null);
        }

        public BlockPos getPos() {
            return this.pos;
        }

        public int getCharge() {
            return this.charge;
        }

        public int getDecayDelay() {
            return this.decayDelay;
        }

        @Nullable
        public Set<EnumFacing> getFacingData() {
            return this.facings;
        }

        private boolean shouldUpdate(World world, boolean worldGen) {
            if (this.charge <= 0) return false;
            return worldGen || world.isAreaLoaded(this.pos, 2);
        }

        void update(World world, BlockPos origin, Random random, SculkSpreader spreader, boolean spread) {
            if (!this.shouldUpdate(world, spreader.isWorldGeneration)) return;
            if (this.updateDelay > 0) {
                --this.updateDelay;
                return;
            }
            IBlockState state = world.getBlockState(this.pos);
            SculkBehaviour behaviour = SculkBehaviour.of(state);
            if (spread && behaviour.attemptSpreadVein(world, this.pos, state, this.facings, spreader.isWorldGeneration)) {
                if (behaviour.canChangeBlockStateOnSpread()) {
                    state = world.getBlockState(this.pos);
                    behaviour = SculkBehaviour.of(state);
                }
                if (!spreader.isWorldGeneration) world.playSound(null, this.pos, PortiumSounds.BLOCK_SCULK_SPREAD, SoundCategory.BLOCKS, 1.0F, 1.0F);
            }
            this.charge = behaviour.attemptUseCharge(this, world, origin, random, spreader, spread);
            if (this.charge <= 0) {
                behaviour.onDischarged(world, state, this.pos, random);
                return;
            }
            BlockPos next = validMovementPos(world, this.pos, random);
            if (next != null) {
                behaviour.onDischarged(world, state, this.pos, random);
                this.pos = next.toImmutable();
                if (spreader.isWorldGeneration) {
                    double dx = this.pos.getX() - origin.getX();
                    double dz = this.pos.getZ() - origin.getZ();
                    int[] b = spreader.bounds;
                    boolean outside = b != null && (this.pos.getX() < b[0] || this.pos.getZ() < b[1] || this.pos.getX() > b[2] || this.pos.getZ() > b[3]);
                    if (dx * dx + dz * dz >= 15.0 * 15.0 || outside) {
                        this.charge = 0;
                        return;
                    }
                }
                state = world.getBlockState(next);
            }
            if (state.getBlock() instanceof SculkBehaviour) this.facings = BlockSculkVein.faceSet(state);
            this.decayDelay = behaviour.updateDecayDelay(this.decayDelay);
            this.updateDelay = behaviour.getSculkSpreadDelay();
        }

        void mergeWith(ChargeCursor other) {
            this.charge += other.charge;
            other.charge = 0;
            this.updateDelay = Math.min(this.updateDelay, other.updateDelay);
        }

        @Nullable
        private static BlockPos validMovementPos(World world, BlockPos pos, Random random) {
            List<Vec3i> offsets = new ArrayList<>(NON_CORNER_NEIGHBOURS);
            Collections.shuffle(offsets, random);
            BlockPos found = pos;
            for (Vec3i offset : offsets) {
                BlockPos at = pos.add(offset);
                IBlockState state = world.getBlockState(at);
                if (state.getBlock() instanceof SculkBehaviour && isMovementUnobstructed(world, pos, at)) {
                    found = at;
                    if (BlockSculkVein.hasSubstrateAccess(world, state, at)) break;
                }
            }
            return found.equals(pos) ? null : found;
        }

        private static boolean isMovementUnobstructed(World world, BlockPos from, BlockPos to) {
            if (manhattan(from, to) == 1) return true;
            BlockPos d = to.subtract(from);
            EnumFacing x = d.getX() < 0 ? EnumFacing.WEST : EnumFacing.EAST;
            EnumFacing y = d.getY() < 0 ? EnumFacing.DOWN : EnumFacing.UP;
            EnumFacing z = d.getZ() < 0 ? EnumFacing.NORTH : EnumFacing.SOUTH;
            if (d.getX() == 0) return isUnobstructed(world, from, y) || isUnobstructed(world, from, z);
            if (d.getY() == 0) return isUnobstructed(world, from, x) || isUnobstructed(world, from, z);
            return isUnobstructed(world, from, x) || isUnobstructed(world, from, y);
        }

        private static boolean isUnobstructed(World world, BlockPos pos, EnumFacing direction) {
            BlockPos at = pos.offset(direction);
            return world.getBlockState(at).getBlockFaceShape(world, at, direction.getOpposite()) != BlockFaceShape.SOLID;
        }
    }

    static int manhattan(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY()) + Math.abs(a.getZ() - b.getZ());
    }
}
