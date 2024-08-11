package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.entity.IMotionMultiplier;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * Powder snow (1.17): a block you sink into slowly (unless walking on it in leather boots, or falling more than 2.5
 * blocks onto it), which puts out fire, breaks no falls and freezes what stays in it ({@link Freezing}). Picked up and
 * put down with a bucket; drops nothing.
 */
public class BlockPowderSnow extends Block {

    private static final Vec3d STUCK = new Vec3d(0.9, 1.5, 0.9);
    private static final AxisAlignedBB FALLING = new AxisAlignedBB(0, 0, 0, 1, 0.9, 1);

    public BlockPowderSnow() {
        super(Material.SNOW, MapColor.SNOW);
        this.setHardness(0.25F);
        this.setSoundType(PortiumSoundTypes.POWDER_SNOW);
        this.setLightOpacity(1);
    }

    /** Rabbits, endermites, silverfish and foxes, and anything in leather boots, walk on powder snow. */
    public static boolean canWalkOn(Entity entity) {
        ResourceLocation id = EntityList.getKey(entity);
        if (id != null) {
            String path = id.getPath();
            if (path.equals("rabbit") || path.equals("endermite") || path.equals("silverfish") || path.equals("fox")) return true;
        }
        return entity instanceof EntityLivingBase && ((EntityLivingBase) entity).getItemStackFromSlot(EntityEquipmentSlot.FEET).getItem() == Items.LEATHER_BOOTS;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB box, List<AxisAlignedBB> boxes, @Nullable Entity entity,
                                      boolean actual) {
        if (entity == null) return;
        if (entity.fallDistance > 2.5F) {
            addCollisionBoxToList(pos, box, boxes, FALLING);
            return;
        }
        boolean above = entity.getEntityBoundingBox().minY > pos.getY() + 1 - 1.0E-5;
        boolean descending = entity instanceof EntityPlayer && entity.isSneaking();
        if (entity instanceof EntityFallingBlock || canWalkOn(entity) && above && !descending) addCollisionBoxToList(pos, box, boxes, FULL_BLOCK_AABB);
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        boolean feetIn = !(entity instanceof EntityLivingBase)
                || world.getBlockState(new BlockPos(entity.posX, entity.posY, entity.posZ)).getBlock() == this;
        if (feetIn) {
            ((IMotionMultiplier) entity).portium$setMotionMultiplier(STUCK);
            entity.fallDistance = 0.0F;
            if (world.isRemote) {
                Random random = world.rand;
                if ((entity.lastTickPosX != entity.posX || entity.lastTickPosZ != entity.posZ) && random.nextBoolean()) {
                    // 1.12 has no snowflake particle: the snow shovel's is the nearest.
                    world.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, entity.posX, pos.getY() + 1, entity.posZ,
                            (random.nextFloat() * 2 - 1) / 12.0, 0.05, (random.nextFloat() * 2 - 1) / 12.0);
                }
            }
        }
        if (!world.isRemote && entity.isBurning()) {
            if ((world.getGameRules().getBoolean("mobGriefing") || entity instanceof EntityPlayer)
                    && (!(entity instanceof EntityPlayer) || ((EntityPlayer) entity).isAllowEdit())) {
                world.destroyBlock(pos, false);
            }
            entity.extinguish();
        }
    }

    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        if (fallDistance >= 4.0F && entity instanceof EntityLivingBase) {
            entity.playSound(fallDistance < 7.0F ? net.minecraft.init.SoundEvents.ENTITY_GENERIC_SMALL_FALL : net.minecraft.init.SoundEvents.ENTITY_GENERIC_BIG_FALL,
                    1.0F, 1.0F);
        }
        // No fall damage: the snow catches you.
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean causesSuffocation(IBlockState state) {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return world.getBlockState(pos.offset(side)).getBlock() != this && super.shouldSideBeRendered(state, world, pos, side);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return net.minecraft.init.Items.AIR;
    }

    @Override
    protected boolean canSilkHarvest() {
        return false;
    }

}
