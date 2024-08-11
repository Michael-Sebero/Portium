package com.michaelsebero.portium.block.sculk;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import javax.annotation.Nullable;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import com.michaelsebero.portium.init.PortiumSounds;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The sculk vein (1.19, a MultifaceBlock and SculkBehaviour): veins on any of a block's six faces, laid by sculk
 * spreading, turning the blocks they cover into sculk when a charge reaches them. Stored as glow lichen is
 * ({@link com.michaelsebero.portium.block.caves.BlockGlowLichen}): four blocks for the ceiling and floor faces, the
 * sides in metadata; one item. Silk touch drops one per face. 1.12 has no waterlogging, so veins replace water.
 */
public class BlockSculkVein extends Block implements SculkBehaviour {

    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    private static final PropertyBool[] SIDES = {NORTH, EAST, SOUTH, WEST};
    private static final EnumFacing[] SIDE_FACINGS = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};
    /** none, up, down, up and down. */
    public static final BlockSculkVein[] VARIANTS = new BlockSculkVein[4];

    private final boolean up, down;

    public BlockSculkVein(int variant) {
        super(Material.VINE, MapColor.BLACK);
        this.up = (variant & 1) != 0;
        this.down = (variant & 2) != 0;
        VARIANTS[variant] = this;
        this.setHardness(0.2F);
        this.setSoundType(PortiumSoundTypes.SCULK_VEIN);
        if (variant == 0) this.setCreativeTab(net.minecraft.creativetab.CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(NORTH, false).withProperty(EAST, false).withProperty(SOUTH, false)
                .withProperty(WEST, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, NORTH, EAST, SOUTH, WEST);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        IBlockState state = this.getDefaultState();
        for (int i = 0; i < 4; i++) state = state.withProperty(SIDES[i], (meta & (1 << i)) != 0);
        return state;
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int meta = 0;
        for (int i = 0; i < 4; i++) if (state.getValue(SIDES[i])) meta |= 1 << i;
        return meta;
    }

    // ---- Faces ----

    public static boolean isVein(IBlockState state) {
        return state.getBlock() instanceof BlockSculkVein;
    }

    public static List<EnumFacing> faces(IBlockState state) {
        if (!isVein(state)) return Collections.emptyList();
        BlockSculkVein block = (BlockSculkVein) state.getBlock();
        List<EnumFacing> faces = new ArrayList<>(6);
        if (block.up) faces.add(EnumFacing.UP);
        if (block.down) faces.add(EnumFacing.DOWN);
        for (int i = 0; i < 4; i++) if (state.getValue(SIDES[i])) faces.add(SIDE_FACINGS[i]);
        return faces;
    }

    /** MultifaceBlock.availableFaces: the faces as a set (empty for any other block). */
    public static Set<EnumFacing> faceSet(IBlockState state) {
        Set<EnumFacing> set = EnumSet.noneOf(EnumFacing.class);
        set.addAll(faces(state));
        return set;
    }

    public static boolean hasFace(IBlockState state, EnumFacing face) {
        return faces(state).contains(face);
    }

    public static IBlockState withFaces(Collection<EnumFacing> faces) {
        if (faces.isEmpty() || VARIANTS[0] == null) return Blocks.AIR.getDefaultState();
        int variant = (faces.contains(EnumFacing.UP) ? 1 : 0) | (faces.contains(EnumFacing.DOWN) ? 2 : 0);
        IBlockState state = VARIANTS[variant].getDefaultState();
        for (int i = 0; i < 4; i++) state = state.withProperty(SIDES[i], faces.contains(SIDE_FACINGS[i]));
        return state;
    }

    /** MultifaceBlock.canAttachTo: the neighbour on that side has a full face toward this cell. */
    public static boolean canAttach(IBlockAccess world, BlockPos pos, EnumFacing face) {
        BlockPos next = pos.offset(face);
        return world.getBlockState(next).getBlockFaceShape(world, next, face.getOpposite()) == BlockFaceShape.SOLID;
    }

    /** Adds a face to the veins (or air) at {@code pos}, if it can attach there. */
    public static boolean addFace(World world, BlockPos pos, EnumFacing face, int flags) {
        IBlockState state = world.getBlockState(pos);
        boolean vein = isVein(state);
        if (!vein && !state.getBlock().isAir(state, world, pos)) return false;
        if (vein && hasFace(state, face)) return false;
        if (!canAttach(world, pos, face)) return false;
        List<EnumFacing> faces = new ArrayList<>(faces(state));
        faces.add(face);
        return world.setBlockState(pos, withFaces(faces), flags);
    }

    /** SculkVeinBlock.regrow: veins on those of the faces that can hold them. */
    public static boolean regrow(World world, BlockPos pos, Collection<EnumFacing> facings) {
        List<EnumFacing> faces = new ArrayList<>();
        for (EnumFacing face : facings) if (canAttach(world, pos, face)) faces.add(face);
        if (faces.isEmpty()) return false;
        world.setBlockState(pos, withFaces(faces), 3);
        return true;
    }

    public static boolean hasSubstrateAccess(World world, IBlockState state, BlockPos pos) {
        if (!isVein(state)) return false;
        for (EnumFacing face : faces(state)) {
            if (SculkSpreader.isReplaceable(world.getBlockState(pos.offset(face)), false)) return true;
        }
        return false;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        List<EnumFacing> faces = new ArrayList<>(faces(state));
        if (faces.removeIf(face -> !canAttach(world, pos, face))) world.setBlockState(pos, withFaces(faces), 2);
    }

    // ---- MultifaceSpreader, with SculkVeinBlock's spreader config ----

    /**
     * Spreads veins from every face of the state (any face, for a block that is not veins) toward every direction:
     * the number of new faces. {@code samePosition}: only within the cell itself (SculkVeinBlock's sameSpaceSpreader).
     */
    public static long spreadAll(IBlockState state, World world, BlockPos pos, boolean worldGen, boolean samePosition) {
        if (VARIANTS[0] == null) return 0;
        long count = 0;
        for (EnumFacing face : EnumFacing.values()) {
            if (!canSpreadFrom(state, face)) continue;
            for (EnumFacing direction : EnumFacing.values()) {
                Object[] target = spreadTarget(state, world, pos, face, direction, samePosition);
                if (target != null && place(world, (BlockPos) target[0], (EnumFacing) target[1])) count++;
            }
        }
        return count;
    }

    /** MultifaceSpreader.spreadFromRandomFaceTowardRandomDirection: one new face, tried in a random order. */
    public static boolean spreadFromRandomFace(World world, BlockPos pos, IBlockState state, Random random) {
        List<EnumFacing> faces = new ArrayList<>();
        Collections.addAll(faces, EnumFacing.values());
        Collections.shuffle(faces, random);
        for (EnumFacing face : faces) {
            if (!canSpreadFrom(state, face)) continue;
            List<EnumFacing> directions = new ArrayList<>();
            Collections.addAll(directions, EnumFacing.values());
            Collections.shuffle(directions, random);
            for (EnumFacing direction : directions) {
                Object[] target = spreadTarget(state, world, pos, face, direction, false);
                if (target != null && place(world, (BlockPos) target[0], (EnumFacing) target[1])) return true;
            }
        }
        return false;
    }

    private static boolean canSpreadFrom(IBlockState state, EnumFacing face) {
        return !isVein(state) || hasFace(state, face);
    }

    /** {pos, face} of the first spread kind that can take a vein, or null. */
    @Nullable
    private static Object[] spreadTarget(IBlockState state, World world, BlockPos pos, EnumFacing face, EnumFacing direction, boolean samePosition) {
        if (direction.getAxis() == face.getAxis()) return null;
        if (isVein(state) && (!hasFace(state, face) || hasFace(state, direction))) return null;
        Object[][] kinds = samePosition ? new Object[][] {{pos, direction}}
                : new Object[][] {{pos, direction}, {pos.offset(direction), face}, {pos.offset(direction).offset(face), direction.getOpposite()}};
        for (Object[] kind : kinds) {
            if (canSpreadInto(world, pos, (BlockPos) kind[0], (EnumFacing) kind[1])) return kind;
        }
        return null;
    }

    private static boolean canSpreadInto(World world, BlockPos from, BlockPos to, EnumFacing face) {
        IBlockState state = world.getBlockState(to);
        return stateCanBeReplaced(world, from, to, face, state) && isValidStateForPlacement(world, state, to, face);
    }

    private static boolean stateCanBeReplaced(World world, BlockPos from, BlockPos to, EnumFacing face, IBlockState state) {
        Block behind = world.getBlockState(to.offset(face)).getBlock();
        if (behind == PortiumBlocks.SCULK || behind == PortiumBlocks.SCULK_CATALYST || behind == Blocks.PISTON_EXTENSION) return false;
        if (SculkSpreader.manhattan(from, to) == 2) {
            BlockPos corner = from.offset(face.getOpposite());
            if (world.getBlockState(corner).getBlockFaceShape(world, corner, face) == BlockFaceShape.SOLID) return false;
        }
        Material material = state.getMaterial();
        if (material.isLiquid() && material != Material.WATER) return false;
        if (material == Material.FIRE) return false;
        if (state.getBlock().isReplaceable(world, to)) return true;
        return state.getBlock().isAir(state, world, to) || isVein(state);
    }

    private static boolean isValidStateForPlacement(World world, IBlockState state, BlockPos pos, EnumFacing face) {
        return (!isVein(state) || !hasFace(state, face)) && canAttach(world, pos, face);
    }

    private static boolean place(World world, BlockPos pos, EnumFacing face) {
        IBlockState state = world.getBlockState(pos);
        if (!isValidStateForPlacement(world, state, pos, face)) return false;
        List<EnumFacing> faces = new ArrayList<>(faces(state));
        faces.add(face);
        return world.setBlockState(pos, withFaces(faces), 2);
    }

    // ---- SculkBehaviour ----

    @Override
    public void onDischarged(World world, IBlockState state, BlockPos pos, Random random) {
        if (!isVein(state)) return;
        List<EnumFacing> faces = new ArrayList<>(faces(state));
        boolean changed = faces.removeIf(face -> world.getBlockState(pos.offset(face)).getBlock() == PortiumBlocks.SCULK);
        if (changed) world.setBlockState(pos, withFaces(faces), 3);
    }

    @Override
    public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, World world, BlockPos origin, Random random, SculkSpreader spreader, boolean spread) {
        if (spread && this.attemptPlaceSculk(spreader, world, cursor.getPos(), random)) return cursor.getCharge() - 1;
        return random.nextInt(spreader.chargeDecayRate()) == 0 ? (int) Math.floor(cursor.getCharge() * 0.5F) : cursor.getCharge();
    }

    private boolean attemptPlaceSculk(SculkSpreader spreader, World world, BlockPos pos, Random random) {
        if (PortiumBlocks.SCULK == null) return false;
        IBlockState state = world.getBlockState(pos);
        List<EnumFacing> directions = new ArrayList<>();
        Collections.addAll(directions, EnumFacing.values());
        Collections.shuffle(directions, random);
        for (EnumFacing direction : directions) {
            if (!hasFace(state, direction)) continue;
            BlockPos at = pos.offset(direction);
            if (!spreader.replaceable(world.getBlockState(at))) continue;
            IBlockState sculk = PortiumBlocks.SCULK.getDefaultState();
            world.setBlockState(at, sculk, 3);
            if (!spreader.isWorldGeneration()) world.playSound(null, at, PortiumSounds.BLOCK_SCULK_SPREAD, SoundCategory.BLOCKS, 1.0F, 1.0F);
            spreadAll(sculk, world, at, spreader.isWorldGeneration(), false);
            EnumFacing back = direction.getOpposite();
            for (EnumFacing other : EnumFacing.values()) {
                if (other == back) continue;
                BlockPos next = at.offset(other);
                IBlockState there = world.getBlockState(next);
                if (isVein(there)) this.onDischarged(world, there, next, random);
            }
            return true;
        }
        return false;
    }

    // ---- Shape and drawing ----

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        AxisAlignedBB box = null;
        double t = 1 / 16.0;
        for (EnumFacing face : faces(state)) {
            AxisAlignedBB part;
            switch (face) {
                case UP: part = new AxisAlignedBB(0, 1 - t, 0, 1, 1, 1); break;
                case DOWN: part = new AxisAlignedBB(0, 0, 0, 1, t, 1); break;
                case NORTH: part = new AxisAlignedBB(0, 0, 0, 1, 1, t); break;
                case SOUTH: part = new AxisAlignedBB(0, 0, 1 - t, 1, 1, 1); break;
                case WEST: part = new AxisAlignedBB(0, 0, 0, t, 1, 1); break;
                default: part = new AxisAlignedBB(1 - t, 0, 0, 1, 1, 1);
            }
            box = box == null ? part : box.union(part);
        }
        return box == null ? FULL_BLOCK_AABB : box;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    // ---- Drops: silk touch only, one per face ----

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, @Nullable net.minecraft.tileentity.TileEntity te, ItemStack tool) {
        if (net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(net.minecraft.init.Enchantments.SILK_TOUCH, tool) > 0 && !world.isRemote) {
            player.addStat(net.minecraft.stats.StatList.getBlockStats(this));
            player.addExhaustion(0.005F);
            spawnAsEntity(world, pos, new ItemStack(VARIANTS[0], faces(state).size()));
            return;
        }
        super.harvestBlock(world, player, pos, state, te, tool);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {}

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(VARIANTS[0]);
    }
}
