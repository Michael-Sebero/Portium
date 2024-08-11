package com.michaelsebero.portium.item;

import com.michaelsebero.portium.entity.vehicle.EntityBoat120;
import com.michaelsebero.portium.entity.vehicle.EntityChestBoat120;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** The boats, rafts and chest boats 1.12 lacks; placed as 1.12's ItemBoat places its boat. */
public class ItemBoat120 extends Item {

    private final int wood;
    private final boolean chest;

    public ItemBoat120(int wood, boolean chest) {
        this.wood = wood;
        this.chest = chest;
        this.maxStackSize = 1;
        setCreativeTab(CreativeTabs.TRANSPORTATION);
    }

    /** 1.12's BehaviorDispenseBoat for 1.19's boats and rafts: put in the water in front, or on it; otherwise dropped. */
    public static void registerDispenser() {
        net.minecraft.dispenser.IBehaviorDispenseItem behavior = new net.minecraft.dispenser.BehaviorDefaultDispenseItem() {
            private final net.minecraft.dispenser.BehaviorDefaultDispenseItem drop = new net.minecraft.dispenser.BehaviorDefaultDispenseItem();

            @Override
            public ItemStack dispenseStack(net.minecraft.dispenser.IBlockSource source, ItemStack stack) {
                net.minecraft.util.EnumFacing facing = source.getBlockState().getValue(net.minecraft.block.BlockDispenser.FACING);
                World world = source.getWorld();
                double x = source.getX() + facing.getXOffset() * 1.125F;
                double y = source.getY() + facing.getYOffset() * 1.125F;
                double z = source.getZ() + facing.getZOffset() * 1.125F;
                net.minecraft.util.math.BlockPos front = source.getBlockPos().offset(facing);
                net.minecraft.block.material.Material material = world.getBlockState(front).getMaterial();
                double lift;
                if (material == net.minecraft.block.material.Material.WATER) {
                    lift = 1.0D;
                } else if (material == net.minecraft.block.material.Material.AIR
                        && world.getBlockState(front.down()).getMaterial() == net.minecraft.block.material.Material.WATER) {
                    lift = 0.0D;
                } else {
                    return this.drop.dispense(source, stack);
                }
                EntityBoat120 boat = ((ItemBoat120) stack.getItem()).create(world, x, y + lift, z);
                boat.rotationYaw = facing.getHorizontalAngle();
                world.spawnEntity(boat);
                stack.shrink(1);
                return stack;
            }

            @Override
            protected void playDispenseSound(net.minecraft.dispenser.IBlockSource source) {
                source.getWorld().playEvent(1000, source.getBlockPos(), 0);
            }
        };
        for (Item item : com.michaelsebero.portium.init.Content120.BOATS) if (item != null) net.minecraft.block.BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(item, behavior);
        for (Item item : com.michaelsebero.portium.init.Content120.CHEST_BOATS) if (item != null) net.minecraft.block.BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(item, behavior);
    }

    public EntityBoat120 create(World world, double x, double y, double z) {
        return this.chest ? new EntityChestBoat120(world, x, y, z, this.wood) : new EntityBoat120(world, x, y, z, this.wood);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        Vec3d eye = new Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3d look = player.getLook(1.0F);
        RayTraceResult hit = world.rayTraceBlocks(eye, eye.add(look.x * 5.0D, look.y * 5.0D, look.z * 5.0D), true);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return new ActionResult<>(EnumActionResult.PASS, stack);
        List<Entity> near = world.getEntitiesWithinAABBExcludingEntity(player,
                player.getEntityBoundingBox().expand(look.x * 5.0D, look.y * 5.0D, look.z * 5.0D).grow(1.0D));
        for (Entity entity : near) {
            if (entity.canBeCollidedWith()) {
                AxisAlignedBB box = entity.getEntityBoundingBox().grow(entity.getCollisionBorderSize());
                if (box.contains(eye)) return new ActionResult<>(EnumActionResult.PASS, stack);
            }
        }
        Block block = world.getBlockState(hit.getBlockPos()).getBlock();
        boolean water = block == Blocks.WATER || block == Blocks.FLOWING_WATER;
        EntityBoat120 boat = create(world, hit.hitVec.x, water ? hit.hitVec.y - 0.12D : hit.hitVec.y, hit.hitVec.z);
        boat.rotationYaw = player.rotationYaw;
        if (!world.getCollisionBoxes(boat, boat.getEntityBoundingBox().grow(-0.1D)).isEmpty()) return new ActionResult<>(EnumActionResult.FAIL, stack);
        if (!world.isRemote) world.spawnEntity(boat);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        player.addStat(StatList.getObjectUseStats(this));
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
