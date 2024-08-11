package com.michaelsebero.portium.entity.passive;

import com.michaelsebero.portium.entity.AnimationState;
import com.michaelsebero.portium.entity.ai.PathNavigateAmphibious;
import com.michaelsebero.portium.entity.ai.SmoothSwimmingMoveHelper;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSounds;
import com.michaelsebero.portium.world.biome.Biome118;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIPanic;
import com.michaelsebero.portium.entity.ai.TemptGoal;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.stats.StatList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;

/**
 * 1.19's frog. Its brain (FrogAi: ShootTongue, Croak, LongJumpToPreferredBlock, TryFindLand, TryFindLandNearWater,
 * TryLaySpawnOnWaterNearLand) as 1.12 goals: it eats small slimes and magma cubes with its tongue (a magma cube gives a
 * froglight of its colour), croaks, leaps (to lily pads and big dripleaves by preference), heads for land when in
 * water, and after breeding (slime balls) lays frogspawn on water beside the shore. Three variants by biome.
 */
public class EntityFrog extends EntityAnimal {

    private static final DataParameter<Integer> VARIANT = EntityDataManager.createKey(EntityFrog.class, DataSerializers.VARINT);
    private static final DataParameter<Byte> POSE = EntityDataManager.createKey(EntityFrog.class, DataSerializers.BYTE);

    public static final byte STANDING = 0;
    public static final byte LONG_JUMPING = 1;
    public static final byte CROAKING = 2;
    public static final byte USING_TONGUE = 3;

    public final AnimationState jumpAnimationState = new AnimationState();
    public final AnimationState croakAnimationState = new AnimationState();
    public final AnimationState tongueAnimationState = new AnimationState();
    public final AnimationState swimIdleAnimationState = new AnimationState();

    private int longJumpCooldown;
    private boolean midJump;
    private int midJumpTicks;
    private boolean pregnant;
    /** Prey it couldn't reach, kept 100 ticks (at most five): UNREACHABLE_TONGUE_TARGETS. */
    private final Map<UUID, Long> unreachable = new HashMap<>();
    @Nullable
    private Entity tongueTarget;
    private TemptGoal temptTask;

    public enum Variant {
        TEMPERATE("temperate"), WARM("warm"), COLD("cold");

        public final String name;

        Variant(String name) {
            this.name = name;
        }

        static Variant byId(int id) {
            Variant[] values = values();
            return id >= 0 && id < values.length ? values[id] : TEMPERATE;
        }

        static Variant byName(String name) {
            String path = name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
            for (Variant variant : values()) {
                if (variant.name.equals(path)) return variant;
            }
            return TEMPERATE;
        }

        /** 1.19's spawns_cold_variant_frogs and spawns_warm_variant_frogs biome tags, by 1.12's biome dictionary. */
        public static Variant forBiome(Biome biome) {
            if (biome instanceof Biome118 && ((Biome118) biome).kind == Biome118.Kind.MANGROVE_SWAMP) return WARM;
            Set<BiomeDictionary.Type> types = BiomeDictionary.getTypes(biome);
            if (types.contains(BiomeDictionary.Type.SNOWY) || types.contains(BiomeDictionary.Type.END)) return COLD;
            if (types.contains(BiomeDictionary.Type.JUNGLE) || types.contains(BiomeDictionary.Type.SAVANNA) || types.contains(BiomeDictionary.Type.NETHER)
                    || types.contains(BiomeDictionary.Type.MESA)
                    || types.contains(BiomeDictionary.Type.HOT) && (types.contains(BiomeDictionary.Type.SANDY) || types.contains(BiomeDictionary.Type.OCEAN))) {
                return WARM;
            }
            return TEMPERATE;
        }
    }

    public EntityFrog(World world) {
        super(world);
        this.setSize(0.5F, 0.5F);
        this.stepHeight = 1.0F;
        this.moveHelper = new SmoothSwimmingMoveHelper(this, 85, 10, 0.02F, 0.1F, true);
        this.setPathPriority(PathNodeType.WATER, 4.0F);
        this.setPathPriority(PathNodeType.TRAPDOOR, -1.0F);
    }

