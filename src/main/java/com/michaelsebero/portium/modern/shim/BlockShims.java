package com.michaelsebero.portium.modern.shim;

import com.michaelsebero.portium.modern.adapter.IModernBlock;
import com.michaelsebero.portium.modern.adapter.ModernBlockBed;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import com.michaelsebero.portium.modern.mc.item.BlockItemUseContext;
import com.michaelsebero.portium.modern.mc.util.IItemProvider;
import com.michaelsebero.portium.modern.mc.util.math.shapes.VoxelShape;
import com.michaelsebero.portium.modern.mc.util.math.shapes.VoxelShapes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** 1.13's block APIs on 1.12 blocks. */
public final class BlockShims {

    /** Properties of a 1.13 block whose 1.12 constructor is running on this thread. */
    private static final ThreadLocal<Block$Properties> PENDING = new ThreadLocal<>();

    /**
     * For {@code new Block(Properties)}, which becomes 1.12's {@code new Block(Material, MapColor)}: the material, and
     * the properties set aside for the constructor to apply when it finishes.
     */
    public static Material material(Block$Properties properties) {
        PENDING.set(properties);
        return properties.getMaterial();
    }

    public static MapColor mapColor(Block$Properties properties) {
        return properties.getMapColor();
    }

    /** The properties set aside for the block being made, if it's a 1.13 block; clears them. */
    @Nullable
    public static Block$Properties takePending() {
        Block$Properties properties = PENDING.get();
        PENDING.remove();
        return properties;
    }

    // Methods 1.13 code calls on any block: a 1.13 mod's block answers itself, 1.12's blocks through 1.12's methods.

    public static int getStateId(IBlockState state) {
        return Block.getStateId(state);
    }

    public static IItemProvider getItemDropped(Block block, IBlockState state, World world, BlockPos pos, int fortune) {
        return (IItemProvider) block.getItemDropped(state, world.rand, fortune);
    }

    /** 1.16's {@code Block.hasSolidSideOnTop(world, pos)}: whether the block there has a solid top face. */
    public static boolean hasSolidSideOnTop(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
        net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
        return state.getBlockFaceShape(world, pos, net.minecraft.util.EnumFacing.UP) == net.minecraft.block.state.BlockFaceShape.SOLID;
    }

    /** 1.16's {@code Block.hasEnoughSolidSide(world, pos, side)}: whether the block's face on that side is solid enough to hang or stand on. */
    public static boolean hasEnoughSolidSide(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos, net.minecraft.util.EnumFacing side) {
        net.minecraft.block.state.BlockFaceShape shape = world.getBlockState(pos).getBlockFaceShape(world, pos, side);
        return shape == net.minecraft.block.state.BlockFaceShape.SOLID || shape == net.minecraft.block.state.BlockFaceShape.CENTER
                || shape == net.minecraft.block.state.BlockFaceShape.CENTER_BIG || shape == net.minecraft.block.state.BlockFaceShape.MIDDLE_POLE_THICK;
    }

    /** 1.13's {@code Block.makeCuboidShape}: a box in sixteenths of a block. */
    public static VoxelShape makeCuboidShape(double x1, double y1, double z1, double x2, double y2, double z2) {
        return VoxelShapes.create(x1 / 16.0D, y1 / 16.0D, z1 / 16.0D, x2 / 16.0D, y2 / 16.0D, z2 / 16.0D);
    }

    @SuppressWarnings("deprecation")
    public static VoxelShape getShape(Block block, IBlockState state, IBlockAccess world, BlockPos pos) {
        if (block instanceof IModernBlock) return ((IModernBlock) block).getShape(state, world, pos);
        // 1.12 gives air and liquids a full bounding box they don't have (nothing selects them); 1.13+ shapes are empty.
        if (state.getMaterial() == net.minecraft.block.material.Material.AIR || state.getMaterial().isLiquid()) return VoxelShapes.empty();
        return VoxelShapes.create(asStateOf(block, state).getBoundingBox(world, pos));
    }

