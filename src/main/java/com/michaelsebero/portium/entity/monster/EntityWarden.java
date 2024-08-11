package com.michaelsebero.portium.entity.monster;

import javax.annotation.Nullable;

import com.michaelsebero.portium.block.sculk.Vibration;
import com.michaelsebero.portium.block.sculk.VibrationListener;
import com.michaelsebero.portium.block.sculk.Vibrations;
import com.michaelsebero.portium.entity.AnimationState;
import com.michaelsebero.portium.entity.monster.warden.AngerLevel;
import com.michaelsebero.portium.entity.monster.warden.AngerManagement;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumPotions;
import com.michaelsebero.portium.init.PortiumSounds;

import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The warden (1.19): blind, it finds its way by vibrations (16 blocks) and by smell, growing angry at what it hears and
 * smells until it roars and attacks, with a 30-damage blow or, at range, a sonic boom that ignores armour. It gives
 * darkness to the players near it, emerges from the ground when a shrieker summons it, and digs back down after a
 * minute with nothing to investigate.
 *
 * <p>1.19's brain (WardenAi's activities: emerge, dig, roar, fight, investigate, sniff, idle) is kept as a state
 * machine run each tick, with its memories as countdowns in ticks.
 */
public class EntityWarden extends EntityMob implements VibrationListener {

    private static final DataParameter<Integer> CLIENT_ANGER_LEVEL = EntityDataManager.createKey(EntityWarden.class, DataSerializers.VARINT);
    private static final DataParameter<Byte> POSE = EntityDataManager.createKey(EntityWarden.class, DataSerializers.BYTE);
    public static final byte STANDING = 0, EMERGING = 1, DIGGING = 2, ROARING = 3, SNIFFING = 4;

    public static final int EMERGE_DURATION = 134;
    public static final int ROAR_DURATION = 84;
    private static final int SNIFFING_DURATION = 84;
    private static final int DIGGING_DURATION = 100;
    public static final int DIGGING_COOLDOWN = 1200;
    private static final int SONIC_BOOM_DURATION = 60;
    private static final int SONIC_BOOM_SOUND_TICKS = 34;
    private static final int LISTENER_RANGE = 16;

    public final AnimationState roarAnimationState = new AnimationState();
    public final AnimationState sniffAnimationState = new AnimationState();
    public final AnimationState emergeAnimationState = new AnimationState();
    public final AnimationState diggingAnimationState = new AnimationState();
    public final AnimationState attackAnimationState = new AnimationState();
    public final AnimationState sonicBoomAnimationState = new AnimationState();
    private int tendrilAnimation;
    private int tendrilAnimationO;
    private int heartAnimation;
    private int heartAnimationO;

    final AngerManagement angerManagement = new AngerManagement();

    // ---- The brain's memories, as ticks left (0: absent) ----
    private int digCooldown;
    private int sniffCooldown;
    private int vibrationCooldown;
    private int touchCooldown;
    private int recentProjectile;
    private int sonicBoomCooldown;
    private int attackCoolingDown;
    private int disturbanceTicks;
    @Nullable
    private BlockPos disturbanceLocation;
    @Nullable
    private EntityLivingBase roarTarget;
    @Nullable
    private EntityLivingBase nearestAttackable;

    // ---- Running behaviours: ticks left (0: not running) ----
    private int emergeTicks;
    private int digTicks;
    private int roarTicks;
    private int roarSoundDelay;
    private int sniffTicks;
    private int sonicBoomTicks;
    private int sonicBoomSoundDelay;
    private boolean sonicBoomHit;
    private int idleTicks;

    /** A vibration on its way: where from, what caused it, and the ticks left. */
    @Nullable
    private BlockPos pendingFrom;
    @Nullable
    private Entity pendingSource;
    private int pendingTicks;
    private boolean listening;

    public EntityWarden(World world) {
        super(world);
        this.setSize(0.9F, 2.9F);
        this.experienceValue = 5;
        this.isImmuneToFire = true;
        this.setPathPriority(PathNodeType.RAIL, 0.0F);
        this.setPathPriority(PathNodeType.DAMAGE_OTHER, 8.0F);
        this.setPathPriority(PathNodeType.LAVA, 8.0F);
        this.setPathPriority(PathNodeType.DAMAGE_FIRE, 0.0F);
        this.setPathPriority(PathNodeType.DANGER_FIRE, 0.0F);
    }

