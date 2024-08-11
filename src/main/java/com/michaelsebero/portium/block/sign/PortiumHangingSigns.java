package com.michaelsebero.portium.block.sign;

import java.util.Random;

import javax.annotation.Nullable;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.tile.TileEntityHangingSign;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSign;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/**
 * 1.20's hanging signs: from a ceiling (CeilingHangingSignBlock, 16 turns; whether its chains meet in a V, "attached",
 * is kept by the tile entity, as 1.12's 16 meta values go to the turn) and from a wall (WallHangingSignBlock: a plank
 * along the wall, held up by a block at either end). Both are drawn by {@code TileEntityHangingSignRenderer} from
 * {@code textures/entity/signs/hanging/<wood>.png} and edited as 1.12's signs.
 */
public final class PortiumHangingSigns {

    /** A hanging sign: its wood (texture, item) and whether its block is one of the two kinds. */
    public interface Hanging extends IPortiumSign {

        String wood();

        /** The turn drawn, in degrees (RotationSegment.convertToDegrees / Direction.toYRot). */
        float yRotation(IBlockState state);
    }

    public static final class Ceiling extends BlockSign implements Hanging {

        public static final PropertyInteger ROTATION = PropertyInteger.create("rotation", 0, 15);
        private static final AxisAlignedBB SHAPE = new AxisAlignedBB(3 / 16.0, 0, 3 / 16.0, 13 / 16.0, 1, 13 / 16.0);
        private static final AxisAlignedBB SHAPE_NS = new AxisAlignedBB(1 / 16.0, 0, 7 / 16.0, 15 / 16.0, 10 / 16.0, 9 / 16.0);
        private static final AxisAlignedBB SHAPE_EW = new AxisAlignedBB(7 / 16.0, 0, 1 / 16.0, 9 / 16.0, 10 / 16.0, 15 / 16.0);

        private final String wood;

        public Ceiling(String wood, SoundType sound) {
            this.wood = wood;
            this.setHardness(1.0F);
            this.setSoundType(sound);
            this.disableStats();
            this.setDefaultState(this.blockState.getBaseState().withProperty(ROTATION, 0));
        }

        @Override
        public String wood() {
            return this.wood;
        }

        @Override
        public float yRotation(IBlockState state) {
            return state.getValue(ROTATION) * 22.5F;
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, ROTATION);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return this.getDefaultState().withProperty(ROTATION, meta & 15);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(ROTATION);
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            switch (state.getValue(ROTATION)) {
                case 0: case 8: return SHAPE_NS;
                case 4: case 12: return SHAPE_EW;
                default: return SHAPE;
            }
        }

        /** CeilingHangingSignBlock.canSurvive: the block above holds it up at its centre. */
        public static boolean canHangFrom(IBlockAccess world, BlockPos pos) {
            BlockPos above = pos.up();
            IBlockState state = world.getBlockState(above);
            if (state.getBlock() instanceof Ceiling) return true;
            BlockFaceShape shape = state.getBlockFaceShape(world, above, EnumFacing.DOWN);
            return shape == BlockFaceShape.SOLID || shape == BlockFaceShape.CENTER || shape == BlockFaceShape.CENTER_BIG
                    || shape == BlockFaceShape.MIDDLE_POLE || shape == BlockFaceShape.MIDDLE_POLE_THICK || shape == BlockFaceShape.CENTER_SMALL
                    || shape == BlockFaceShape.MIDDLE_POLE_THIN && state.getBlock() != net.minecraft.init.Blocks.IRON_BARS
                    || state.getBlock() == net.minecraft.init.Blocks.IRON_BARS;
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return world.getBlockState(pos).getBlock().isReplaceable(world, pos) && canHangFrom(world, pos);
        }