    /**
     * A state of {@code block} like a state of another block. Newer code asks a vanilla block for the shape of its
     * own block's state (Create's analog lever asks the lever), which works in 1.13+ as both read the same properties;
     * 1.12's state would ask its own block back. Properties of the same name are copied by value name, and 1.13's
     * face and facing (floor, wall, ceiling) become 1.12's lever and button orientations.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static IBlockState asStateOf(Block block, IBlockState state) {
        if (state.getBlock() == block) return state;
        java.util.Map<String, String> values = new java.util.HashMap<>();
        for (java.util.Map.Entry<net.minecraft.block.properties.IProperty<?>, Comparable<?>> entry : state.getProperties().entrySet()) {
            values.put(entry.getKey().getName(), ((net.minecraft.block.properties.IProperty) entry.getKey()).getName(entry.getValue()));
        }
        String face = values.get("face");
        String facing = values.get("facing");
        if (face != null && facing != null) {
            boolean alongZ = "north".equals(facing) || "south".equals(facing);
            if (block instanceof net.minecraft.block.BlockLever) {
                if ("floor".equals(face)) values.put("facing", alongZ ? "up_z" : "up_x");
                else if ("ceiling".equals(face)) values.put("facing", alongZ ? "down_z" : "down_x");
            } else if ("floor".equals(face)) {
                values.put("facing", "up");
            } else if ("ceiling".equals(face)) {
                values.put("facing", "down");
            }
        }
        IBlockState result = block.getDefaultState();
        for (net.minecraft.block.properties.IProperty property : result.getPropertyKeys()) {
            String value = values.get(property.getName());
            if (value == null) continue;
            com.google.common.base.Optional parsed = property.parseValue(value);
            if (parsed.isPresent()) result = result.withProperty(property, (Comparable) parsed.get());
        }
        return result;
    }

    public static ItemStack getItem(Block block, IBlockAccess world, BlockPos pos, IBlockState state) {
        if (block instanceof IModernBlock) return ((IModernBlock) block).getItem(world, pos, state);
        return world instanceof World ? block.getItem((World) world, pos, state) : new ItemStack(block);
    }

    /** 1.13 beds are one block per colour; 1.12's one bed block is red when asked. */
    public static EnumDyeColor getBedColor(BlockBed bed) {
        return bed instanceof ModernBlockBed ? ((ModernBlockBed) bed).getColor() : EnumDyeColor.RED;
    }

    public static void dropBlockAsItem(IBlockState state, World world, BlockPos pos, int fortune) {
        state.getBlock().dropBlockAsItem(world, pos, state, fortune);
    }

    public static boolean isReplaceable(IBlockState state, BlockItemUseContext context) {
        return state.getBlock().isReplaceable(context.getWorld(), context.getPos());
    }

    public static boolean isValidPosition(IBlockState state, IBlockAccess world, BlockPos pos) {
        Block block = state.getBlock();
        if (block instanceof IModernBlock) return ((IModernBlock) block).isValidPosition(state, world, pos);
        return !(world instanceof World) || block.canPlaceBlockAt((World) world, pos);
    }

    /** 1.13's {@code with}, which returns its state type erased; 1.12's {@code withProperty}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object with(IBlockState state, IProperty property, Comparable value) {
        return state.withProperty(property, value);
    }

    /** Forge 1.13's pick block takes a block reader ({@code IBlockAccess} on 1.12) where 1.12's takes a world. */
    public static ItemStack getPickBlock(Block block, IBlockState state, RayTraceResult target, IBlockAccess world, BlockPos pos, EntityPlayer player) {
        return block.getPickBlock(state, target, world instanceof World ? (World) world : player != null ? player.world : null, pos, player);
    }

    private BlockShims() {}

    // Forge 1.13's block state methods, which Forge 1.12 has on the block.

    public static boolean isAir(IBlockState state) {
        return state.getMaterial() == net.minecraft.block.material.Material.AIR;
    }

    public static boolean isAir(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getBlock().isAir(state, world, pos);
    }

    public static boolean canBeConnectedTo(IBlockState state, IBlockAccess world, BlockPos pos, net.minecraft.util.EnumFacing facing) {
        return state.getBlock().canBeConnectedTo(world, pos, facing);
    }

    public static boolean hasTileEntity(IBlockState state) {
        return state.getBlock().hasTileEntity(state);
    }

    /** 1.13's {@code has}: whether the state has a property. */
    public static boolean has(IBlockState state, IProperty<?> property) {
        return state.getPropertyKeys().contains(property);
    }