    @Override
    protected PathNavigate createNavigator(World world) {
        PathNavigateGround navigator = new PathNavigateGround(this, world);
        navigator.setCanSwim(true);
        navigator.setEnterDoors(true);
        return navigator;
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(500.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3F);
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(30.0D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(CLIENT_ANGER_LEVEL, 0);
        this.dataManager.register(POSE, STANDING);
    }

    // ---- Pose and animations ----

    public byte getPose() {
        return this.dataManager.get(POSE);
    }

    public void setPose(byte pose) {
        this.dataManager.set(POSE, pose);
    }

    public boolean isDiggingOrEmerging() {
        byte pose = this.getPose();
        return pose == DIGGING || pose == EMERGING;
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        if (POSE.equals(key)) {
            switch (this.getPose()) {
                case EMERGING: this.emergeAnimationState.start(this.ticksExisted); break;
                case DIGGING: this.diggingAnimationState.start(this.ticksExisted); break;
                case ROARING: this.roarAnimationState.start(this.ticksExisted); break;
                case SNIFFING: this.sniffAnimationState.start(this.ticksExisted); break;
                default:
            }
            // Digging and emerging, a warden is only a block high (Warden.getDimensions).
            if (this.isDiggingOrEmerging()) this.setSize(0.9F, 1.0F);
            else this.setSize(0.9F, 2.9F);
        }
        super.notifyDataManagerChange(key);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleStatusUpdate(byte id) {
        if (id == 4) {
            this.roarAnimationState.stop();
            this.attackAnimationState.start(this.ticksExisted);
        } else if (id == 61) {
            this.tendrilAnimation = 10;
        } else if (id == 62) {
            this.sonicBoomAnimationState.start(this.ticksExisted);
        } else {
            super.handleStatusUpdate(id);
        }
    }

    public int getClientAngerLevel() {
        return this.dataManager.get(CLIENT_ANGER_LEVEL);
    }

    private int getHeartBeatDelay() {
        float f = (float) this.getClientAngerLevel() / (float) AngerLevel.ANGRY.getMinimumAnger();
        return 40 - MathHelper.floor(MathHelper.clamp(f, 0.0F, 1.0F) * 30.0F);
    }

    public float getTendrilAnimation(float partialTicks) {
        return (this.tendrilAnimationO + (this.tendrilAnimation - this.tendrilAnimationO) * partialTicks) / 10.0F;
    }

    public float getHeartAnimation(float partialTicks) {
        return (this.heartAnimationO + (this.heartAnimation - this.heartAnimationO) * partialTicks) / 10.0F;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            if (this.ticksExisted % this.getHeartBeatDelay() == 0) {
                this.heartAnimation = 10;
                if (!this.isSilent()) {
                    this.world.playSound(this.posX, this.posY, this.posZ, PortiumSounds.ENTITY_WARDEN_HEARTBEAT, this.getSoundCategory(), 5.0F, this.getSoundPitch(), false);
                }
            }
            this.tendrilAnimationO = this.tendrilAnimation;
            if (this.tendrilAnimation > 0) --this.tendrilAnimation;
            this.heartAnimationO = this.heartAnimation;
            if (this.heartAnimation > 0) --this.heartAnimation;
            byte pose = this.getPose();
            if (pose == EMERGING) this.diggingParticles(this.emergeAnimationState);
            else if (pose == DIGGING) this.diggingParticles(this.diggingAnimationState);
        } else {
            this.tickVibration();
        }
    }

    @SideOnly(Side.CLIENT)
    private void diggingParticles(AnimationState state) {
        state.updateTime(this.ticksExisted, 1.0F);
        if (state.getAccumulatedTime() >= 4500L) return;
        BlockPos below = new BlockPos(this.posX, this.posY - 0.2, this.posZ);
        IBlockState ground = this.world.getBlockState(below);
        if (ground.getMaterial() == net.minecraft.block.material.Material.AIR) return;
        int id = net.minecraft.block.Block.getStateId(ground);
        for (int i = 0; i < 30; i++) {
            double x = this.posX + (this.rand.nextFloat() * 1.4F - 0.7F);
            double z = this.posZ + (this.rand.nextFloat() * 1.4F - 0.7F);
            this.world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, x, this.posY, z, 0.0, 0.0, 0.0, id);
        }
    }