    @Override
    protected void initEntityAI() {
        this.temptTask = new TemptGoal(this, 1.25D, Items.SLIME_BALL);
        this.tasks.addTask(0, new EntityAIPanic(this, 2.0D));
        this.tasks.addTask(1, new TongueGoal(this));
        this.tasks.addTask(2, new MateGoal(this));
        this.tasks.addTask(3, this.temptTask);
        this.tasks.addTask(4, new LaySpawnGoal(this));
        this.tasks.addTask(5, new LongJumpGoal(this));
        this.tasks.addTask(6, new FindLandGoal(this));
        this.tasks.addTask(7, new IdleGoal(this));
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(9, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget<>(this, EntityLivingBase.class, 10, true, false, this::isPrey));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(10.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(1.0D);
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(10.0D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(VARIANT, Variant.TEMPERATE.ordinal());
        this.dataManager.register(POSE, STANDING);
    }

    @Override
    protected PathNavigate createNavigator(World world) {
        return new PathNavigateAmphibious(this, world);
    }

    public Variant getVariant() {
        return Variant.byId(this.dataManager.get(VARIANT));
    }

    public void setVariant(Variant variant) {
        this.dataManager.set(VARIANT, variant.ordinal());
    }

    public byte getPose() {
        return this.dataManager.get(POSE);
    }

    public void setPose(byte pose) {
        this.dataManager.set(POSE, pose);
    }

    public boolean isPregnant() {
        return this.pregnant;
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        if (POSE.equals(key)) {
            byte pose = this.getPose();
            if (pose == LONG_JUMPING) {
                this.jumpAnimationState.start(this.ticksExisted);
            } else {
                this.jumpAnimationState.stop();
            }
            if (pose == CROAKING) {
                this.croakAnimationState.start(this.ticksExisted);
            } else {
                this.croakAnimationState.stop();
            }
            if (pose == USING_TONGUE) {
                this.tongueAnimationState.start(this.ticksExisted);
            } else {
                this.tongueAnimationState.stop();
            }
        }
        super.notifyDataManagerChange(key);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setString("variant", "minecraft:" + this.getVariant().name);
        compound.setBoolean("portium:Pregnant", this.pregnant);
        compound.setInteger("portium:LongJumpCooldown", this.longJumpCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        if (compound.hasKey("variant", 8)) this.setVariant(Variant.byName(compound.getString("variant")));
        this.pregnant = compound.getBoolean("portium:Pregnant");
        this.longJumpCooldown = compound.getInteger("portium:LongJumpCooldown");
    }

    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        this.setVariant(Variant.forBiome(this.world.getBiome(new BlockPos(this))));
        this.longJumpCooldown = 100 + this.rand.nextInt(41);
        return super.onInitialSpawn(difficulty, data);
    }

    @Override
    public void onUpdate() {
        if (this.world.isRemote) {
            this.swimIdleAnimationState.animateWhen(this.isInWater() && this.limbSwingAmount <= 1.0E-5F, this.ticksExisted);
        }
        super.onUpdate();
    }

    @Override
    protected void updateAITasks() {
        if (this.longJumpCooldown > 0) this.longJumpCooldown--;
        if (!this.unreachable.isEmpty()) {
            long now = this.world.getTotalWorldTime();
            this.unreachable.values().removeIf(until -> until <= now);
        }
        if (this.midJump) {
            this.midJumpTicks++;
            if (this.onGround && this.midJumpTicks > 1 || this.isInWater() || this.isInLava() || this.midJumpTicks > 100) this.land();
        }
        super.updateAITasks();
    }

    /** LongJumpMidJump's stop: lands with a thud, slowed, and waits 100 to 140 ticks for the next leap. */
    private void land() {
        this.midJump = false;
        if (this.onGround) {
            this.motionX *= 0.1D;
            this.motionZ *= 0.1D;
            this.world.playSound(null, this.posX, this.posY, this.posZ, PortiumSounds.ENTITY_FROG_STEP, SoundCategory.NEUTRAL, 2.0F, 1.0F);
        }
        this.setPose(STANDING);
        this.longJumpCooldown = 100 + this.rand.nextInt(41);
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        float previousAmount = this.limbSwingAmount;
        float previousSwing = this.limbSwing;
        if (this.midJump && !this.onGround && !this.isInWater() && !this.isInLava()) {
            // A long jump keeps its speed through the air (no friction).
            this.move(net.minecraft.entity.MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            if (!this.hasNoGravity()) this.motionY -= 0.08D;
        } else if (this.isServerWorld() && this.isInWater()) {
            this.moveRelative(strafe, vertical, forward, this.getAIMoveSpeed());
            this.move(net.minecraft.entity.MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.9D;
            this.motionY *= 0.9D;
            this.motionZ *= 0.9D;
        } else {
            super.travel(strafe, vertical, forward);
        }
        // 1.19's Frog.updateWalkAnimation: 25 times the distance moved (1.12 uses 4), and none mid-leap.
        double dx = this.posX - this.prevPosX;
        double dz = this.posZ - this.prevPosZ;
        float target = this.jumpAnimationState.isStarted() || this.getPose() == LONG_JUMPING ? 0.0F : Math.min(MathHelper.sqrt(dx * dx + dz * dz) * 25.0F, 1.0F);
        this.prevLimbSwingAmount = previousAmount;
        this.limbSwingAmount = previousAmount + (target - previousAmount) * 0.4F;
        this.limbSwing = previousSwing + this.limbSwingAmount;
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
    public void fall(float distance, float damageMultiplier) {
        // 1.19: five less fall damage.
        super.fall(distance - 5.0F / Math.max(damageMultiplier, 0.01F), damageMultiplier);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.getItem() == Items.SLIME_BALL;
    }

    @Override
    @Nullable
    public EntityAgeable createChild(EntityAgeable mate) {
        return null;
    }

    @Override
    public boolean isChild() {
        return false;
    }

    @Override
    public void setGrowingAge(int age) {
        super.setGrowingAge(Math.max(age, 0));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return PortiumSounds.ENTITY_FROG_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PortiumSounds.ENTITY_FROG_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PortiumSounds.ENTITY_FROG_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, Block block) {
        this.playSound(PortiumSounds.ENTITY_FROG_STEP, 0.15F, 1.0F);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 5;
    }

    /** 1.19's checkFrogSpawnRules: grass, mud or mangrove roots below, and light above 8. */
    @Override
    public boolean getCanSpawnHere() {
        BlockPos pos = new BlockPos(this.posX, this.getEntityBoundingBox().minY, this.posZ);
        Block below = this.world.getBlockState(pos.down()).getBlock();
        boolean ground = below == Blocks.GRASS || below == PortiumBlocks.MUD || below == PortiumBlocks.MANGROVE_ROOTS || below == PortiumBlocks.MUDDY_MANGROVE_ROOTS;
        int light = Math.max(this.world.getLightFor(EnumSkyBlock.SKY, pos) - this.world.getSkylightSubtracted(), this.world.getLightFor(EnumSkyBlock.BLOCK, pos));
        return ground && light > 8 && this.world.checkNoEntityCollision(this.getEntityBoundingBox())
                && this.world.getCollisionBoxes(this, this.getEntityBoundingBox()).isEmpty() && !this.world.containsAnyLiquid(this.getEntityBoundingBox());
    }

    /** Frog.canEat: a slime or magma cube of the smallest size. */
    public static boolean canEat(EntityLivingBase entity) {
        return entity instanceof EntitySlime && ((EntitySlime) entity).getSlimeSize() == 1
                && (entity.getClass() == EntitySlime.class || entity instanceof EntityMagmaCube);
    }

    /** FrogAttackablesSensor: edible, within 10 blocks, not one it failed to reach, and not while breeding. */
    private boolean isPrey(@Nullable EntityLivingBase entity) {
        return entity != null && !this.isInLove() && canEat(entity) && entity.isEntityAlive() && this.getDistanceSq(entity) < 100.0D
                && !this.unreachable.containsKey(entity.getUniqueID());
    }

    private void markUnreachable(EntityLivingBase target) {
        if (this.unreachable.size() >= 5 && !this.unreachable.containsKey(target.getUniqueID())) {
            Iterator<UUID> oldest = this.unreachable.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
        this.unreachable.put(target.getUniqueID(), this.world.getTotalWorldTime() + 100L);
    }

    private boolean busy() {
        return this.midJump || this.getPose() != STANDING || this.getAttackTarget() != null || this.isInLove() || this.temptTask != null && this.temptTask.isRunning();
    }

    private boolean isTempted() {
        return this.temptTask != null && this.temptTask.isRunning();
    }

    /** FrogAi.isAcceptableLandingSpot. */
    private boolean isAcceptableLandingSpot(BlockPos pos) {
        BlockPos below = pos.down();
        if (this.world.getBlockState(pos).getMaterial().isLiquid() || this.world.getBlockState(below).getMaterial().isLiquid()
                || this.world.getBlockState(pos.up()).getMaterial().isLiquid()) {
            return false;
        }
        IBlockState at = this.world.getBlockState(pos);
        IBlockState under = this.world.getBlockState(below);
        if (prefersJumpTo(at) || prefersJumpTo(under)) return true;
        PathNodeType type = this.getNavigator().getNodeProcessor().getPathNodeType(this.world, pos.getX(), pos.getY(), pos.getZ());
        PathNodeType typeBelow = this.getNavigator().getNodeProcessor().getPathNodeType(this.world, below.getX(), below.getY(), below.getZ());
        if (type == PathNodeType.TRAPDOOR || at.getMaterial() == Material.AIR && typeBelow == PathNodeType.TRAPDOOR) return true;
        return under.isOpaqueCube() && this.getPathPriority(type) == 0.0F;
    }

    /** The frog_prefer_jump_to block tag: lily pads and big dripleaves. */
    private static boolean prefersJumpTo(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.WATERLILY || block != null && block == PortiumBlocks.BIG_DRIPLEAF;
    }

    /** Frog.spawnChildFromBreeding: no child; the frog that bred is pregnant and will lay frogspawn. */
    private void breed(EntityFrog mate) {
        EntityPlayerMP player = this.getLoveCause();
        if (player == null && mate.getLoveCause() != null) player = mate.getLoveCause();
        if (player != null) {
            player.addStat(StatList.ANIMALS_BRED);
            CriteriaTriggers.BRED_ANIMALS.trigger(player, this, mate, null);
        }
        this.setGrowingAge(6000);
        mate.setGrowingAge(6000);
        this.resetInLove();
        mate.resetInLove();
        this.world.setEntityState(this, (byte) 18);
        if (this.world.getGameRules().getBoolean("doMobLoot")) {
            this.world.spawnEntity(new EntityXPOrb(this.world, this.posX, this.posY, this.posZ, this.rand.nextInt(7) + 1));
        }
        this.pregnant = true;
    }

    /** Whether the frog stands in water (the IS_IN_WATER sensor). */
    private boolean inWater() {
        return this.world.getBlockState(new BlockPos(this)).getMaterial() == Material.WATER || this.isInWater();
    }

    /** AnimalMakeLove for frogs: walks to a frog in love, and after 60 ticks together, breeds. */
    static class MateGoal extends EntityAIBase {

        private final EntityFrog frog;
        @Nullable
        private EntityFrog mate;
        private int ticks;

        MateGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.frog.isInLove()) return false;
            this.mate = null;
            double best = Double.MAX_VALUE;
            for (EntityFrog other : this.frog.world.getEntitiesWithinAABB(EntityFrog.class, this.frog.getEntityBoundingBox().grow(8.0D))) {
                if (other != this.frog && other.isInLove() && this.frog.getDistanceSq(other) < best) {
                    best = this.frog.getDistanceSq(other);
                    this.mate = other;
                }
            }
            return this.mate != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.mate != null && this.mate.isEntityAlive() && this.mate.isInLove() && this.frog.isInLove() && this.ticks < 60;
        }

        @Override
        public void resetTask() {
            this.mate = null;
            this.ticks = 0;
        }

        @Override
        public void updateTask() {
            this.frog.getLookHelper().setLookPositionWithEntity(this.mate, 10.0F, this.frog.getVerticalFaceSpeed());
            this.frog.getNavigator().tryMoveToEntityLiving(this.mate, 1.0D);
            if (++this.ticks >= 60 && this.frog.getDistanceSq(this.mate) < 9.0D) this.frog.breed(this.mate);
        }
    }

    /** ShootTongue: walks up to its prey, and from within 1.75 blocks pulls it in with its tongue and eats it. */
    static class TongueGoal extends EntityAIBase {

        private enum State { MOVE_TO_TARGET, CATCH_ANIMATION, EAT_ANIMATION, DONE }

        private final EntityFrog frog;
        private State state = State.DONE;
        private int eatAnimationTimer;
        private int calculatePathCounter;
        private int timeout;

        TongueGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = this.frog.getAttackTarget();
            if (target == null || !target.isEntityAlive() || this.frog.midJump) return false;
            if (!this.canPathfindTo(target)) {
                this.frog.setAttackTarget(null);
                this.frog.markUnreachable(target);
                return false;
            }
            return this.frog.getPose() != CROAKING && canEat(target);
        }

        private boolean canPathfindTo(EntityLivingBase target) {
            Path path = this.frog.getNavigator().getPathToEntityLiving(target);
            if (path == null) return false;
            PathPoint end = path.getFinalPathPoint();
            if (end == null) return false;
            BlockPos at = new BlockPos(target);
            double dx = end.x - at.getX();
            double dy = end.y - at.getY();
            double dz = end.z - at.getZ();
            return Math.sqrt(dx * dx + dy * dy + dz * dz) < 1.75D;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.frog.getAttackTarget() != null && this.state != State.DONE && this.frog.getRevengeTarget() == null && this.timeout < 100;
        }

        @Override
        public void startExecuting() {
            EntityLivingBase target = this.frog.getAttackTarget();
            this.frog.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
            this.frog.tongueTarget = target;
            this.frog.getNavigator().tryMoveToEntityLiving(target, 2.0D);
            this.calculatePathCounter = 10;
            this.timeout = 0;
            this.state = State.MOVE_TO_TARGET;
        }

        @Override
        public void resetTask() {
            this.frog.setAttackTarget(null);
            this.frog.tongueTarget = null;
            this.frog.setPose(STANDING);
            this.state = State.DONE;
        }

        @Override
        public void updateTask() {
            this.timeout++;
            EntityLivingBase target = this.frog.getAttackTarget();
            if (target == null) return;
            this.frog.tongueTarget = target;
            this.frog.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
            switch (this.state) {
                case MOVE_TO_TARGET:
                    if (target.getDistance(this.frog) < 1.75F) {
                        this.frog.world.playSound(null, this.frog.posX, this.frog.posY, this.frog.posZ, PortiumSounds.ENTITY_FROG_TONGUE, SoundCategory.NEUTRAL, 2.0F, 1.0F);
                        this.frog.setPose(USING_TONGUE);
                        Vec3d pull = new Vec3d(this.frog.posX - target.posX, this.frog.posY - target.posY, this.frog.posZ - target.posZ).normalize().scale(0.75D);
                        target.motionX = pull.x;
                        target.motionY = pull.y;
                        target.motionZ = pull.z;
                        target.velocityChanged = true;
                        this.frog.getNavigator().clearPath();
                        this.eatAnimationTimer = 0;
                        this.state = State.CATCH_ANIMATION;
                    } else if (this.calculatePathCounter <= 0) {
                        this.frog.getNavigator().tryMoveToEntityLiving(target, 2.0D);
                        this.calculatePathCounter = 10;
                    } else {
                        --this.calculatePathCounter;
                    }
                    break;
                case CATCH_ANIMATION:
                    if (this.eatAnimationTimer++ >= 6) {
                        this.state = State.EAT_ANIMATION;
                        this.eat();
                    }
                    break;
                case EAT_ANIMATION:
                    if (this.eatAnimationTimer >= 10) {
                        this.state = State.DONE;
                    } else {
                        ++this.eatAnimationTimer;
                    }
                    break;
                default:
                    break;
            }
        }

        private void eat() {
            this.frog.world.playSound(null, this.frog.posX, this.frog.posY, this.frog.posZ, PortiumSounds.ENTITY_FROG_EAT, SoundCategory.NEUTRAL, 2.0F, 1.0F);
            Entity prey = this.frog.tongueTarget;
            if (prey != null && prey.isEntityAlive()) {
                float damage = (float) this.frog.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
                prey.attackEntityFrom(DamageSource.causeMobDamage(this.frog), damage);
                this.frog.setLastAttackedEntity(prey);
                // Swallowed whole: no death animation.
                if (!prey.isEntityAlive()) prey.setDead();
            }
        }
    }

    /** Croak: on land and standing, puffs its throat for 60 ticks. Chosen as 1.19's idle RunOne chooses it. */
    private int croakTicks = -1;

    /**
     * The idle RunOne (stroll 1, walk to what it looks at 1, croak 3, nothing 2) on land, and the swim GateBehavior in
     * water (swim about, stroll, or float).
     */
    static class IdleGoal extends EntityAIBase {

        private final EntityFrog frog;

        IdleGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (this.frog.midJump || !this.frog.getNavigator().noPath() || this.frog.getPose() != STANDING) return false;
            return this.frog.rand.nextInt(10) == 0;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.frog.croakTicks >= 0 && this.frog.croakTicks < 60 || !this.frog.getNavigator().noPath();
        }

        @Override
        public void startExecuting() {
            int roll = this.frog.rand.nextInt(7);
            if (this.frog.inWater()) {
                Vec3d target = RandomPositionGenerator.findRandomTarget(this.frog, 10, 7);
                if (target != null) this.frog.getNavigator().tryMoveToXYZ(target.x, target.y, target.z, roll < 4 ? 0.75D : 1.0D);
            } else if (roll < 2) {
                Vec3d target = RandomPositionGenerator.getLandPos(this.frog, 10, 7);
                if (target != null) this.frog.getNavigator().tryMoveToXYZ(target.x, target.y, target.z, 1.0D);
            } else if (roll < 5 && !this.frog.isInLava()) {
                this.frog.setPose(CROAKING);
                this.frog.croakTicks = 0;
            }
        }

        @Override
        public void updateTask() {
            if (this.frog.croakTicks >= 0) this.frog.croakTicks++;
        }

        @Override
        public void resetTask() {
            if (this.frog.croakTicks >= 0) {
                this.frog.croakTicks = -1;
                if (this.frog.getPose() == CROAKING) this.frog.setPose(STANDING);
            }
        }
    }

    /** TryFindLand (8 blocks, 1.5 speed): in water, every 60 ticks, swims for the nearest dry, solid-floored spot. */
    static class FindLandGoal extends EntityAIBase {

        private final EntityFrog frog;
        private long nextTry;

        FindLandGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.frog.inWater() || this.frog.getAttackTarget() != null || !this.frog.getNavigator().noPath()) return false;
            long now = this.frog.world.getTotalWorldTime();
            if (now < this.nextTry) return false;
            this.nextTry = now + 60L;
            return true;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return false;
        }

        @Override
        public void startExecuting() {
            BlockPos origin = new BlockPos(this.frog);
            for (BlockPos pos : withinManhattan(origin, 8)) {
                if (pos.getX() == origin.getX() && pos.getZ() == origin.getZ()) continue;
                IBlockState state = this.frog.world.getBlockState(pos);
                if (state.getMaterial().isLiquid() || state.getCollisionBoundingBox(this.frog.world, pos) != Block.NULL_AABB) continue;
                if (!this.frog.world.getBlockState(pos.down()).isSideSolid(this.frog.world, pos.down(), EnumFacing.UP)) continue;
                this.frog.getNavigator().tryMoveToXYZ(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.5D);
                return;
            }
        }
    }

