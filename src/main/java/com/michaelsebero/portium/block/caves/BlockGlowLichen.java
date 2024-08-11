package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Glow lichen (1.17, a MultifaceBlock): lichen on any of a block's six faces, giving light 7, spread by bone meal,
 * dropped (one per face) only to shears. 1.12's metadata holds four faces, so the ceiling and floor faces pick one of
 * four blocks ({@link #VARIANTS}: none, up, down, both) and the four sides are its metadata; all share one item.
 */
public class BlockGlowLichen extends Block implements IShearable, IGrowable {

    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    private static final PropertyBool[] SIDES = {NORTH, EAST, SOUTH, WEST};
    private static final EnumFacing[] SIDE_FACINGS = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};
    /** none, up, down, up and down. */
    public static final BlockGlowLichen[] VARIANTS = new BlockGlowLichen[4];

    private final boolean up, down;

    public BlockGlowLichen(int variant) {
        super(Material.VINE, MapColor.CYAN);
        this.up = (variant & 1) != 0;
        this.down = (variant & 2) != 0;
        VARIANTS[variant] = this;
        this.setHardness(0.2F);
        this.setSoundType(PortiumSoundTypes.GLOW_LICHEN);
        this.setLightLevel(7 / 15.0F);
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

    /** The faces a lichen state covers. */
    public static List<EnumFacing> faces(IBlockState state) {
        if (!(state.getBlock() instanceof BlockGlowLichen)) return Collections.emptyList();
        BlockGlowLichen block = (BlockGlowLichen) state.getBlock();
        List<EnumFacing> faces = new ArrayList<>(6);
        if (block.up) faces.add(EnumFacing.UP);
        if (block.down) faces.add(EnumFacing.DOWN);
        for (int i = 0; i < 4; i++) if (state.getValue(SIDES[i])) faces.add(SIDE_FACINGS[i]);
        return faces;
    }

    public static boolean hasFace(IBlockState state, EnumFacing face) {
        return faces(state).contains(face);
    }

    /** The lichen state with exactly these faces, or air for none. */
    public static IBlockState withFaces(List<EnumFacing> faces) {
        if (faces.isEmpty()) return net.minecraft.init.Blocks.AIR.getDefaultState();
        int variant = (faces.contains(EnumFacing.UP) ? 1 : 0) | (faces.contains(EnumFacing.DOWN) ? 2 : 0);
        IBlockState state = VARIANTS[variant].getDefaultState();
        for (int i = 0; i < 4; i++) state = state.withProperty(SIDES[i], faces.contains(SIDE_FACINGS[i]));
        return state;
    }

    /** Whether lichen at {@code pos} can grow on its {@code face} side (the neighbour there has a full face). */
    public static boolean canAttach(IBlockAccess world, BlockPos pos, EnumFacing face) {
        BlockPos next = pos.offset(face);
        IBlockState state = world.getBlockState(next);
        return state.getBlockFaceShape(world, next, face.getOpposite()) == BlockFaceShape.SOLID;
    }

    /** Adds a face to the lichen (or air, or water-free replaceable plant) at {@code pos}, if it can attach there. */
    public static boolean addFace(World world, BlockPos pos, EnumFacing face, int flags) {
        IBlockState state = world.getBlockState(pos);
        boolean lichen = state.getBlock() instanceof BlockGlowLichen;
        if (!lichen && !state.getBlock().isAir(state, world, pos)) return false;
        if (lichen && hasFace(state, face)) return false;
        if (!canAttach(world, pos, face)) return false;
        List<EnumFacing> faces = new ArrayList<>(faces(state));
        faces.add(face);
        return world.setBlockState(pos, withFaces(faces), flags);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        List<EnumFacing> faces = new ArrayList<>(faces(state));
        if (faces.removeIf(face -> !canAttach(world, pos, face))) world.setBlockState(pos, withFaces(faces), 2);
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

    // ---- Drops ----

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    public boolean isShearable(ItemStack item, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public NonNullList<ItemStack> onSheared(ItemStack item, IBlockAccess world, BlockPos pos, int fortune) {
        return NonNullList.withSize(1, new ItemStack(VARIANTS[0], faces(world.getBlockState(pos)).size()));
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(VARIANTS[0]);
    }

    // ---- Bone meal: MultifaceBlock's spreading ----

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        for (EnumFacing face : faces(state)) {
            for (EnumFacing direction : EnumFacing.values()) {
                if (direction.getAxis() != face.getAxis() && spreadTarget(world, pos, face, direction) != null) return true;
            }
        }
        return false;
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        spreadFromRandomFace(world, pos, state, random);
    }

    /** Spreads from a random face toward a random direction (tried in a random order): true if it spread. */
    public static boolean spreadFromRandomFace(World world, BlockPos pos, IBlockState state, Random random) {
        List<EnumFacing> faces = new ArrayList<>(faces(state));
        Collections.shuffle(faces, random);
        for (EnumFacing face : faces) {
            List<EnumFacing> directions = new ArrayList<>();
            Collections.addAll(directions, EnumFacing.values());
            Collections.shuffle(directions, random);
            for (EnumFacing direction : directions) {
                if (direction.getAxis() == face.getAxis()) continue;
                Object[] target = spreadTarget(world, pos, face, direction);
                if (target != null) return addFace(world, (BlockPos) target[0], (EnumFacing) target[1], 2);
            }
        }
        return false;
    }

    /** 1.18's three spread kinds in order: the same block, the same plane, around the corner. {pos, face} or null. */
    @Nullable
    private static Object[] spreadTarget(World world, BlockPos pos, EnumFacing face, EnumFacing direction) {
        Object[][] candidates = {{pos, direction}, {pos.offset(direction), face}, {pos.offset(direction).offset(face), direction.getOpposite()}};
        for (Object[] candidate : candidates) {
            BlockPos at = (BlockPos) candidate[0];
            EnumFacing attach = (EnumFacing) candidate[1];
            IBlockState there = world.getBlockState(at);
            boolean open = there.getBlock().isAir(there, world, at) || there.getBlock() instanceof BlockGlowLichen && !hasFace(there, attach);
            if (open && canAttach(world, at, attach)) return candidate;
        }
        return null;
    }
}