    // ---- Spawning and despawning ----

    @Nullable
    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        this.digCooldown = DIGGING_COOLDOWN;
        return super.onInitialSpawn(difficulty, data);
    }

    /** finalizeSpawn with MobSpawnType.TRIGGERED: a summoned warden rises out of the ground. */
    public void startEmerging() {
        this.setPose(EMERGING);
        this.emergeTicks = EMERGE_DURATION;
        this.playSound(PortiumSounds.ENTITY_WARDEN_AGITATED, 5.0F, 1.0F);
        this.playSound(PortiumSounds.ENTITY_WARDEN_EMERGE, 5.0F, 1.0F);
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean canBeLeashedTo(EntityPlayer player) {
        return false;
    }

    @Override
    protected boolean canBeRidden(Entity entity) {
        return false;
    }

    @Override
    public float getBlockPathWeight(BlockPos pos) {
        return 0.0F;
    }

    @Override
    protected boolean isValidLightLevel() {
        return true;
    }

    /**
     * SpawnUtil.trySpawnMob(WARDEN, TRIGGERED, ..., ON_TOP_OF_COLLIDER): tries {@code attempts} columns within
     * {@code xz} of the shrieker, from {@code y} above to {@code y} below, for a full top face with room above.
     */
    @Nullable
    public static EntityWarden trySummon(World world, BlockPos origin, int attempts, int xz, int y) {
        for (int i = 0; i < attempts; i++) {
            int dx = MathHelper.getInt(world.rand, -xz, xz);
            int dz = MathHelper.getInt(world.rand, -xz, xz);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(origin.getX() + dx, origin.getY() + y, origin.getZ() + dz);
            if (!world.getWorldBorder().contains(pos)) continue;
            IBlockState above = world.getBlockState(pos);
            BlockPos abovePos = pos.toImmutable();
            boolean found = false;
            for (int j = y; j >= -y; j--) {
                pos.move(net.minecraft.util.EnumFacing.DOWN);
                IBlockState state = world.getBlockState(pos);
                if (above.getCollisionBoundingBox(world, abovePos) == null && state.getBlockFaceShape(world, pos, net.minecraft.util.EnumFacing.UP) == BlockFaceShape.SOLID) {
                    pos.move(net.minecraft.util.EnumFacing.UP);
                    found = true;
                    break;
                }
                above = state;
                abovePos = pos.toImmutable();
            }
            if (!found) continue;
            EntityWarden warden = new EntityWarden(world);
            warden.setLocationAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, world.rand.nextFloat() * 360.0F, 0.0F);
            if (world.getDifficulty() == EnumDifficulty.PEACEFUL) return null;
            AxisAlignedBB box = warden.getEntityBoundingBox();
            if (!world.checkNoEntityCollision(box, warden) || !world.getCollisionBoxes(warden, box).isEmpty()) continue;
            warden.onInitialSpawn(world.getDifficultyForLocation(pos), null);
            warden.startEmerging();
            world.spawnEntity(warden);
            return warden;
        }
        return null;
    }

    // ---- Darkness ----

    /** Warden.applyDarknessAround: darkness (13 seconds) to the survival players within {@code radius} not already nearly dark. */
    public static void applyDarknessAround(World world, Vec3d pos, @Nullable Entity source, int radius) {
        if (world.isRemote || PortiumPotions.DARKNESS == null || !PortiumPotions.isRegistered(PortiumPotions.DARKNESS)) return;
        for (EntityPlayer player : world.playerEntities) {
            if (!(player instanceof EntityPlayerMP) || !((EntityPlayerMP) player).interactionManager.survivalOrAdventure()) continue;
            if (source != null && source.isOnSameTeam(player)) continue;
            if (player.getDistanceSq(pos.x, pos.y, pos.z) >= (double) radius * radius) continue;
            PotionEffect current = player.getActivePotionEffect(PortiumPotions.DARKNESS);
            if (current != null && current.getDuration() >= 200 - 1) continue;
            player.addPotionEffect(new PotionEffect(PortiumPotions.DARKNESS, 260, 0, false, false));
        }
    }

    // ---- Targets and anger ----

    public boolean canTargetEntity(@Nullable Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return false;
        EntityLivingBase living = (EntityLivingBase) entity;
        if (living.world != this.world || living.isDead || living.getHealth() <= 0.0F || living.getIsInvulnerable()) return false;
        if (living instanceof EntityPlayer && (((EntityPlayer) living).isCreative() || ((EntityPlayer) living).isSpectator())) return false;
        if (this.isOnSameTeam(living) || living instanceof EntityArmorStand || living instanceof EntityWarden) return false;
        return this.world.getWorldBorder().contains(living.getEntityBoundingBox());
    }

    public AngerLevel getAngerLevel() {
        return AngerLevel.byAnger(this.getActiveAnger());
    }

    private int getActiveAnger() {
        return this.angerManagement.getActiveAnger(this.getAttackTarget());
    }

    public AngerManagement getAngerManagement() {
        return this.angerManagement;
    }

    public void clearAnger(Entity entity) {
        this.angerManagement.clearAnger(entity);
    }

    public void increaseAngerAt(@Nullable Entity entity) {
        this.increaseAngerAt(entity, 35, true);
    }

    public void increaseAngerAt(@Nullable Entity entity, int amount, boolean playSound) {
        if (this.isAIDisabled() || !this.canTargetEntity(entity)) return;
        this.refreshDigCooldown();
        boolean notOnPlayer = !(this.getAttackTarget() instanceof EntityPlayer);
        int anger = this.angerManagement.increaseAnger(entity, amount);
        if (entity instanceof EntityPlayer && notOnPlayer && AngerLevel.byAnger(anger).isAngry()) this.setAttackTarget(null);
        if (playSound && this.getPose() != ROARING) this.playSound(this.getAngerLevel().getListeningSound(), 10.0F, this.getSoundPitch());
    }

    @Nullable
    public EntityLivingBase getEntityAngryAt() {
        return this.getAngerLevel().isAngry() ? this.angerManagement.getActiveEntity(this::canTargetEntity) : null;
    }

    /** Warden.setAttackTarget: fights it now, the sonic boom held back 10 seconds. */
    public void startAttacking(EntityLivingBase target) {
        this.roarTarget = null;
        this.setAttackTarget(target);
        this.sonicBoomCooldown = 200;
    }

    /** WardenAi.setDigCooldown: puts off digging down another minute, if the warden is waiting to dig at all. */
    private void refreshDigCooldown() {
        if (this.digCooldown > 0) this.digCooldown = DIGGING_COOLDOWN;
    }

    public void setDisturbanceLocation(BlockPos pos) {
        if (!this.world.getWorldBorder().contains(pos) || this.getEntityAngryAt() != null || this.getAttackTarget() != null) return;
        this.refreshDigCooldown();
        this.sniffCooldown = 100;
        this.disturbanceLocation = pos.toImmutable();
        this.disturbanceTicks = 100;
        this.getNavigator().clearPath();
    }

    @Nullable
    public BlockPos getDisturbanceLocation() {
        return this.disturbanceTicks > 0 ? this.disturbanceLocation : null;
    }

    // ---- Vibrations (Warden.VibrationUser) ----

    @Override
    public BlockPos listenerPos() {
        return new BlockPos(this.posX, this.posY + this.getEyeHeight(), this.posZ);
    }

    @Override
    public int listenerRange() {
        return LISTENER_RANGE;
    }

    @Override
    public boolean isListening() {
        return !this.isDead && this.world.loadedEntityList.contains(this);
    }

    @Override
    public boolean hear(BlockPos from, Vibration vibration, @Nullable Entity source) {
        if (this.pendingFrom != null || this.isAIDisabled() || this.getHealth() <= 0.0F || this.vibrationCooldown > 0 || this.isDiggingOrEmerging()) return false;
        if (!this.world.getWorldBorder().contains(from)) return false;
        if (source instanceof EntityLivingBase && !this.canTargetEntity(source)) return false;
        if (Vibrations.occluded(this.world, from, this.listenerPos())) return false;
        this.pendingFrom = from.toImmutable();
        this.pendingSource = source;
        this.pendingTicks = MathHelper.floor(Math.sqrt(from.distanceSq(this.listenerPos())));
        return true;
    }

    private void tickVibration() {
        if (!this.listening && this.world.loadedEntityList.contains(this)) {
            this.listening = true;
            Vibrations.add(this.world, this);
        }
        if (this.pendingFrom == null || --this.pendingTicks > 0) return;
        BlockPos from = this.pendingFrom;
        Entity source = this.pendingSource;
        this.pendingFrom = null;
        this.pendingSource = null;
        if (this.getHealth() > 0.0F) this.onReceiveVibration(from, source);
    }

    private void onReceiveVibration(BlockPos from, @Nullable Entity source) {
        this.vibrationCooldown = 40;
        this.world.setEntityState(this, (byte) 61);
        this.playSound(PortiumSounds.ENTITY_WARDEN_TENDRIL_CLICKS, 5.0F, this.getSoundPitch());
        Entity owner = source instanceof EntityTNTPrimed ? null : Vibrations.owner(source);
        BlockPos target = from;
        if (owner != null) {
            if (this.getDistanceSq(owner) <= 30.0 * 30.0) {
                if (this.recentProjectile > 0) {
                    if (this.canTargetEntity(owner)) target = new BlockPos(owner);
                    this.increaseAngerAt(owner);
                } else {
                    this.increaseAngerAt(owner, 10, true);
                }
            }
            this.recentProjectile = 100;
        } else {
            this.increaseAngerAt(source);
        }
        if (!this.getAngerLevel().isAngry()) {
            EntityLivingBase active = this.angerManagement.getActiveEntity(this::canTargetEntity);
            if (owner != null || active == null || active == source) this.setDisturbanceLocation(target);
        }
    }

    @Override
    public void setDead() {
        super.setDead();
        Vibrations.remove(this.world, this);
    }

    // ---- The brain ----

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        this.tickMemories();
        if ((this.ticksExisted + this.getEntityId()) % 120 == 0) applyDarknessAround(this.world, this.getPositionVector(), this, 20);
        if (this.ticksExisted % 20 == 0) {
            this.angerManagement.tick(this.world, this::canTargetEntity);
            this.dataManager.set(CLIENT_ANGER_LEVEL, this.getActiveAnger());
        }
        if ((this.ticksExisted + this.getEntityId()) % 20 == 0) this.senseNearestAttackable();
        if (this.isNoDespawnRequired()) this.refreshDigCooldown();
        this.tickBrain();
    }

    private void tickMemories() {
        if (this.digCooldown > 0) --this.digCooldown;
        if (this.sniffCooldown > 0) --this.sniffCooldown;
        if (this.vibrationCooldown > 0) --this.vibrationCooldown;
        if (this.touchCooldown > 0) --this.touchCooldown;
        if (this.recentProjectile > 0) --this.recentProjectile;
        if (this.sonicBoomCooldown > 0) --this.sonicBoomCooldown;
        if (this.attackCoolingDown > 0) --this.attackCoolingDown;
        if (this.disturbanceTicks > 0 && --this.disturbanceTicks == 0) this.disturbanceLocation = null;
    }

    /** WardenEntitySensor: the nearest targetable player within 24 blocks, else the nearest targetable mob. */
    private void senseNearestAttackable() {
        AxisAlignedBB box = this.getEntityBoundingBox().grow(24.0, 24.0, 24.0);
        EntityLivingBase player = null;
        EntityLivingBase mob = null;
        double playerDistance = Double.MAX_VALUE;
        double mobDistance = Double.MAX_VALUE;
        for (EntityLivingBase entity : this.world.getEntitiesWithinAABB(EntityLivingBase.class, box, this::canTargetEntity)) {
            if (entity == this) continue;
            double distance = this.getDistanceSq(entity);
            if (entity instanceof EntityPlayer) {
                if (distance < playerDistance) {
                    player = entity;
                    playerDistance = distance;
                }
            } else if (distance < mobDistance) {
                mob = entity;
                mobDistance = distance;
            }
        }
        this.nearestAttackable = player != null ? player : mob;
    }

    private void tickBrain() {
        // Behaviours that run to their end whatever else happens.
        if (this.emergeTicks > 0) {
            this.getNavigator().clearPath();
            if (--this.emergeTicks == 0 && this.getPose() == EMERGING) this.setPose(STANDING);
            return;
        }
        if (this.digTicks > 0) {
            this.getNavigator().clearPath();
            if (--this.digTicks == 0) this.setDead();
            return;
        }
        if (this.sonicBoomTicks > 0) this.tickSonicBoom();
        if (this.roarTicks > 0) {
            this.tickRoar();
            return;
        }
        // WardenAi.updateActivity: the first activity whose conditions hold.
        EntityLivingBase target = this.getAttackTarget();
        if (this.roarTarget == null && this.digCooldown <= 0) {
            this.tickDig();
        } else if (this.roarTarget != null && target == null) {
            this.startRoar();
        } else if (target != null) {
            this.tickFight(target);
        } else if (this.getDisturbanceLocation() != null) {
            if (!this.trySetRoarTarget()) this.tickInvestigate();
        } else if (this.sniffTicks > 0) {
            if (!this.trySetRoarTarget()) this.tickSniff();
            else this.stopSniff(false);
        } else {
            this.tickIdle();
        }
    }

    /** SetRoarTarget: the entity it is angry at, to roar at. */
    private boolean trySetRoarTarget() {
        if (this.roarTarget != null || this.getAttackTarget() != null) return false;
        EntityLivingBase angryAt = this.getEntityAngryAt();
        if (angryAt == null || !this.canTargetEntity(angryAt)) return false;
        this.roarTarget = angryAt;
        return true;
    }

    private void tickDig() {
        if (this.getAttackTarget() != null || !this.getNavigator().noPath()) return;
        if (!this.onGround && !this.isInWater() && !this.isInLava()) return;
        if (this.onGround) {
            this.setPose(DIGGING);
            this.playSound(PortiumSounds.ENTITY_WARDEN_DIG, 5.0F, 1.0F);
            this.digTicks = DIGGING_DURATION;
        } else {
            this.playSound(PortiumSounds.ENTITY_WARDEN_AGITATED, 5.0F, 1.0F);
            this.setDead();
        }
    }

    private void startRoar() {
        EntityLivingBase target = this.roarTarget;
        this.getNavigator().clearPath();
        this.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        this.setPose(ROARING);
        this.increaseAngerAt(target, 20, false);
        this.roarTicks = ROAR_DURATION;
        this.roarSoundDelay = 25;
    }

    private void tickRoar() {
        if (this.roarTarget == null || this.getAttackTarget() != null) {
            // Attacked while roaring (Warden.hurt took a target): the roar ends.
            this.roarTicks = 0;
            if (this.getPose() == ROARING) this.setPose(STANDING);
            return;
        }
        this.getLookHelper().setLookPositionWithEntity(this.roarTarget, 30.0F, 30.0F);
        if (this.roarSoundDelay > 0 && --this.roarSoundDelay == 0) this.playSound(PortiumSounds.ENTITY_WARDEN_ROAR, 3.0F, 1.0F);
        if (--this.roarTicks > 0) return;
        if (this.getPose() == ROARING) this.setPose(STANDING);
        EntityLivingBase target = this.roarTarget;
        this.roarTarget = null;
        if (this.canTargetEntity(target)) this.startAttacking(target);
    }

    private void tickFight(EntityLivingBase target) {
        this.refreshDigCooldown();
        // StopAttackingIfTargetInvalid.
        if (!this.getAngerLevel().isAngry() || !this.canTargetEntity(target)) {
            if (!this.canTargetEntity(target)) this.clearAnger(target);
            this.setAttackTarget(null);
            this.refreshDigCooldown();
            this.getNavigator().clearPath();
            return;
        }
        this.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        boolean inReach = this.isWithinMeleeAttackRange(target) && this.getEntitySenses().canSee(target);
        // SetWalkTargetFromAttackTargetIfTargetOutOfReach(1.2).
        if (inReach) {
            this.getNavigator().clearPath();
        } else if (this.sonicBoomTicks == 0 && (this.getNavigator().noPath() || this.ticksExisted % 10 == 0)) {
            this.getNavigator().tryMoveToEntityLiving(target, 1.2D);
        }
        // SonicBoom: within 15 blocks across and 20 up or down, once the cooldown is over.
        if (this.sonicBoomTicks == 0 && this.sonicBoomCooldown <= 0 && this.closerThan(target, 15.0, 20.0)) this.startSonicBoom();
        // MeleeAttack(18).
        if (inReach && this.attackCoolingDown <= 0) {
            this.swingArm(net.minecraft.util.EnumHand.MAIN_HAND);
            this.attackEntityAsMob(target);
            this.attackCoolingDown = 18;
        }
    }

    private boolean closerThan(Entity entity, double horizontal, double vertical) {
        double dx = entity.posX - this.posX;
        double dz = entity.posZ - this.posZ;
        return dx * dx + dz * dz < horizontal * horizontal && Math.abs(entity.posY - this.posY) < vertical;
    }

    /** Mob.isWithinMeleeAttackRange: its box grown by 0.83 across meets the target's. */
    private boolean isWithinMeleeAttackRange(EntityLivingBase target) {
        double reach = Math.sqrt(2.04) - 0.6;
        return this.getEntityBoundingBox().grow(reach, 0.0, reach).intersects(target.getEntityBoundingBox());
    }

    private void startSonicBoom() {
        this.sonicBoomTicks = SONIC_BOOM_DURATION;
        this.sonicBoomSoundDelay = SONIC_BOOM_SOUND_TICKS;
        this.sonicBoomHit = false;
        this.attackCoolingDown = SONIC_BOOM_DURATION;
        this.getNavigator().clearPath();
        this.world.setEntityState(this, (byte) 62);
        this.playSound(PortiumSounds.ENTITY_WARDEN_SONIC_CHARGE, 3.0F, 1.0F);
    }

    private void tickSonicBoom() {
        EntityLivingBase target = this.getAttackTarget();
        if (target != null) this.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        if (this.sonicBoomSoundDelay > 0) --this.sonicBoomSoundDelay;
        if (this.sonicBoomSoundDelay == 0 && !this.sonicBoomHit) {
            this.sonicBoomHit = true;
            if (target != null && this.canTargetEntity(target) && this.closerThan(target, 15.0, 20.0)) {
                this.playSound(PortiumSounds.ENTITY_WARDEN_SONIC_BOOM, 3.0F, 1.0F);
                target.attackEntityFrom(sonicBoom(this), 10.0F);
                Vec3d from = this.getPositionVector().add(0.0, 1.6F, 0.0);
                Vec3d direction = target.getPositionEyes(1.0F).subtract(from).normalize();
                double resistance = 1.0 - target.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).getAttributeValue();
                target.addVelocity(direction.x * 2.5 * resistance, direction.y * 0.5 * resistance, direction.z * 2.5 * resistance);
                target.velocityChanged = true;
            }
        }
        if (--this.sonicBoomTicks == 0) this.sonicBoomCooldown = 40;
    }

    /** The sonic boom's damage (1.19's sonic_boom type): through armour and protection. */
    public static DamageSource sonicBoom(Entity warden) {
        return new EntityDamageSource("sonic_boom", warden).setDamageBypassesArmor().setDamageIsAbsolute();
    }

    private void tickInvestigate() {
        BlockPos at = this.getDisturbanceLocation();
        this.getLookHelper().setLookPosition(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 30.0F, 30.0F);
        if (this.getDistanceSqToCenter(at) <= 2.0 * 2.0) {
            this.getNavigator().clearPath();
        } else if (this.getNavigator().noPath() || this.ticksExisted % 20 == 0) {
            this.getNavigator().tryMoveToXYZ(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.7D);
        }
    }

    private void tickSniff() {
        if (--this.sniffTicks > 0) return;
        this.stopSniff(true);
    }

    private void stopSniff(boolean finished) {
        this.sniffTicks = 0;
        if (this.getPose() == SNIFFING) this.setPose(STANDING);
        if (!finished) return;
        EntityLivingBase nearest = this.nearestAttackable;
        if (nearest != null && this.canTargetEntity(nearest) && this.closerThan(nearest, 6.0, 20.0)) {
            this.increaseAngerAt(nearest);
            if (this.getDisturbanceLocation() == null) this.setDisturbanceLocation(new BlockPos(nearest));
        }
    }

    private void tickIdle() {
        if (this.trySetRoarTarget()) return;
        // TryToSniff.
        if (this.sniffCooldown <= 0 && this.nearestAttackable != null && this.getDisturbanceLocation() == null) {
            this.sniffCooldown = 100 + this.rand.nextInt(101);
            this.sniffTicks = SNIFFING_DURATION;
            this.getNavigator().clearPath();
            this.setPose(SNIFFING);
            this.playSound(PortiumSounds.ENTITY_WARDEN_SNIFF, 5.0F, 1.0F);
            return;
        }
        // RunOne: stroll at half speed (2 in 3), or stand for 30 to 60 ticks.
        if (this.idleTicks > 0) {
            --this.idleTicks;
            return;
        }
        if (!this.getNavigator().noPath()) return;
        if (this.rand.nextInt(3) == 0) {
            this.idleTicks = 30 + this.rand.nextInt(31);
            return;
        }
        Vec3d to = net.minecraft.entity.ai.RandomPositionGenerator.getLandPos(this, 10, 7);
        if (to != null) this.getNavigator().tryMoveToXYZ(to.x, to.y, to.z, 0.5D);
        else this.idleTicks = 20;
    }

    // ---- Combat ----

    @Override
    public boolean attackEntityAsMob(Entity target) {
        this.world.setEntityState(this, (byte) 4);
        this.playSound(PortiumSounds.ENTITY_WARDEN_ATTACK_IMPACT, 10.0F, this.getSoundPitch());
        this.sonicBoomCooldown = 40;
        boolean blocking = target instanceof EntityPlayer && ((EntityPlayer) target).isActiveItemStackBlocking();
        float damage = (float) this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        boolean hurt = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        if (hurt) {
            if (target instanceof EntityLivingBase) {
                // Attributes.ATTACK_KNOCKBACK 1.5, as Mob.doHurtTarget applies it.
                ((EntityLivingBase) target).knockBack(this, 0.75F, MathHelper.sin(this.rotationYaw * 0.017453292F), -MathHelper.cos(this.rotationYaw * 0.017453292F));
                this.motionX *= 0.6D;
                this.motionZ *= 0.6D;
            }
            this.applyEnchantments(this, target);
        }
        // Warden.canDisableShield: any blow it lands on a shield disables it.
        if (blocking && target instanceof EntityPlayer) ((EntityPlayer) target).disableShield(true);
        return hurt;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.isDiggingOrEmerging() && !source.canHarmInCreative()) return false;
        boolean hurt = super.attackEntityFrom(source, amount);
        if (!this.world.isRemote && !this.isAIDisabled() && !this.isDiggingOrEmerging()) {
            Entity attacker = source.getTrueSource();
            this.increaseAngerAt(attacker, AngerLevel.ANGRY.getMinimumAnger() + 20, false);
            if (this.getAttackTarget() == null && attacker instanceof EntityLivingBase) {
                boolean indirect = source.getImmediateSource() != attacker;
                if ((!indirect || this.getDistanceSq(attacker) < 5.0 * 5.0) && this.canTargetEntity(attacker)) this.startAttacking((EntityLivingBase) attacker);
            }
        }
        return hurt;
    }

    @Override
    public boolean isImmuneToExplosions() {
        return this.isDiggingOrEmerging();
    }

    @Override
    public boolean canBePushed() {
        return !this.isDiggingOrEmerging() && super.canBePushed();
    }

    @Override
    protected void collideWithEntity(Entity entity) {
        if (!this.world.isRemote && !this.isAIDisabled() && this.touchCooldown <= 0) {
            this.touchCooldown = 20;
            this.increaseAngerAt(entity);
            this.setDisturbanceLocation(new BlockPos(entity));
        }
        super.collideWithEntity(entity);
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        if (PortiumBlocks.SCULK_CATALYST != null) this.entityDropItem(new ItemStack(PortiumBlocks.SCULK_CATALYST), 0.0F);
    }

    // ---- Sounds ----

    @Override
    protected float getSoundVolume() {
        return 4.0F;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.getPose() != ROARING && !this.isDiggingOrEmerging() ? this.getAngerLevel().getAmbientSound() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PortiumSounds.ENTITY_WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PortiumSounds.ENTITY_WARDEN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.block.Block block) {
        this.playSound(PortiumSounds.ENTITY_WARDEN_STEP, 10.0F, 1.0F);
    }

    // ---- Saving ----

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setTag("anger", this.angerManagement.save());
        tag.setInteger("dig_cooldown", this.digCooldown);
        tag.setInteger("emerging", this.emergeTicks);
        tag.setInteger("digging", this.digTicks);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("anger", 9)) this.angerManagement.load(tag.getTagList("anger", 10));
        this.digCooldown = tag.getInteger("dig_cooldown");
        this.emergeTicks = tag.getInteger("emerging");
        this.digTicks = tag.getInteger("digging");
        if (this.emergeTicks > 0) this.setPose(EMERGING);
        else if (this.digTicks > 0) this.setPose(DIGGING);
    }
}