    /**
     * TryFindLandNearWater and TryLaySpawnOnWaterNearLand: a pregnant frog walks to land beside still water, and lays
     * frogspawn on the water next to it.
     */
    static class LaySpawnGoal extends EntityAIBase {

        private final EntityFrog frog;
        private long nextSearch;

        LaySpawnGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            return this.frog.pregnant && !this.frog.midJump && this.frog.getAttackTarget() == null;
        }

        @Override
        public void updateTask() {
            if (this.frog.inWater()) {
                if (this.frog.getNavigator().noPath()) {
                    Vec3d target = RandomPositionGenerator.getLandPos(this.frog, 8, 4);
                    if (target != null) this.frog.getNavigator().tryMoveToXYZ(target.x, target.y, target.z, 1.0D);
                }
                return;
            }
            if (this.frog.onGround && this.tryLay()) return;
            long now = this.frog.world.getTotalWorldTime();
            if (this.frog.getNavigator().noPath() && now >= this.nextSearch) {
                this.nextSearch = now + 40L;
                BlockPos origin = new BlockPos(this.frog);
                World world = this.frog.world;
                search:
                for (BlockPos pos : withinManhattan(origin, 8)) {
                    if (pos.getX() == origin.getX() && pos.getZ() == origin.getZ()) continue;
                    if (world.getBlockState(pos).getCollisionBoundingBox(world, pos) != Block.NULL_AABB) continue;
                    if (world.getBlockState(pos.down()).getCollisionBoundingBox(world, pos.down()) == Block.NULL_AABB) continue;
                    for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                        BlockPos next = pos.offset(side);
                        if (world.isAirBlock(next) && world.getBlockState(next.down()).getMaterial() == Material.WATER) {
                            this.frog.getNavigator().tryMoveToXYZ(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.0D);
                            break search;
                        }
                    }
                }
            }
        }

        /** TryLaySpawnOnWaterNearLand: water beside the block it stands on, with air above it, gets the frogspawn. */
        private boolean tryLay() {
            World world = this.frog.world;
            BlockPos below = new BlockPos(this.frog).down();
            for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                BlockPos water = below.offset(side);
                IBlockState state = com.michaelsebero.portium.world.waterlog.Waterlogging.withWater(world, water);
                if (state.getCollisionBoundingBox(world, water) != Block.NULL_AABB && !state.getMaterial().isLiquid()) continue;
                if (!com.michaelsebero.portium.block.wild.BlockFrogspawn.isWaterSource(state)) continue;
                BlockPos above = water.up();
                if (!world.isAirBlock(above) || PortiumBlocks.FROGSPAWN == null) continue;
                world.setBlockState(above, PortiumBlocks.FROGSPAWN.getDefaultState(), 3);
                world.playSound(null, this.frog.posX, this.frog.posY, this.frog.posZ, PortiumSounds.ENTITY_FROG_LAY_SPAWN, SoundCategory.BLOCKS, 1.0F, 1.0F);
                this.frog.pregnant = false;
                return true;
            }
            return false;
        }
    }

    /** BlockPos.withinManhattan: positions within {@code radius} of the origin on each axis, nearest (by Manhattan distance) first. */
    static List<BlockPos> withinManhattan(BlockPos origin, int radius) {
        List<BlockPos> positions = new ArrayList<>();
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-radius, -radius, -radius), origin.add(radius, radius, radius))) positions.add(pos);
        positions.sort((a, b) -> Integer.compare(manhattan(a, origin), manhattan(b, origin)));
        return positions;
    }

    private static int manhattan(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY()) + Math.abs(a.getZ() - b.getZ());
    }

    /**
     * LongJumpToPreferredBlock (2 up or down, 4 across, at most 1.5 fast, half the time wanting a lily pad or big
     * dripleaf) and LongJumpMidJump: after 40 ticks of aiming, leaps to a spot it can't walk to.
     */
    static class LongJumpGoal extends EntityAIBase {

        private static final int[] ANGLES = {65, 70, 75, 80};
        private final EntityFrog frog;
        private final List<Jump> candidates = new ArrayList<>();
        private final List<Jump> notPreferred = new ArrayList<>();
        private boolean wantPreferred;
        private Jump chosen;
        private Vec3d initialPosition;
        private int findJumpTries;
        private int preparing;

        LongJumpGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(7);
        }

        @Override
        public boolean shouldExecute() {
            if (this.frog.longJumpCooldown > 0 || this.frog.busy() || this.frog.isTempted() || this.frog.pregnant || this.frog.inWater()) return false;
            if (!this.frog.getNavigator().noPath()) return false;
            boolean ok = this.frog.onGround && !this.frog.isInWater() && !this.frog.isInLava() && !isHoney(this.frog.world.getBlockState(new BlockPos(this.frog)));
            if (!ok) this.frog.longJumpCooldown = (100 + this.frog.rand.nextInt(41)) / 2;
            return ok;
        }

        private static boolean isHoney(IBlockState state) {
            return state.getBlock().getRegistryName() != null && "honey_block".equals(state.getBlock().getRegistryName().getPath());
        }

        @Override
        public void startExecuting() {
            this.chosen = null;
            this.findJumpTries = 20;
            this.candidates.clear();
            this.notPreferred.clear();
            this.wantPreferred = this.frog.rand.nextFloat() < 0.5F;
            this.initialPosition = this.frog.getPositionVector();
            BlockPos origin = new BlockPos(this.frog);
            for (BlockPos pos : BlockPos.getAllInBox(origin.add(-4, -2, -4), origin.add(4, 2, 4))) {
                if (pos.equals(origin)) continue;
                this.candidates.add(new Jump(pos, MathHelper.ceil(pos.distanceSq(origin))));
            }
        }

        @Override
        public boolean shouldContinueExecuting() {
            if (this.frog.midJump) return true;
            boolean go = this.initialPosition != null && this.initialPosition.equals(this.frog.getPositionVector()) && this.findJumpTries > 0
                    && !this.frog.isInWater() && (this.chosen != null || !this.candidates.isEmpty());
            if (!go) this.frog.longJumpCooldown = (100 + this.frog.rand.nextInt(41)) / 2;
            return go;
        }

        @Override
        public boolean isInterruptible() {
            return this.chosen == null && !this.frog.midJump;
        }

        @Override
        public void updateTask() {
            if (this.frog.midJump) return;
            if (this.chosen != null) {
                BlockPos target = this.chosen.target;
                this.frog.getLookHelper().setLookPosition(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D, 30.0F, 30.0F);
                if (++this.preparing >= 40) {
                    this.frog.rotationYaw = this.frog.renderYawOffset;
                    Vec3d vector = this.chosen.vector;
                    double length = vector.length();
                    net.minecraft.potion.PotionEffect boost = this.frog.getActivePotionEffect(net.minecraft.init.MobEffects.JUMP_BOOST);
                    double boosted = length + (boost != null ? 0.1F * (boost.getAmplifier() + 1) : 0.0D);
                    vector = vector.scale(boosted / length);
                    this.frog.motionX = vector.x;
                    this.frog.motionY = vector.y;
                    this.frog.motionZ = vector.z;
                    this.frog.velocityChanged = true;
                    this.frog.midJump = true;
                    this.frog.midJumpTicks = 0;
                    this.frog.setPose(LONG_JUMPING);
                    this.frog.world.playSound(null, this.frog.posX, this.frog.posY, this.frog.posZ, PortiumSounds.ENTITY_FROG_LONG_JUMP, SoundCategory.NEUTRAL, 1.0F, 1.0F);
                }
                return;
            }
            --this.findJumpTries;
            this.pickCandidate();
        }

        private void pickCandidate() {
            while (!this.candidates.isEmpty() || this.wantPreferred && !this.notPreferred.isEmpty()) {
                Jump jump = this.next();
                if (jump == null) return;
                BlockPos target = jump.target;
                if (target.getX() == MathHelper.floor(this.frog.posX) && target.getZ() == MathHelper.floor(this.frog.posZ)) continue;
                if (!this.frog.isAcceptableLandingSpot(target)) continue;
                Vec3d vector = this.optimalJumpVector(new Vec3d(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D));
                if (vector == null) continue;
                this.frog.getLookHelper().setLookPosition(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D, 30.0F, 30.0F);
                Path path = this.frog.getNavigator().getPathToPos(target);
                if (path != null && reaches(path, target)) continue;
                jump.vector = vector;
                this.chosen = jump;
                this.preparing = 0;
                this.frog.getNavigator().clearPath();
                return;
            }
        }

        /** LongJumpToPreferredBlock.getJumpCandidate: half the time, a jump onto a preferred block first. */
        @Nullable
        private Jump next() {
            if (!this.wantPreferred) return this.pickWeighted();
            while (!this.candidates.isEmpty()) {
                Jump jump = this.pickWeighted();
                if (jump == null) break;
                if (prefersJumpTo(this.frog.world.getBlockState(jump.target.down()))) return jump;
                this.notPreferred.add(jump);
            }
            return this.notPreferred.isEmpty() ? null : this.notPreferred.remove(0);
        }

        @Nullable
        private Jump pickWeighted() {
            int total = 0;
            for (Jump jump : this.candidates) total += jump.weight;
            if (total <= 0) {
                this.candidates.clear();
                return null;
            }
            int roll = this.frog.rand.nextInt(total);
            for (Iterator<Jump> it = this.candidates.iterator(); it.hasNext();) {
                Jump jump = it.next();
                roll -= jump.weight;
                if (roll < 0) {
                    it.remove();
                    return jump;
                }
            }
            return null;
        }

        private static boolean reaches(Path path, BlockPos target) {
            PathPoint end = path.getFinalPathPoint();
            return end != null && end.x == target.getX() && end.y == target.getY() && end.z == target.getZ();
        }

        /** The first angle (in a shuffled order) whose arc reaches the spot without hitting anything. */
        @Nullable
        private Vec3d optimalJumpVector(Vec3d target) {
            List<Integer> angles = new ArrayList<>();
            for (int angle : ANGLES) angles.add(angle);
            java.util.Collections.shuffle(angles, this.frog.rand);
            for (int angle : angles) {
                Vec3d vector = this.jumpVectorForAngle(target, angle);
                if (vector != null) return vector;
            }
            return null;
        }

        @Nullable
        private Vec3d jumpVectorForAngle(Vec3d target, int degrees) {
            Vec3d from = this.frog.getPositionVector();
            Vec3d inset = new Vec3d(target.x - from.x, 0.0D, target.z - from.z).normalize().scale(0.5D);
            target = target.subtract(inset);
            Vec3d offset = target.subtract(from);
            float angle = degrees * (float) Math.PI / 180.0F;
            double yaw = Math.atan2(offset.z, offset.x);
            double horizontalSq = offset.x * offset.x + offset.z * offset.z;
            double horizontal = Math.sqrt(horizontalSq);
            double rise = offset.y;
            double sin2 = Math.sin(2.0F * angle);
            double cosSq = Math.pow(Math.cos(angle), 2.0D);
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            double sinYaw = Math.sin(yaw);
            double cosYaw = Math.cos(yaw);
            double speedSq = horizontalSq * 0.08D / (horizontal * sin2 - 2.0D * rise * cosSq);
            if (speedSq < 0.0D) return null;
            double speed = Math.sqrt(speedSq);
            if (speed > 1.5D) return null;
            double horizontalSpeed = speed * cos;
            double verticalSpeed = speed * sin;
            int steps = MathHelper.ceil(horizontal / horizontalSpeed) * 2;
            double travelled = 0.0D;
            Vec3d previous = null;
            for (int i = 0; i < steps - 1; ++i) {
                travelled += horizontal / steps;
                double height = sin / cos * travelled - Math.pow(travelled, 2.0D) * 0.08D / (2.0D * speedSq * Math.pow(cos, 2.0D));
                Vec3d point = new Vec3d(from.x + travelled * cosYaw, from.y + height, from.z + travelled * sinYaw);
                if (previous != null && !this.isClearTransition(previous, point)) return null;
                previous = point;
            }
            return new Vec3d(horizontalSpeed * cosYaw, verticalSpeed, horizontalSpeed * sinYaw).scale(0.95F);
        }

        /** Whether its long-jumping box (0.7 of its size) can move between the two points. */
        private boolean isClearTransition(Vec3d from, Vec3d to) {
            float width = this.frog.width * 0.7F;
            float height = this.frog.height * 0.7F;
            Vec3d step = to.subtract(from);
            double size = Math.min(width, height);
            int count = MathHelper.ceil(step.length() / size);
            Vec3d direction = step.normalize();
            Vec3d at = from;
            for (int i = 0; i < count; ++i) {
                at = i == count - 1 ? to : at.add(direction.scale(size * 0.9F));
                AxisAlignedBB box = new AxisAlignedBB(at.x - width / 2.0D, at.y, at.z - width / 2.0D, at.x + width / 2.0D, at.y + height, at.z + width / 2.0D);
                if (!this.frog.world.getCollisionBoxes(this.frog, box).isEmpty()) return false;
            }
            return true;
        }

        private static final class Jump {
            final BlockPos target;
            final int weight;
            Vec3d vector;

            Jump(BlockPos target, int weight) {
                this.target = target;
                this.weight = weight;
            }
        }
    }
}
