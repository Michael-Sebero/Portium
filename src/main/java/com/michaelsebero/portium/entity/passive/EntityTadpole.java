package com.michaelsebero.portium.entity.passive;

import com.michaelsebero.portium.entity.ai.SmoothSwimmingMoveHelper;
import com.michaelsebero.portium.entity.fish.EntityAbstractFish;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.entity.SharedMonsterAttributes;
import com.michaelsebero.portium.entity.ai.TemptGoal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;

/**
 * 1.19's tadpole: hatched from frogspawn, it swims about (following slime balls) and after 24000 ticks becomes a frog
 * of its biome's variant. Slime balls speed it up by a tenth of the time left; a water bucket scoops it up, age and all.
 */
public class EntityTadpole extends EntityAbstractFish {

    public static final int TICKS_TO_BE_FROG = 24000;
    private int age;

    public EntityTadpole(World world) {
        super(world);
        this.setSize(0.4F, 0.3F);
        this.moveHelper = new SmoothSwimmingMoveHelper(this, 85, 10, 0.02F, 0.1F, true);
    }

    @Override
    protected void initEntityAI() {
        super.initEntityAI();
        this.tasks.addTask(1, new TemptGoal(this, 1.25D, Items.SLIME_BALL));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(6.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(1.0D);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.world.isRemote && this.isEntityAlive()) this.setAge(this.age + 1);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("Age", this.age);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.setAge(compound.getInteger("Age"));
    }

    public int getAge() {
        return this.age;
    }

    /** Sets its age (ticks), turning it into a frog once old enough. */
    public void setAge(int age) {
        this.age = age;
        if (this.age >= TICKS_TO_BE_FROG) this.ageUp();
    }

    private void ageUp() {
        if (this.world.isRemote || this.isDead) return;
        EntityFrog frog = new EntityFrog(this.world);
        frog.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, this.rotationPitch);
        frog.onInitialSpawn(this.world.getDifficultyForLocation(new net.minecraft.util.math.BlockPos(frog)), null);
        frog.setNoAI(this.isAIDisabled());
        if (this.hasCustomName()) {
            frog.setCustomNameTag(this.getCustomNameTag());
            frog.setAlwaysRenderNameTag(this.getAlwaysRenderNameTag());
        }
        frog.enablePersistence();
        this.playSound(PortiumSounds.ENTITY_TADPOLE_GROW_UP, 0.15F, 1.0F);
        this.world.spawnEntity(frog);
        this.setDead();
    }

    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == Items.SLIME_BALL) {
            if (!player.capabilities.isCreativeMode) held.shrink(1);
            // AgeableMob.getSpeedUpSecondsWhenFeeding: a tenth of the seconds left.
            int secondsLeft = Math.max(0, TICKS_TO_BE_FROG - this.age) / 20;
            this.setAge(this.age + (int) (secondsLeft * 0.1F) * 20);
            this.world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, this.posX + (this.rand.nextDouble() - 0.5D) * this.width,
                    this.posY + this.rand.nextDouble() * this.height + 0.5D, this.posZ + (this.rand.nextDouble() - 0.5D) * this.width, 0.0D, 0.0D, 0.0D);
            return true;
        }
        return super.processInteract(player, hand);
    }

    @Override
    protected ItemStack getBucket() {
        return PortiumItems.TADPOLE_BUCKET == null ? ItemStack.EMPTY : new ItemStack(PortiumItems.TADPOLE_BUCKET);
    }

    @Override
    protected void setBucketData(ItemStack bucket) {
        super.setBucketData(bucket);
        if (!bucket.hasTagCompound()) bucket.setTagCompound(new NBTTagCompound());
        bucket.getTagCompound().setInteger("Age", this.age);
    }

    @Override
    protected SoundEvent getPickupSound() {
        return PortiumSounds.ITEM_BUCKET_FILL_TADPOLE;
    }

    /** Tadpoles never despawn (1.19's Tadpole.fromBucket is always true). */
    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected ResourceLocation getLootTable() {
        return null;
    }

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 0;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PortiumSounds.ENTITY_TADPOLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PortiumSounds.ENTITY_TADPOLE_DEATH;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return PortiumSounds.ENTITY_TADPOLE_FLOP;
    }
}
