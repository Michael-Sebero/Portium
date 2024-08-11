package com.michaelsebero.portium.entity.passive;

import com.michaelsebero.portium.entity.AnimationState;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * 1.20's camel (Camel, CamelAi): a horse that needs no taming, carries two, sits down now and then (its pose time a
 * signed game time, as 1.20 keeps it), and dashes forward on the jump key instead of jumping, then rests 55 ticks.
 * Its brain is 1.12 AI tasks: swim, panic, mate, follow cactus, follow its parent, stroll, look, and sit at random.
 */
public class EntityCamel extends AbstractHorse {

    public static final int DASH_COOLDOWN_TICKS = 55;
    private static final int SITDOWN_TICKS = 40, STANDUP_TICKS = 52;
    private static final float WIDTH = 1.7F, HEIGHT = 2.375F, SITTING_HEIGHT_DIFFERENCE = 1.43F;
    private static final DataParameter<Boolean> DASH = EntityDataManager.createKey(EntityCamel.class, DataSerializers.BOOLEAN);
    private static final DataParameter<String> LAST_POSE_CHANGE_TICK = EntityDataManager.createKey(EntityCamel.class, DataSerializers.STRING);

    public final AnimationState sitAnimationState = new AnimationState();
    public final AnimationState sitPoseAnimationState = new AnimationState();
    public final AnimationState sitUpAnimationState = new AnimationState();
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState dashAnimationState = new AnimationState();
    private int dashCooldown;
    private int idleAnimationTimeout;
    private boolean wasDashing;

