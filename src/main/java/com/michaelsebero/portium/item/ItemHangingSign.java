package com.michaelsebero.portium.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.michaelsebero.portium.block.sign.PortiumHangingSigns;
import com.michaelsebero.portium.tile.TileEntityHangingSign;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.block.Block;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A hanging sign's item (HangingSignItem, a StandingAndWallBlockItem attached upwards): in the order the player looks,
 * up hangs it from the ceiling, sideways hangs it from a wall (its plank across the face clicked); then it is edited.
 */
public class ItemHangingSign extends Item {

    private final Block ceiling;
    private final Block wall;

    public ItemHangingSign(Block ceiling, Block wall) {
        this.ceiling = ceiling;
        this.wall = wall;
        this.maxStackSize = 16;
        this.setCreativeTab(CreativeTabs.DECORATIONS);
    }

    /** Entity.getNearestViewDirections / Direction.orderedByNearest. */
    static List<EnumFacing> nearestLooking(EntityPlayer player) {
        Vec3d look = player.getLook(1.0F);
        List<EnumFacing> list = new ArrayList<>();
        for (EnumFacing facing : EnumFacing.values()) list.add(facing);
        list.sort(Comparator.comparingDouble(f -> -(f.getXOffset() * look.x + f.getYOffset() * look.y + f.getZOffset() * look.z)));
        return list;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        IBlockState clicked = world.getBlockState(pos);
        BlockPos at = clicked.getBlock().isReplaceable(world, pos) ? pos : pos.offset(facing);
        ItemStack stack = player.getHeldItem(hand);
        if (!player.canPlayerEdit(at, facing, stack) || !world.getBlockState(at).getBlock().isReplaceable(world, at)) return EnumActionResult.FAIL;
        IBlockState state = null;
        boolean attached = false;
        List<EnumFacing> looking = nearestLooking(player);
        for (EnumFacing direction : looking) {
            if (direction == EnumFacing.DOWN) continue;
            if (direction == EnumFacing.UP) {
                if (!PortiumHangingSigns.Ceiling.canHangFrom(world, at)) continue;
                attached = attachedFor(world, at, player);
                int rotation;
                if (!attached) {
                    rotation = MathHelper.floor(player.getHorizontalFacing().getOpposite().getHorizontalAngle() / 22.5F + 0.5F) & 15;
                } else {
                    rotation = MathHelper.floor((player.rotationYaw + 180.0F) * 16.0F / 360.0F + 0.5D) & 15;
                }
                state = this.ceiling.getDefaultState().withProperty(PortiumHangingSigns.Ceiling.ROTATION, rotation);
                break;
            }
            // WallHangingSignBlock.getStateForPlacement: a facing across the face clicked, the player's nearest first.
            IBlockState wallState = null;
            for (EnumFacing d : looking) {
                if (d.getAxis().isHorizontal() && d.getAxis() != facing.getAxis()
                        && PortiumHangingSigns.Wall.canPlace(world, at, d.getOpposite())) {
                    wallState = this.wall.getDefaultState().withProperty(PortiumHangingSigns.Wall.FACING, d.getOpposite());
                    break;
                }
            }
            if (wallState != null) {
                state = wallState;
                break;
            }
        }
        if (state == null) return EnumActionResult.FAIL;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        world.setBlockState(at, state, 11);
        TileEntity tile = world.getTileEntity(at);
        if (tile instanceof TileEntityHangingSign) ((TileEntityHangingSign) tile).setAttached(attached);
        net.minecraft.block.SoundType sound = state.getBlock().getSoundType(state, world, at, player);
        world.playSound(null, at, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        if (tile instanceof TileEntitySign && !ItemBlock.setTileEntityNBT(world, player, at, stack)) player.openEditSign((TileEntitySign) tile);
        if (player instanceof EntityPlayerMP) CriteriaTriggers.PLACED_BLOCK.trigger((EntityPlayerMP) player, at, stack);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    /** CeilingHangingSignBlock.getStateForPlacement's "attached": hung from less than a full face, or placed sneaking. */
    private static boolean attachedFor(World world, BlockPos at, EntityPlayer player) {
        BlockPos above = at.up();
        IBlockState up = world.getBlockState(above);
        boolean attached = up.getBlockFaceShape(world, above, EnumFacing.DOWN) != BlockFaceShape.SOLID || player.isSneaking();
        if (!player.isSneaking()) {
            EnumFacing direction = player.getHorizontalFacing();
            if (up.getBlock() instanceof PortiumHangingSigns.Wall) {
                if (up.getValue(PortiumHangingSigns.Wall.FACING).getAxis() == direction.getAxis()) attached = false;
            } else if (up.getBlock() instanceof PortiumHangingSigns.Ceiling) {
                int rotation = up.getValue(PortiumHangingSigns.Ceiling.ROTATION);
                if (rotation % 4 == 0 && EnumFacing.byHorizontalIndex(rotation / 4).getAxis() == direction.getAxis()) attached = false;
            }
        }
        return attached;
    }
}