        @Override
        public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
            if (!canHangFrom(world, pos)) {
                this.dropBlockAsItem(world, pos, state, 0);
                world.setBlockToAir(pos);
            }
            super.neighborChanged(state, world, pos, block, from);
        }

        @Override
        public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
            return face == EnumFacing.DOWN ? BlockFaceShape.CENTER_SMALL : BlockFaceShape.UNDEFINED;
        }

        @Override
        public IBlockState withRotation(IBlockState state, Rotation rotation) {
            return state.withProperty(ROTATION, rotation.rotate(state.getValue(ROTATION), 16));
        }

        @Override
        public IBlockState withMirror(IBlockState state, Mirror mirror) {
            return state.withProperty(ROTATION, mirror.mirrorRotation(state.getValue(ROTATION), 16));
        }

        @Override
        public ResourceLocation getSignTexture() {
            return texture(this.wood);
        }

        @Override
        public Item getSignItem() {
            return item(this.wood);
        }

        @Override
        public TileEntity createNewTileEntity(World world, int meta) {
            return new TileEntityHangingSign();
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return this.getSignItem();
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(this.getSignItem());
        }
    }

    public static final class Wall extends BlockSign implements Hanging {

        public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
        private static final AxisAlignedBB PLANK_NS = new AxisAlignedBB(0, 14 / 16.0, 6 / 16.0, 1, 1, 10 / 16.0);
        private static final AxisAlignedBB PLANK_EW = new AxisAlignedBB(6 / 16.0, 14 / 16.0, 0, 10 / 16.0, 1, 1);
        private static final AxisAlignedBB SHAPE_NS = new AxisAlignedBB(0, 0, 6 / 16.0, 1, 1, 10 / 16.0);
        private static final AxisAlignedBB SHAPE_EW = new AxisAlignedBB(6 / 16.0, 0, 0, 10 / 16.0, 1, 1);

        private final String wood;

        public Wall(String wood, SoundType sound) {
            this.wood = wood;
            this.setHardness(1.0F);
            this.setSoundType(sound);
            this.disableStats();
            this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        }

        @Override
        public String wood() {
            return this.wood;
        }

        @Override
        public float yRotation(IBlockState state) {
            return state.getValue(FACING).getHorizontalAngle();
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, FACING);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(FACING).getHorizontalIndex();
        }

        private static boolean northSouth(IBlockState state) {
            return state.getValue(FACING).getAxis() == EnumFacing.Axis.Z;
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return northSouth(state) ? SHAPE_NS : SHAPE_EW;
        }

        @Nullable
        @Override
        public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return northSouth(state) ? PLANK_NS : PLANK_EW;
        }

        @Override
        public boolean isPassable(IBlockAccess world, BlockPos pos) {
            return false;
        }

        /** WallHangingSignBlock.canPlace: something to hang from at one end of the plank or the other. */
        public static boolean canPlace(IBlockAccess world, BlockPos pos, EnumFacing facing) {
            EnumFacing cw = facing.rotateY();
            EnumFacing ccw = facing.rotateYCCW();
            return canAttachTo(world, pos.offset(cw), ccw, facing) || canAttachTo(world, pos.offset(ccw), cw, facing);
        }

        private static boolean canAttachTo(IBlockAccess world, BlockPos pos, EnumFacing side, EnumFacing facing) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof Wall) return state.getValue(FACING).getAxis() == facing.getAxis();
            return state.isSideSolid(world, pos, side);
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos)) return false;
            for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) if (canPlace(world, pos, facing)) return true;
            return false;
        }

        @Override
        public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
            if (!canPlace(world, pos, state.getValue(FACING))) {
                this.dropBlockAsItem(world, pos, state, 0);
                world.setBlockToAir(pos);
            }
            super.neighborChanged(state, world, pos, block, from);
        }

        @Override
        public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
            return BlockFaceShape.UNDEFINED;
        }

        @Override
        public IBlockState withRotation(IBlockState state, Rotation rotation) {
            return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        public IBlockState withMirror(IBlockState state, Mirror mirror) {
            return state.withRotation(mirror.toRotation(state.getValue(FACING)));
        }

        @Override
        public ResourceLocation getSignTexture() {
            return texture(this.wood);
        }

        @Override
        public Item getSignItem() {
            return item(this.wood);
        }

        @Override
        public TileEntity createNewTileEntity(World world, int meta) {
            return new TileEntityHangingSign();
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return this.getSignItem();
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(this.getSignItem());
        }
    }

    static ResourceLocation texture(String wood) {
        return new ResourceLocation(Tags.MOD_ID, "textures/entity/signs/hanging/" + wood + ".png");
    }

    static Item item(String wood) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(Tags.MOD_ID, wood + "_hanging_sign"));
        return item == null ? Items.SIGN : item;
    }

    private PortiumHangingSigns() {}
}
