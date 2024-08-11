package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumDamageSources;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityStray;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.UUID;

/**
 * 1.17's freezing: in powder snow an entity's frozen ticks climb by one a tick up to 140 (and fall by two a tick out
 * of it); fully frozen, it takes 1 damage every 40 ticks (5 for blazes, striders and magma cubes) and is slowed while
 * frozen at all. Any piece of leather armour, and strays, polar bears, snow golems and withers, keep from freezing.
 * Skeletons 140 ticks in powder snow turn into strays 300 ticks later. Also picks powder snow up in a bucket.
 */
@Mod.EventBusSubscriber
public final class Freezing {

    public static final int TICKS_TO_FREEZE = 140;
    private static final String TICKS = "portium:TicksFrozen";
    private static final String IN_SNOW = "portium:InPowderSnowTime";
    private static final String CONVERSION = "portium:StrayConversionTime";
    private static final UUID FROST = UUID.fromString("1eaf83ff-7207-4596-b37a-d7a07b3ec4ce");

    public static int ticksFrozen(EntityLivingBase entity) {
        return entity.getEntityData().getInteger(TICKS);
    }

    public static float percentFrozen(EntityLivingBase entity) {
        return Math.min(ticksFrozen(entity), TICKS_TO_FREEZE) / (float) TICKS_TO_FREEZE;
    }

    public static boolean isFullyFrozen(EntityLivingBase entity) {
        return ticksFrozen(entity) >= TICKS_TO_FREEZE;
    }

    /** Whether any block the entity's box touches is powder snow. */
    public static boolean isInPowderSnow(EntityLivingBase entity) {
        if (PortiumBlocks.POWDER_SNOW == null) return false;
        AxisAlignedBB box = entity.getEntityBoundingBox().shrink(1.0E-3);
        World world = entity.world;
        for (BlockPos pos : BlockPos.getAllInBoxMutable(new BlockPos(box.minX, box.minY, box.minZ), new BlockPos(box.maxX, box.maxY, box.maxZ))) {
            if (world.getBlockState(pos).getBlock() == PortiumBlocks.POWDER_SNOW) return true;
        }
        return false;
    }

    private static boolean isType(EntityLivingBase entity, String... paths) {
        ResourceLocation id = EntityList.getKey(entity);
        if (id == null) return false;
        for (String path : paths) if (path.equals(id.getPath())) return true;
        return false;
    }