    public EntityCamel(World world) {
        super(world);
        setSize(WIDTH, HEIGHT);
        this.stepHeight = 1.5F;
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIPanic(this, 4.0D * 0.09D / 0.09D) {
            @Override
            public void startExecuting() {
                standUpInstantly();
                super.startExecuting();
            }
        });
        this.tasks.addTask(2, new EntityAIMate(this, 1.0D));
        this.tasks.addTask(3, new EntityAITempt(this, 2.5D, Item.getItemFromBlock(Blocks.CACTUS), false) {
            @Override
            public boolean shouldExecute() {
                return !refuseToMove() && super.shouldExecute();
            }
        });
        this.tasks.addTask(4, new EntityAIFollowParent(this, 2.5D) {
            @Override
            public boolean shouldExecute() {
                return !refuseToMove() && super.shouldExecute();
            }
        });
        this.tasks.addTask(5, new RandomSitting(20));
        this.tasks.addTask(6, new EntityAIWanderAvoidWater(this, 2.0D) {
            @Override
            public boolean shouldExecute() {
                return !refuseToMove() && super.shouldExecute();
            }
        });
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(8, new EntityAILookIdle(this));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(32.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.09D);
        getEntityAttribute(JUMP_STRENGTH).setBaseValue(0.42D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DASH, false);
        this.dataManager.register(LAST_POSE_CHANGE_TICK, "0");
    }

    @Nullable
    @Override
    public net.minecraft.entity.IEntityLivingData onInitialSpawn(net.minecraft.world.DifficultyInstance difficulty, @Nullable net.minecraft.entity.IEntityLivingData data) {
        resetLastPoseChangeTickToFullStand(this.world.getTotalWorldTime());
        return super.onInitialSpawn(difficulty, data);
    }

    @Override
    public boolean isTame() {
        return true;
    }

    @Override
    public boolean canBeSaddled() {
        return !isChild();
    }

    @Override
    protected boolean canFitPassenger(Entity passenger) {
        return getPassengers().size() < 2;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.getItem() == Item.getItemFromBlock(Blocks.CACTUS);
    }

    // Pose: the last change's game time, negative while sitting.

    private long lastPoseChangeTick() {
        try {
            return Long.parseLong(this.dataManager.get(LAST_POSE_CHANGE_TICK));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    public void resetLastPoseChangeTick(long tick) {
        this.dataManager.set(LAST_POSE_CHANGE_TICK, Long.toString(tick));
    }

    private void resetLastPoseChangeTickToFullStand(long time) {
        resetLastPoseChangeTick(Math.max(0L, time - STANDUP_TICKS - 1L));
    }

    public long getPoseTime() {
        return this.world.getTotalWorldTime() - Math.abs(lastPoseChangeTick());
    }

    public boolean isCamelSitting() {
        return lastPoseChangeTick() < 0L;
    }

    public boolean isCamelVisuallySitting() {
        return getPoseTime() < 0L != isCamelSitting();
    }

    public boolean isInPoseTransition() {
        return getPoseTime() < (isCamelSitting() ? SITDOWN_TICKS : STANDUP_TICKS);
    }

    private boolean isVisuallySittingDown() {
        return isCamelSitting() && getPoseTime() < SITDOWN_TICKS && getPoseTime() >= 0L;
    }

    public boolean refuseToMove() {
        return isCamelSitting() || isInPoseTransition();
    }

    public void sitDown() {
        if (isCamelSitting()) return;
        playSound(PortiumSounds.ENTITY_CAMEL_SIT, 1.0F, 1.0F);
        resetLastPoseChangeTick(-this.world.getTotalWorldTime());
    }

    public void standUp() {
        if (!isCamelSitting()) return;
        playSound(PortiumSounds.ENTITY_CAMEL_STAND, 1.0F, 1.0F);
        resetLastPoseChangeTick(this.world.getTotalWorldTime());
    }

    public void standUpInstantly() {
        resetLastPoseChangeTickToFullStand(this.world.getTotalWorldTime());
    }

    public boolean isDashing() {
        return this.dataManager.get(DASH);
    }

    public void setDashing(boolean dashing) {
        this.dataManager.set(DASH, dashing);
    }

    public int getJumpCooldown() {
        return this.dashCooldown;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        // 1.20's sitting dimensions: 1.43 lower.
        float height = (isCamelSitting() ? HEIGHT - SITTING_HEIGHT_DIFFERENCE : HEIGHT) * (isChild() ? 0.45F : 1.0F);
        if (Math.abs(this.height - height) > 1.0E-4F) setSize(WIDTH * (isChild() ? 0.45F : 1.0F), height);
        boolean dashing = isDashing();
        if (dashing && !this.wasDashing && this.dashCooldown == 0) this.dashCooldown = DASH_COOLDOWN_TICKS;
        this.wasDashing = dashing;
        if (dashing && this.dashCooldown < 50 && (this.onGround || isInWater() || isRiding())) setDashing(false);
        if (this.dashCooldown > 0 && --this.dashCooldown == 0 && !this.world.isRemote) playSound(PortiumSounds.ENTITY_CAMEL_DASH_READY, 1.0F, 1.0F);
        if (this.world.isRemote) setupAnimationStates();
        if (refuseToMove()) {
            float clamp = MathHelper.clamp(MathHelper.wrapDegrees(this.renderYawOffset - this.rotationYawHead), -30.0F, 30.0F);
            this.rotationYawHead = this.renderYawOffset - clamp;
        }
        if (isCamelSitting() && isInWater()) standUpInstantly();
    }

    private void setupAnimationStates() {
        if (this.idleAnimationTimeout <= 0) {
            this.idleAnimationTimeout = this.rand.nextInt(40) + 80;
            this.idleAnimationState.start(this.ticksExisted);
        } else {
            this.idleAnimationTimeout--;
        }
        if (isCamelVisuallySitting()) {
            this.sitUpAnimationState.stop();
            this.dashAnimationState.stop();
            if (isVisuallySittingDown()) {
                this.sitAnimationState.startIfStopped(this.ticksExisted);
                this.sitPoseAnimationState.stop();
            } else {
                this.sitAnimationState.stop();
                this.sitPoseAnimationState.startIfStopped(this.ticksExisted);
            }
        } else {
            this.sitAnimationState.stop();
            this.sitPoseAnimationState.stop();
            this.dashAnimationState.animateWhen(isDashing(), this.ticksExisted);
            this.sitUpAnimationState.animateWhen(isInPoseTransition() && getPoseTime() >= 0L, this.ticksExisted);
        }
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (refuseToMove() && this.onGround) {
            this.motionX = 0.0D;
            this.motionZ = 0.0D;
            strafe = 0.0F;
            forward = 0.0F;
            if (isBeingRidden() && getControllingPassenger() instanceof EntityLivingBase
                    && ((EntityLivingBase) getControllingPassenger()).moveForward > 0.0F && isCamelSitting() && !isInPoseTransition()) {
                standUp();
            }
            this.jumpPower = 0.0F;
        }
        // 1.20's executeRidersJump: a dash along the look, not a jump.
        if (this.jumpPower > 0.0F && this.onGround && isBeingRidden() && isHorseSaddled()) {
            double speed = getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue();
            Vec3d look = getLookVec();
            Vec3d horizontal = new Vec3d(look.x, 0.0D, look.z).normalize().scale(22.2222F * this.jumpPower * speed * blockSpeedFactor());
            this.motionX += horizontal.x;
            this.motionZ += horizontal.z;
            this.motionY += 1.4285F * this.jumpPower * getHorseJumpStrength();
            this.dashCooldown = DASH_COOLDOWN_TICKS;
            setDashing(true);
            this.isAirBorne = true;
            this.jumpPower = 0.0F;
        }
        super.travel(strafe, vertical, forward);
    }

    private float blockSpeedFactor() {
        Block below = this.world.getBlockState(new BlockPos(this.posX, getEntityBoundingBox().minY - 0.5D, this.posZ)).getBlock();
        return below == Blocks.SOUL_SAND ? 0.4F : 1.0F;
    }

    @Override
    public void setJumpPower(int power) {
        if (!isHorseSaddled() || this.dashCooldown > 0 || !this.onGround) return;
        if (power < 0) power = 0;
        this.jumpPower = power >= 90 ? 1.0F : 0.4F + 0.4F * power / 90.0F;
    }

    @Override
    public boolean canJump() {
        return !refuseToMove() && isHorseSaddled();
    }

    @Override
    public void handleStartJump(int power) {
        playSound(PortiumSounds.ENTITY_CAMEL_DASH, 1.0F, 1.0F);
        setDashing(true);
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking() && !isChild()) {
            openGUI(player);
            return true;
        }
        if (!stack.isEmpty() && stack.interactWithEntity(player, this, hand)) return true;
        if (isBreedingItem(stack)) {
            if (handleEating(player, stack)) {
                if (!player.capabilities.isCreativeMode) stack.shrink(1);
                return true;
            }
            return false;
        }
        if (!stack.isEmpty() && stack.getItem() == Items.SADDLE && !isHorseSaddled() && !isChild()) {
            openGUI(player);
            return true;
        }
        if (getPassengers().size() < 2 && !isChild()) {
            if (!this.world.isRemote) {
                player.rotationYaw = this.rotationYaw;
                player.rotationPitch = this.rotationPitch;
                player.startRiding(this);
            }
        }
        return true;
    }

    /** 1.20's handleEating for cactus: heals 2, breeds when it can, ages a calf ten seconds. */
    @Override
    protected boolean handleEating(EntityPlayer player, ItemStack stack) {
        if (!isBreedingItem(stack)) return false;
        boolean healed = getHealth() < getMaxHealth();
        if (healed) heal(2.0F);
        boolean love = getGrowingAge() == 0 && !isInLove();
        if (love) setInLove(player);
        boolean baby = isChild();
        if (baby) {
            this.world.spawnParticle(net.minecraft.util.EnumParticleTypes.VILLAGER_HAPPY, this.posX + (this.rand.nextDouble() - 0.5D) * this.width,
                    this.posY + this.rand.nextDouble() * this.height + 0.5D, this.posZ + (this.rand.nextDouble() - 0.5D) * this.width, 0.0D, 0.0D, 0.0D);
            if (!this.world.isRemote) ageUp(10, true);
        }
        if (!healed && !love && !baby) return false;
        if (!isSilent()) playSound(PortiumSounds.ENTITY_CAMEL_EAT, 1.0F, 1.0F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F);
        return true;
    }

    @Override
    protected void onLeashDistance(float distance) {
        if (distance > 6.0F && isCamelSitting() && !isInPoseTransition()) standUp();
    }

    @Override
    protected void damageEntity(DamageSource source, float amount) {
        standUpInstantly();
        super.damageEntity(source, amount);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other != this && other instanceof EntityCamel && isInLove() && other.isInLove();
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntityCamel(this.world);
    }

    // Riders: two, the second behind; their height follows the camel through its sitting animation.

    @Override
    public double getMountedYOffset() {
        return (isCamelSitting() ? HEIGHT - SITTING_HEIGHT_DIFFERENCE : HEIGHT) - (isChild() ? 0.35F : 0.6F);
    }

    private double bodyAnchorYOffset(boolean first, float partialTicks) {
        double offset = getMountedYOffset();
        float scale = isChild() ? 0.45F : 1.0F;
        float sitDrop = scale * SITTING_HEIGHT_DIFFERENCE;
        float settle = sitDrop - scale * 0.2F;
        float rest = sitDrop - settle;
        boolean transition = isInPoseTransition();
        boolean sitting = isCamelSitting();
        if (transition) {
            int length = sitting ? SITDOWN_TICKS : STANDUP_TICKS;
            int split;
            float part;
            if (sitting) {
                split = 28;
                part = first ? 0.5F : 0.1F;
            } else {
                split = first ? 24 : 32;
                part = first ? 0.6F : 0.35F;
            }
            float time = MathHelper.clamp(getPoseTime() + partialTicks, 0.0F, length);
            boolean early = time < split;
            float progress = early ? time / split : (time - split) / (length - split);
            float middle = sitDrop - part * settle;
            offset += sitting ? lerp(progress, early ? sitDrop : middle, early ? middle : rest)
                    : lerp(progress, early ? rest - sitDrop : rest - middle, early ? rest - middle : 0.0F);
        }
        if (sitting && !transition) offset += rest;
        return offset;
    }

    private static float lerp(float progress, float from, float to) {
        return from + progress * (to - from);
    }

    @Override
    public void updatePassenger(Entity passenger) {
        int index = getPassengers().indexOf(passenger);
        if (index < 0) return;
        boolean first = index == 0;
        float forward = 0.5F;
        float y = (float) (this.isDead ? 0.01F : bodyAnchorYOffset(first, 0.0F) + passenger.getYOffset());
        if (getPassengers().size() > 1) {
            if (!first) forward = -0.7F;
            if (passenger instanceof EntityAnimal) forward += 0.2F;
        }
        Vec3d offset = new Vec3d(0.0D, 0.0D, forward).rotateYaw(-this.renderYawOffset * 0.017453292F);
        passenger.setPosition(this.posX + offset.x, this.posY + y, this.posZ + offset.z);
        if (passenger instanceof EntityLivingBase) ((EntityLivingBase) passenger).renderYawOffset = this.rotationYaw;
        float wrapped = MathHelper.wrapDegrees(passenger.rotationYaw - this.rotationYaw);
        float clamped = MathHelper.clamp(wrapped, -160.0F, 160.0F);
        passenger.prevRotationYaw += clamped - wrapped;
        passenger.rotationYaw += clamped - wrapped;
        passenger.setRotationYawHead(passenger.rotationYaw);
    }

    @Nullable
    @Override
    public Entity getControllingPassenger() {
        return !getPassengers().isEmpty() && isHorseSaddled() ? getPassengers().get(0) : null;
    }

    @Override
    public float getEyeHeight() {
        return this.height - 0.1F;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setLong("LastPoseTick", lastPoseChangeTick());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        resetLastPoseChangeTick(compound.getLong("LastPoseTick"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return PortiumSounds.ENTITY_CAMEL_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PortiumSounds.ENTITY_CAMEL_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PortiumSounds.ENTITY_CAMEL_HURT;
    }

    @Override
    protected SoundEvent getAngrySound() {
        return PortiumSounds.ENTITY_CAMEL_AMBIENT;
    }

    @Override
    protected void playStepSound(BlockPos pos, Block block) {
        playSound(block.getSoundType() == SoundType.SAND ? PortiumSounds.ENTITY_CAMEL_STEP_SAND : PortiumSounds.ENTITY_CAMEL_STEP, 1.0F, 1.0F);
    }

    @Override
    protected net.minecraft.util.ResourceLocation getLootTable() {
        return null;
    }

    /** CamelAi.RandomSitting: after a pose has lasted long enough, on the ground and unled, sit down or stand up. */
    class RandomSitting extends EntityAIBase {
        private final int minimalPoseTicks;

        RandomSitting(int seconds) {
            this.minimalPoseTicks = seconds * 20;
        }

        @Override
        public boolean shouldExecute() {
            return EntityCamel.this.rand.nextInt(100) == 0 && !isInWater() && getPoseTime() >= this.minimalPoseTicks && !getLeashed() && EntityCamel.this.onGround
                    && !isBeingRidden();
        }

        @Override
        public boolean shouldContinueExecuting() {
            return false;
        }

        @Override
        public void startExecuting() {
            if (isCamelSitting()) {
                standUp();
            } else {
                sitDown();
            }
        }
    }
}