    /** 1.13's {@code ITileEntityProvider.createNewTileEntity(IBlockReader)} on any provider. */
    @Nullable
    public static net.minecraft.tileentity.TileEntity createNewTileEntity(net.minecraft.block.ITileEntityProvider provider, IBlockAccess world) {
        if (provider instanceof IModernBlock) return ((IModernBlock) provider).createNewTileEntity(world);
        return provider.createNewTileEntity(world instanceof World ? (World) world : null, 0);
    }

    // 1.13's block state defaults whose 1.13 bodies read Block fields 1.12 doesn't have.

    public static int getOpacity(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getLightOpacity(world, pos);
    }

    public static boolean propagatesSkylightDown(IBlockState state, IBlockAccess world, BlockPos pos) {
        net.minecraft.block.Block block = state.getBlock();
        // By the opacity, unless that asks this again (Immersive Engineering's 1.16 getOpacity does, and went round
        // until the stack ran out): then by the shape, as 1.13+'s default.
        if (!(block instanceof com.michaelsebero.portium.modern.adapter.IModernBlock) || !SKYLIGHT_ASKED.get()[0]) {
            boolean[] asked = SKYLIGHT_ASKED.get();
            boolean outer = asked[0];
            asked[0] = true;
            try {
                return state.getLightOpacity(world, pos) == 0;
            } finally {
                asked[0] = outer;
            }
        }
        {
            com.michaelsebero.portium.modern.mc.util.math.shapes.VoxelShape shape;
            try {
                shape = ((com.michaelsebero.portium.modern.adapter.IModernBlock) block).getShape(state, world, pos);
            } catch (RuntimeException e) {
                shape = null;
            }
            return shape == null || !shape.isFullCube();
        }
    }

    private static final ThreadLocal<boolean[]> SKYLIGHT_ASKED = ThreadLocal.withInitial(() -> new boolean[1]);


    public static boolean isSolid(IBlockState state) {
        return state.isOpaqueCube();
    }

    public static boolean isSolid(Block block, IBlockState state) {
        return state.isOpaqueCube();
    }

    /** 1.12 doesn't cache opacity per state, so none varies in 1.13's sense. */
    public static boolean isVariableOpacity(Block block) {
        return false;
    }

    public static VoxelShape getCollisionShape(Block block, IBlockState state, IBlockAccess world, BlockPos pos) {
        if (block instanceof IModernBlock) return ((IModernBlock) block).getCollisionShape(state, world, pos);
        net.minecraft.util.math.AxisAlignedBB box = asStateOf(block, state).getCollisionBoundingBox(world, pos);
        return box == null ? VoxelShapes.empty() : VoxelShapes.create(box);
    }

    public static VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return getCollisionShape(state.getBlock(), state, world, pos);
    }

    public static com.google.common.collect.ImmutableMap<IProperty<?>, Comparable<?>> getValues(IBlockState state) {
        return state.getProperties();
    }

    /**
     * 1.13's {@code getBlockState} from a world: the whole state, as 1.13 keeps it. 1.12 keeps some properties out of
     * the world (a door's hinge on its lower half, a fence's connections) and works them out in {@code getActualState}.
     */
    public static IBlockState getActualBlockState(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        try {
            return state.getActualState(world, pos);
        } catch (RuntimeException e) {
            return state;
        }
    }

    /**
     * A block class's Forge 1.16 {@code createTileEntity(state, reader)} (as translated), or null if it has none: see
     * MixinBlock's createTileEntity.
     */
    public static final ClassValue<java.lang.invoke.MethodHandle> MODERN_TILE_ENTITY = new ClassValue<java.lang.invoke.MethodHandle>() {
        @Override
        protected java.lang.invoke.MethodHandle computeValue(Class<?> type) {
            try {
                java.lang.reflect.Method method = type.getMethod("createTileEntity", net.minecraft.block.state.IBlockState.class, net.minecraft.world.IBlockAccess.class);
                if (!net.minecraft.tileentity.TileEntity.class.isAssignableFrom(method.getReturnType())) return null;
                return java.lang.invoke.MethodHandles.publicLookup().unreflect(method)
                        .asType(java.lang.invoke.MethodType.methodType(net.minecraft.tileentity.TileEntity.class, net.minecraft.block.Block.class,
                                net.minecraft.block.state.IBlockState.class, net.minecraft.world.IBlockAccess.class));
            } catch (NoSuchMethodException | IllegalAccessException | RuntimeException e) {
                return null;
            }
        }
    };
}