    public static boolean canFreeze(EntityLivingBase entity) {
        if (entity instanceof EntityPlayer && (((EntityPlayer) entity).isSpectator() || ((EntityPlayer) entity).isCreative())) return false;
        if (isType(entity, "stray", "polar_bear", "snow_golem", "snowman", "wither")) return false;
        for (EntityEquipmentSlot slot : new EntityEquipmentSlot[] {EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET}) {
            ItemStack stack = entity.getItemStackFromSlot(slot);
            if (stack.getItem() instanceof ItemArmor && ((ItemArmor) stack.getItem()).getArmorMaterial() == ItemArmor.ArmorMaterial.LEATHER) return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (PortiumBlocks.POWDER_SNOW == null) return;
        NBTTagCompound data = entity.getEntityData();
        int ticks = data.getInteger(TICKS);
        boolean inSnow = isInPowderSnow(entity);
        if (!inSnow && ticks == 0 && !data.hasKey(CONVERSION)) return;
        World world = entity.world;
        // The client player keeps its own count for the frost overlay; the server's is the one that hurts.
        if (entity.isEntityAlive() && (!world.isRemote || entity instanceof EntityPlayer)) {
            ticks = inSnow && canFreeze(entity) ? Math.min(TICKS_TO_FREEZE, ticks + 1) : Math.max(0, ticks - 2);
            data.setInteger(TICKS, ticks);
        }
        // Frost slows (TryAddFrost): -0.05 x the fraction frozen, while standing on something.
        IAttributeInstance speed = entity.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        if (speed != null) {
            if (speed.getModifier(FROST) != null) speed.removeModifier(FROST);
            IBlockState on = world.getBlockState(new BlockPos(entity.posX, entity.posY - 0.5000001, entity.posZ));
            if (ticks > 0 && on.getBlock() != Blocks.AIR) speed.applyModifier(new AttributeModifier(FROST, "Powder snow slow", -0.05 * ticks / TICKS_TO_FREEZE, 0).setSaved(false));
        }
        if (world.isRemote) {
            climb(entity, inSnow);
            return;
        }
        if (entity.ticksExisted % 40 == 0 && ticks >= TICKS_TO_FREEZE && canFreeze(entity)) {
            entity.attackEntityFrom(PortiumDamageSources.FREEZE, isType(entity, "blaze", "strider", "magma_cube") ? 5.0F : 1.0F);
        }
        climb(entity, inSnow);
        if (entity.getClass() == EntitySkeleton.class && !((EntitySkeleton) entity).isAIDisabled()) skeletonToStray((EntitySkeleton) entity, data, inSnow);
    }

    /** In powder snow with leather boots, pushing against a wall or jumping climbs it. */
    private static void climb(EntityLivingBase entity, boolean inSnow) {
        if (!inSnow || !BlockPowderSnow.canWalkOn(entity)) return;
        if (entity.world.getBlockState(new BlockPos(entity.posX, entity.posY, entity.posZ)).getBlock() != PortiumBlocks.POWDER_SNOW) return;
        boolean jumping = ObfuscationReflectionHelper.getPrivateValue(EntityLivingBase.class, entity, "field_70703_bu");
        if (entity.collidedHorizontally || jumping) entity.motionY = 0.2;
    }

    private static void skeletonToStray(EntitySkeleton skeleton, NBTTagCompound data, boolean inSnow) {
        if (data.hasKey(CONVERSION)) {
            int time = data.getInteger(CONVERSION) - 1;
            data.setInteger(CONVERSION, time);
            if (time < 0) {
                EntityStray stray = new EntityStray(skeleton.world);
                stray.copyLocationAndAnglesFrom(skeleton);
                for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) stray.setItemStackToSlot(slot, skeleton.getItemStackFromSlot(slot).copy());
                if (skeleton.hasCustomName()) {
                    stray.setCustomNameTag(skeleton.getCustomNameTag());
                    stray.setAlwaysRenderNameTag(skeleton.getAlwaysRenderNameTag());
                }
                if (skeleton.isNoDespawnRequired()) stray.enablePersistence();
                stray.setNoAI(skeleton.isAIDisabled());
                stray.setInvisible(skeleton.isInvisible());
                skeleton.setDead();
                skeleton.world.spawnEntity(stray);
                if (!skeleton.isSilent()) {
                    skeleton.world.playSound(null, skeleton.posX, skeleton.posY, skeleton.posZ, PortiumSounds.ENTITY_SKELETON_CONVERTED_TO_STRAY,
                            SoundCategory.HOSTILE, 2.0F, (skeleton.world.rand.nextFloat() - skeleton.world.rand.nextFloat()) * 0.2F + 1.0F);
                }
            }
            return;
        }
        if (inSnow) {
            int time = data.getInteger(IN_SNOW) + 1;
            data.setInteger(IN_SNOW, time);
            if (time >= TICKS_TO_FREEZE) data.setInteger(CONVERSION, 300);
        } else {
            data.removeTag(IN_SNOW);
        }
    }

    @SubscribeEvent
    public static void onFillBucket(FillBucketEvent event) {
        RayTraceResult hit = event.getTarget();
        if (PortiumItems.POWDER_SNOW_BUCKET == null || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return;
        if (event.getEmptyBucket().getItem() != Items.BUCKET) return;
        World world = event.getWorld();
        BlockPos pos = hit.getBlockPos();
        if (world.getBlockState(pos).getBlock() != PortiumBlocks.POWDER_SNOW) return;
        if (!world.isBlockModifiable(event.getEntityPlayer(), pos)) return;
        if (!world.isRemote) world.playEvent(2001, pos, net.minecraft.block.Block.getStateId(world.getBlockState(pos)));
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 11);
        event.getEntityPlayer().playSound(PortiumSounds.ITEM_BUCKET_FILL_POWDER_SNOW, 1.0F, 1.0F);
        event.setFilledBucket(new ItemStack(PortiumItems.POWDER_SNOW_BUCKET));
        event.setResult(Event.Result.ALLOW);
    }

    private Freezing() {}
}
