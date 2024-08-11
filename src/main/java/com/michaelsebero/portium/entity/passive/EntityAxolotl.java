package com.michaelsebero.portium.entity.passive;

import com.michaelsebero.portium.entity.ai.PathNavigateAmphibious;
import com.michaelsebero.portium.entity.fish.EntityCod;
import com.michaelsebero.portium.entity.fish.EntityPufferfish;
import com.michaelsebero.portium.entity.fish.EntitySalmon;
import com.michaelsebero.portium.entity.fish.EntityTropicalFish;
import com.michaelsebero.portium.entity.monster.EntityDrowned;
import com.michaelsebero.portium.init.PortiumDamageSources;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * 1.17's axolotl, its brain (AxolotlAi, PlayDead, ValidatePlayDead, AxolotlAttackablesSensor) as 1.12 goals. It swims
 * and walks, hunts fish and squids (then rests from hunting for two minutes), always fights drowned and guardians,
 * gives regeneration to a player nearby who lands the killing blow, plays dead (regenerating) when badly hurt in water,
 * dries out after five minutes on land, is bred with a bucket of tropical fish and is scooped into a bucket.
 */
public class EntityAxolotl extends EntityAnimal {

    private static final DataParameter<Integer> VARIANT = EntityDataManager.createKey(EntityAxolotl.class, DataSerializers.VARINT);
    private static final DataParameter<Boolean> PLAYING_DEAD = EntityDataManager.createKey(EntityAxolotl.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> FROM_BUCKET = EntityDataManager.createKey(EntityAxolotl.class, DataSerializers.BOOLEAN);
    public static final int MAX_AIR = 6000;
    private static final int REGEN_BUFF_MAX_DURATION = 2400;

    private int playDeadTicks;
    private int huntingCooldown;
    @Nullable
    private EntityLivingBase lastTarget;
    /** The model's part rotations, kept between frames and eased towards each pose (1.17's LerpingModel). */
    @SideOnly(Side.CLIENT)
    public float[][] modelRotations;

    public enum Variant {
        LUCY("lucy", true), WILD("wild", true), GOLD("gold", true), CYAN("cyan", true), BLUE("blue", false);

        public final String name;
        final boolean common;

        Variant(String name, boolean common) {
            this.name = name;
            this.common = common;
        }

        static Variant byId(int id) {
            Variant[] values = values();
            return id >= 0 && id < values.length ? values[id] : LUCY;
        }

        static Variant random(Random random, boolean common) {
            Variant[] matching = java.util.Arrays.stream(values()).filter(variant -> variant.common == common).toArray(Variant[]::new);
            return matching[random.nextInt(matching.length)];
        }
    }

    public EntityAxolotl(World world) {
        super(world);
        this.setSize(0.75F, 0.42F);
        this.stepHeight = 1.0F;
        this.moveHelper = new MoveHelper(this);
        ((com.michaelsebero.portium.mixin.accessor.EntityLivingAccessor) this).portium$setLookHelper(new LookHelper(this));
        this.setPathPriority(net.minecraft.pathfinding.PathNodeType.WATER, 0.0F);
        this.setAir(MAX_AIR);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new PlayDeadGoal(this));
        this.tasks.addTask(1, new MeleeGoal(this));
        this.tasks.addTask(2, new EntityAIMate(this, 0.2D));
        this.tasks.addTask(3, new TemptGoal(this));
        this.tasks.addTask(4, new EntityAIFollowParent(this, 0.6D));
        this.tasks.addTask(5, new FindWaterGoal(this));
        this.tasks.addTask(6, new EntityAIWander(this, 0.5D, 60));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget<>(this, EntityLivingBase.class, 10, true, false, this::isAttackable));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(14.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(1.0D);
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(2.0D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(VARIANT, 0);
        this.dataManager.register(PLAYING_DEAD, false);
        this.dataManager.register(FROM_BUCKET, false);
    }

    public Variant getVariant() {
        return Variant.byId(this.dataManager.get(VARIANT));
    }

    public void setVariant(Variant variant) {
        this.dataManager.set(VARIANT, variant.ordinal());
    }

    public boolean isPlayingDead() {
        return this.dataManager.get(PLAYING_DEAD);
    }

    public boolean isFromBucket() {
        return this.dataManager.get(FROM_BUCKET);
    }

    public void setFromBucket(boolean fromBucket) {
        this.dataManager.set(FROM_BUCKET, fromBucket);
        if (fromBucket) this.enablePersistence();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("Variant", this.getVariant().ordinal());
        compound.setBoolean("FromBucket", this.isFromBucket());
        compound.setInteger("portium:PlayDeadTicks", this.playDeadTicks);
        compound.setInteger("portium:HuntingCooldown", this.huntingCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.setVariant(Variant.byId(compound.getInteger("Variant")));
        this.setFromBucket(compound.getBoolean("FromBucket"));
        this.playDeadTicks = compound.getInteger("portium:PlayDeadTicks");
        this.huntingCooldown = compound.getInteger("portium:HuntingCooldown");
    }

    /** A spawn group shares two common colours; in a group, every axolotl after the first is a baby. */
    static class GroupData implements IEntityLivingData {
        final Variant[] variants;
        int size;

        GroupData(Variant... variants) {
            this.variants = variants;
        }
    }

    @Nullable
    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        if (!(data instanceof GroupData)) data = new GroupData(Variant.random(this.rand, true), Variant.random(this.rand, true));
        GroupData group = (GroupData) data;
        this.setVariant(group.variants[this.rand.nextInt(group.variants.length)]);
        if (group.size++ >= 1) this.setGrowingAge(-24000);
        super.onInitialSpawn(difficulty, null);
        return data;
    }

    @Override
    public EntityAxolotl createChild(EntityAgeable mate) {
        EntityAxolotl child = new EntityAxolotl(this.world);
        if (this.rand.nextInt(1200) == 0) child.setVariant(Variant.random(this.rand, false));
        else child.setVariant(this.rand.nextBoolean() || !(mate instanceof EntityAxolotl) ? this.getVariant() : ((EntityAxolotl) mate).getVariant());
        child.enablePersistence();
        return child;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return PortiumItems.TROPICAL_FISH_BUCKET != null && stack.getItem() == PortiumItems.TROPICAL_FISH_BUCKET;
    }

    /** Fed a bucket of tropical fish, it hands back the bucket of water. */
    @Override
    protected void consumeItemFromStack(EntityPlayer player, ItemStack stack) {
        EnumHand hand = player.getHeldItemMainhand() == stack ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
        player.setHeldItem(hand, new ItemStack(Items.WATER_BUCKET));
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.getItem() == Items.WATER_BUCKET && this.isEntityAlive() && PortiumItems.AXOLOTL_BUCKET != null) {
            this.playSound(PortiumSounds.ITEM_BUCKET_FILL_AXOLOTL, 1.0F, 1.0F);
            ItemStack bucket = new ItemStack(PortiumItems.AXOLOTL_BUCKET);
            this.saveToBucketTag(bucket);
            if (player.capabilities.isCreativeMode) {
                if (!player.inventory.hasItemStack(bucket)) player.inventory.addItemStackToInventory(bucket);
            } else {
                stack.shrink(1);
                if (stack.isEmpty()) player.setHeldItem(hand, bucket);
                else if (!player.inventory.addItemStackToInventory(bucket)) player.dropItem(bucket, false);
            }
            if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                com.michaelsebero.portium.advancements.PortiumTriggers.FILLED_BUCKET.trigger((net.minecraft.entity.player.EntityPlayerMP) player, bucket);
            }
            this.setDead();
            return true;
        }
        return super.processInteract(player, hand);
    }

    /** 1.17's Bucketable data, and the axolotl's own: colour, age and the time left before it hunts again. */
    public void saveToBucketTag(ItemStack bucket) {
        if (this.hasCustomName()) bucket.setStackDisplayName(this.getCustomNameTag());
        NBTTagCompound tag = bucket.getTagCompound() != null ? bucket.getTagCompound() : new NBTTagCompound();
        if (this.isAIDisabled()) tag.setBoolean("NoAI", true);
        if (this.isSilent()) tag.setBoolean("Silent", true);
        if (this.hasNoGravity()) tag.setBoolean("NoGravity", true);
        if (this.isGlowing()) tag.setBoolean("Glowing", true);
        if (this.getIsInvulnerable()) tag.setBoolean("Invulnerable", true);
        tag.setFloat("Health", this.getHealth());
        tag.setInteger("Variant", this.getVariant().ordinal());
        tag.setInteger("Age", this.getGrowingAge());
        if (this.huntingCooldown > 0) tag.setLong("HuntingCooldown", this.huntingCooldown);
        bucket.setTagCompound(tag);
    }

    public void loadFromBucketTag(NBTTagCompound tag) {
        if (tag.hasKey("NoAI")) this.setNoAI(tag.getBoolean("NoAI"));
        if (tag.hasKey("Silent")) this.setSilent(tag.getBoolean("Silent"));
        if (tag.hasKey("NoGravity")) this.setNoGravity(tag.getBoolean("NoGravity"));
        if (tag.hasKey("Glowing")) this.setGlowing(tag.getBoolean("Glowing"));
        if (tag.hasKey("Invulnerable")) this.setEntityInvulnerable(tag.getBoolean("Invulnerable"));
        if (tag.hasKey("Health", 99)) this.setHealth(tag.getFloat("Health"));
        int variant = tag.getInteger("Variant");
        if (variant >= 0 && variant < Variant.values().length) this.setVariant(Variant.byId(variant));
        if (tag.hasKey("Age")) this.setGrowingAge(tag.getInteger("Age"));
        if (tag.hasKey("HuntingCooldown")) this.huntingCooldown = (int) Math.min(Integer.MAX_VALUE, tag.getLong("HuntingCooldown"));
    }

    @Override
    protected boolean canDespawn() {
        return !this.isFromBucket() && !this.hasCustomName();
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEFINED;
    }

    @Override
    public boolean canBeLeashedTo(EntityPlayer player) {
        return true;
    }

    @Override
    public float getEyeHeight() {
        return this.height * 0.655F;
    }

    @Override
    public int getVerticalFaceSpeed() {
        return 1;
    }

    @Override
    public int getHorizontalFaceSpeed() {
        return 1;
    }

    @Override
    protected PathNavigate createNavigator(World world) {
        return new PathNavigateAmphibious(this, world);
    }

    @Override
    public float getBlockPathWeight(BlockPos pos) {
        return 0.0F;
    }

    @Override
    public boolean isNotColliding() {
        return this.world.checkNoEntityCollision(this.getEntityBoundingBox(), this);
    }

    /** Out of water and rain it loses a tick of its five minutes of air each tick, then takes 2 damage a second. */
    @Override
    public void onEntityUpdate() {
        int air = this.getAir();
        super.onEntityUpdate();
        if (this.isAIDisabled() || this.world.isRemote) return;
        if (this.isEntityAlive() && !this.isWet()) {
            this.setAir(air - 1);
            if (this.getAir() == -20) {
                this.setAir(0);
                this.attackEntityFrom(PortiumDamageSources.DRYOUT, 2.0F);
            }
        } else {
            this.setAir(MAX_AIR);
        }
    }

    /** Pours a splash of water on it (1.17's rehydrate): three minutes more air. */
    public void rehydrate() {
        this.setAir(Math.min(this.getAir() + 1800, MAX_AIR));
    }

    @Override
    protected void updateAITasks() {
        if (this.playDeadTicks > 0) {
            if (this.isInLove()) this.playDeadTicks = 0;
            else this.playDeadTicks--;
        }
        this.dataManager.set(PLAYING_DEAD, this.playDeadTicks > 0);
        if (this.huntingCooldown > 0) this.huntingCooldown--;
        super.updateAITasks();
        EntityLivingBase target = this.getAttackTarget();
        if (this.lastTarget != null && target != this.lastTarget) this.onStopAttacking(this.lastTarget);
        this.lastTarget = target;
    }

    /** As 1.17: a fight over starts the hunting rest; a target killed by a player nearby regenerates the player. */
    private void onStopAttacking(EntityLivingBase target) {
        this.huntingCooldown = 2400;
        if (target.isEntityAlive()) return;
        DamageSource source = target.getLastDamageSource();
        Entity killer = source != null ? source.getTrueSource() : null;
        if (killer instanceof EntityPlayer) {
            List<EntityPlayer> near = this.world.getEntitiesWithinAABB(EntityPlayer.class, this.getEntityBoundingBox().grow(20.0D));
            if (near.contains(killer)) this.applySupportingEffects((EntityPlayer) killer);
        }
    }

    public void applySupportingEffects(EntityPlayer player) {
        PotionEffect regeneration = player.getActivePotionEffect(MobEffects.REGENERATION);
        int duration = regeneration != null ? regeneration.getDuration() : 0;
        if (duration < REGEN_BUFF_MAX_DURATION) {
            duration = Math.min(REGEN_BUFF_MAX_DURATION, 100 + duration);
            player.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, duration, 0));
            // 1.20: the effect's source is the axolotl, for effects_changed.
            if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                com.michaelsebero.portium.advancements.Triggers120.EFFECTS_CHANGED.fire(new com.michaelsebero.portium.advancements.Triggers120.Event(
                        (net.minecraft.entity.player.EntityPlayerMP) player).entity(this));
            }
        }
        player.removePotionEffect(MobEffects.MINING_FATIGUE);
    }

    /** What it hunts (when rested), always fights, in water, within 8 blocks; never while breeding. */
    private boolean isAttackable(@Nullable EntityLivingBase target) {
        if (target == null || this.isInLove() || this.isPlayingDead() || !target.isInWater() || this.getDistanceSq(target) > 64.0D) return false;
        if (target instanceof EntityDrowned || target instanceof EntityGuardian) return true;
        return this.huntingCooldown <= 0 && (target instanceof EntityCod || target instanceof EntitySalmon || target instanceof EntityPufferfish
                || target instanceof EntityTropicalFish || target instanceof EntitySquid);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        boolean hurt = target.attackEntityFrom(DamageSource.causeMobDamage(this), (int) this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue());
        if (hurt) {
            this.applyEnchantments(this, target);
            this.playSound(PortiumSounds.ENTITY_AXOLOTL_ATTACK, 1.0F, 1.0F);
        }
        return hurt;
    }

    /** Badly hurt in water by something, it may play dead for ten seconds, regenerating. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float health = this.getHealth();
        if (!this.world.isRemote && !this.isAIDisabled() && this.rand.nextInt(3) == 0 && (this.rand.nextInt(3) < amount || health / this.getMaxHealth() < 0.5F)
                && amount < health && this.isInWater() && (source.getTrueSource() != null || source.getImmediateSource() != null) && !this.isPlayingDead()) {
            this.playDeadTicks = 200;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void playLivingSound() {
        if (!this.isPlayingDead()) super.playLivingSound();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isInWater() ? PortiumSounds.ENTITY_AXOLOTL_IDLE_WATER : PortiumSounds.ENTITY_AXOLOTL_IDLE_AIR;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PortiumSounds.ENTITY_AXOLOTL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PortiumSounds.ENTITY_AXOLOTL_DEATH;
    }

    @Override
    protected SoundEvent getSplashSound() {
        return PortiumSounds.ENTITY_AXOLOTL_SPLASH;
    }

    @Override
    protected SoundEvent getSwimSound() {
        return PortiumSounds.ENTITY_AXOLOTL_SWIM;
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (this.isServerWorld() && this.isInWater()) {
            this.moveRelative(strafe, vertical, forward, this.getAIMoveSpeed());
            this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.9D;
            this.motionY *= 0.9D;
            this.motionZ *= 0.9D;
        } else {
            super.travel(strafe, vertical, forward);
        }
    }

    /** 1.17's rule (AXOLOTLS spawn group): clay below. */
    @Override
    public boolean getCanSpawnHere() {
        BlockPos pos = new BlockPos(this.posX, this.getEntityBoundingBox().minY, this.posZ);
        return this.world.getBlockState(pos.down()).getBlock() == net.minecraft.init.Blocks.CLAY && this.world.getBlockState(pos).getMaterial() == Material.WATER;
    }

    /** 1.17's SmoothSwimmingMoveControl(85, 10, 0.1, 0.5): swims at a tenth of its speed, walks at half (and slowly: at most 0.15). */
    static class MoveHelper extends EntityMoveHelper {

        private final EntityAxolotl axolotl;

        MoveHelper(EntityAxolotl axolotl) {
            super(axolotl);
            this.axolotl = axolotl;
        }

        @Override
        public void onUpdateMoveHelper() {
            if (this.axolotl.isPlayingDead()) return;
            if (this.action != Action.MOVE_TO || this.axolotl.getNavigator().noPath()) {
                this.axolotl.setAIMoveSpeed(0.0F);
                this.axolotl.setMoveStrafing(0.0F);
                this.axolotl.setMoveVertical(0.0F);
                this.axolotl.setMoveForward(0.0F);
                return;
            }
            double dx = this.posX - this.axolotl.posX;
            double dy = this.posY - this.axolotl.posY;
            double dz = this.posZ - this.axolotl.posZ;
            if (dx * dx + dy * dy + dz * dz < 2.5000003E-7D) {
                this.axolotl.setMoveForward(0.0F);
                return;
            }
            float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
            this.axolotl.rotationYaw = this.limitAngle(this.axolotl.rotationYaw, yaw, 10.0F);
            this.axolotl.renderYawOffset = this.axolotl.rotationYaw;
            this.axolotl.rotationYawHead = this.axolotl.rotationYaw;
            boolean water = this.axolotl.isInWater();
            double modifier = water ? this.speed : Math.min(this.speed, 0.15D);
            float speed = (float) (modifier * this.axolotl.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue());
            if (!water) {
                this.axolotl.setAIMoveSpeed(speed * 0.5F);
                return;
            }
            this.axolotl.setAIMoveSpeed(speed * 0.1F);
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (Math.abs(dy) > 1.0E-5D || Math.abs(horizontal) > 1.0E-5D) {
                float pitch = -(float) (MathHelper.atan2(dy, horizontal) * (180.0D / Math.PI));
                pitch = MathHelper.clamp(MathHelper.wrapDegrees(pitch), -85.0F, 85.0F);
                this.axolotl.rotationPitch = this.limitAngle(this.axolotl.rotationPitch, pitch, 5.0F);
            }
            float cos = MathHelper.cos(this.axolotl.rotationPitch * 0.017453292F);
            float sin = MathHelper.sin(this.axolotl.rotationPitch * 0.017453292F);
            this.axolotl.moveForward = cos * speed;
            this.axolotl.moveVertical = -sin * speed;
        }
    }

    /** 1.17's AxolotlLookControl: the dolphin's smooth look, still while it plays dead. */
    static class LookHelper extends EntityDolphin.LookHelper {

        private final EntityAxolotl axolotl;

        LookHelper(EntityAxolotl axolotl) {
            super(axolotl, 20);
            this.axolotl = axolotl;
        }

        @Override
        public void onUpdateLook() {
            if (!this.axolotl.isPlayingDead()) super.onUpdateLook();
        }
    }

    /** PlayDead: lies still for its ten seconds with regeneration, dropping whatever it was doing. */
    static class PlayDeadGoal extends EntityAIBase {

        private final EntityAxolotl axolotl;

        PlayDeadGoal(EntityAxolotl axolotl) {
            this.axolotl = axolotl;
            this.setMutexBits(7);
        }

        @Override
        public boolean shouldExecute() {
            return this.axolotl.playDeadTicks > 0;
        }

        @Override
        public void startExecuting() {
            this.axolotl.getNavigator().clearPath();
            this.axolotl.setAttackTarget(null);
            this.axolotl.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 200, 0));
            this.loseHunters();
        }

        @Override
        public void updateTask() {
            this.axolotl.setAttackTarget(null);
            if (this.axolotl.ticksExisted % 20 == 0) this.loseHunters();
        }

        /** Whatever was after it gives up: it can't be seen as an enemy now (1.17's canBeSeenAsEnemy). */
        private void loseHunters() {
            for (net.minecraft.entity.EntityLiving hunter : this.axolotl.world.getEntitiesWithinAABB(net.minecraft.entity.EntityLiving.class,
                    this.axolotl.getEntityBoundingBox().grow(32.0D), mob -> mob != null && mob.getAttackTarget() == this.axolotl)) {
                hunter.setAttackTarget(null);
            }
        }
    }

    /** MeleeAttack(20) with SetWalkTargetFromAttackTargetIfTargetOutOfReach: chases at 0.6 in water (0.15 on land). */
    static class MeleeGoal extends EntityAIBase {

        private final EntityAxolotl axolotl;
        private int cooldown;
        private int repath;

        MeleeGoal(EntityAxolotl axolotl) {
            this.axolotl = axolotl;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = this.axolotl.getAttackTarget();
            return target != null && target.isEntityAlive() && !this.axolotl.isPlayingDead();
        }

        @Override
        public void startExecuting() {
            this.repath = 0;
        }

        @Override
        public void resetTask() {
            this.axolotl.getNavigator().clearPath();
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = this.axolotl.getAttackTarget();
            if (target == null) return;
            this.axolotl.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
            double reach = 1.5D + target.width * 2.0D;
            double distance = this.axolotl.getDistanceSq(target);
            if (this.cooldown > 0) this.cooldown--;
            if (distance > reach) {
                if (--this.repath <= 0) {
                    this.repath = 4 + this.axolotl.getRNG().nextInt(7);
                    this.axolotl.getNavigator().tryMoveToEntityLiving(target, this.axolotl.isInWater() ? 0.6D : 0.15D);
                }
            } else {
                this.axolotl.getNavigator().clearPath();
                if (this.cooldown <= 0 && this.axolotl.canEntityBeSeen(target)) {
                    this.cooldown = 20;
                    this.axolotl.swingArm(EnumHand.MAIN_HAND);
                    this.axolotl.attackEntityAsMob(target);
                }
            }
        }
    }

    /**
     * FollowTemptation: follows a player within 10 blocks holding a bucket of tropical fish, at 0.5 (0.15 on land), to
     * 2.5 blocks; then waits 5 s before being tempted again. 1.12's EntityAITempt only takes walking mobs.
     */
    static class TemptGoal extends EntityAIBase {

        private final EntityAxolotl axolotl;
        private EntityPlayer player;
        private int cooldown;

        TemptGoal(EntityAxolotl axolotl) {
            this.axolotl = axolotl;
            this.setMutexBits(3);
        }

        private static boolean tempting(EntityPlayer player) {
            return PortiumItems.TROPICAL_FISH_BUCKET != null && !player.isSpectator()
                    && (player.getHeldItemMainhand().getItem() == PortiumItems.TROPICAL_FISH_BUCKET || player.getHeldItemOffhand().getItem() == PortiumItems.TROPICAL_FISH_BUCKET);
        }

        @Override
        public boolean shouldExecute() {
            if (this.cooldown > 0) {
                this.cooldown--;
                return false;
            }
            EntityPlayer nearest = this.axolotl.world.getClosestPlayerToEntity(this.axolotl, 10.0D);
            this.player = nearest != null && tempting(nearest) ? nearest : null;
            return this.player != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.player != null && this.player.isEntityAlive() && tempting(this.player) && this.axolotl.getDistanceSq(this.player) < 100.0D;
        }

        @Override
        public void updateTask() {
            this.axolotl.getLookHelper().setLookPositionWithEntity(this.player, this.axolotl.getHorizontalFaceSpeed() + 20, this.axolotl.getVerticalFaceSpeed());
            if (this.axolotl.getDistanceSq(this.player) < 6.25D) this.axolotl.getNavigator().clearPath();
            else this.axolotl.getNavigator().tryMoveToEntityLiving(this.player, 0.5D);
        }

        @Override
        public void resetTask() {
            this.player = null;
            this.cooldown = 100;
            this.axolotl.getNavigator().clearPath();
        }
    }

    /** TryFindWater(6, 0.15): on land, it heads for the nearest water within 6 blocks. */
    static class FindWaterGoal extends EntityAIBase {

        private final EntityCreature mob;
        private BlockPos water;

        FindWaterGoal(EntityCreature mob) {
            this.mob = mob;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (this.mob.isInWater() || !this.mob.onGround || this.mob.getRNG().nextInt(10) != 0) return false;
            BlockPos origin = new BlockPos(this.mob);
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.getAllInBoxMutable(origin.add(-6, -6, -6), origin.add(6, 6, 6))) {
                if (this.mob.world.getBlockState(pos).getMaterial() != Material.WATER) continue;
                if (this.mob.world.getBlockState(pos.up()).getMaterial().blocksMovement()) continue;
                double distance = pos.distanceSq(origin);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = pos.toImmutable();
                }
            }
            this.water = best;
            return best != null;
        }

        @Override
        public void startExecuting() {
            this.mob.getNavigator().tryMoveToXYZ(this.water.getX() + 0.5D, this.water.getY(), this.water.getZ() + 0.5D, 0.15D);
        }

        @Override
        public boolean shouldContinueExecuting() {
            return !this.mob.isInWater() && !this.mob.getNavigator().noPath();
        }
    }
}
