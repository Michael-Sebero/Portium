package com.michaelsebero.portium.item;

import com.michaelsebero.portium.block.v120.BlockBrushable;
import com.michaelsebero.portium.block.v120.TileEntityBrushable;
import com.michaelsebero.portium.init.PortiumSounds;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The brush (1.20): held on a block for up to 10 seconds, a stroke every 10 ticks (a sound and dust; suspicious sand
 * and gravel give up their loot after ten). 64 uses, one per block finished.
 */
public class ItemBrush extends Item {

    private static final double MAX_DISTANCE = Math.sqrt(36.0D) - 1.0D;

    public ItemBrush() {
        this.setMaxStackSize(1);
        this.setMaxDamage(64);
        this.setCreativeTab(CreativeTabs.TOOLS);
    }

    public static RayTraceResult hit(EntityLivingBase entity) {
        Vec3d eyes = entity.getPositionEyes(1.0F);
        Vec3d look = entity.getLook(1.0F);
        return entity.world.rayTraceBlocks(eyes, eyes.add(look.x * MAX_DISTANCE, look.y * MAX_DISTANCE, look.z * MAX_DISTANCE), false, false, true);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        RayTraceResult hit = hit(player);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) player.setActiveHand(hand);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.NONE;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 200;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityLivingBase entity, int count) {
        if (count < 0 || !(entity instanceof EntityPlayer)) {
            entity.stopActiveHand();
            return;
        }
        EntityPlayer player = (EntityPlayer) entity;
        RayTraceResult hit = hit(player);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            entity.stopActiveHand();
            return;
        }
        int used = this.getMaxItemUseDuration(stack) - count + 1;
        if (used % 10 != 5) return;
        World world = player.world;
        BlockPos pos = hit.getBlockPos();
        IBlockState state = world.getBlockState(pos);
        if (world.isRemote) dust(world, hit, state);
        SoundEvent sound = state.getBlock() instanceof BlockBrushable ? ((BlockBrushable) state.getBlock()).brushSound() : PortiumSounds.ITEM_BRUSH_BRUSHING_GENERIC;
        world.playSound(player, pos, sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!world.isRemote) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileEntityBrushable && ((TileEntityBrushable) tile).brush(world.getTotalWorldTime(), player, hit.sideHit)) {
                stack.damageItem(1, player);
            }
        }
    }

    private static void dust(World world, RayTraceResult hit, IBlockState state) {
        EnumFacing side = hit.sideHit;
        int count = 7 + world.rand.nextInt(5);
        double dx = side.getAxis() == EnumFacing.Axis.X ? 0.1D * side.getXOffset() : side.getAxis() == EnumFacing.Axis.Z ? -side.getZOffset() : 0.0D;
        double dz = side.getAxis() == EnumFacing.Axis.Z ? 0.1D * side.getZOffset() : side.getAxis() == EnumFacing.Axis.X ? side.getXOffset() : 0.0D;
        for (int i = 0; i < count; i++) {
            world.spawnParticle(EnumParticleTypes.BLOCK_DUST, hit.hitVec.x, hit.hitVec.y, hit.hitVec.z, dx * 3.0D * world.rand.nextDouble(), 0.0D,
                    dz * 3.0D * world.rand.nextDouble(), Block.getStateId(state));
        }
    }
}
