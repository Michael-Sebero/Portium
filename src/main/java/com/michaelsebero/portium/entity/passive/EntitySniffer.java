package com.michaelsebero.portium.entity.passive;

import com.michaelsebero.portium.entity.AnimationState;
import com.michaelsebero.portium.init.Content120;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.20's sniffer (Sniffer, SnifferAi): sniffs the air, walks to a block it can dig (dirt, grass, podzol, moss, mud...),
 * digs up a torchflower seed or pitcher pod, stands up happy, and waits eight minutes before sniffing again; never the
 * same block twice of its last twenty. Breeding drops a sniffer egg. Its state machine is one AI task here.
 */
public class EntitySniffer extends EntityAnimal {

    public enum State { IDLING, FEELING_HAPPY, SCENTING, SNIFFING, SEARCHING, DIGGING, RISING }

    private static final float WIDTH = 1.9F, HEIGHT = 1.75F;
    private static final int SNIFFING_COOLDOWN_TICKS = 9600;
    private static final DataParameter<Integer> STATE = EntityDataManager.createKey(EntitySniffer.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> DROP_SEED_AT_TICK = EntityDataManager.createKey(EntitySniffer.class, DataSerializers.VARINT);

    public final AnimationState feelingHappyAnimationState = new AnimationState();
    public final AnimationState scentingAnimationState = new AnimationState();
    public final AnimationState sniffingAnimationState = new AnimationState();
    public final AnimationState diggingAnimationState = new AnimationState();
    public final AnimationState risingAnimationState = new AnimationState();
    private final List<Long> explored = new ArrayList<>();
    private int sniffCooldown;
    private boolean tempted;
    private boolean panicking;
    private State shownState = State.IDLING;

    public EntitySniffer(World world) {
        super(world);
        setSize(WIDTH, HEIGHT);
        setPathPriority(PathNodeType.WATER, -1.0F);
        setPathPriority(PathNodeType.DAMAGE_OTHER, -1.0F);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIPanic(this, 2.0D) {
            @Override
            public void startExecuting() {
                resetSniffing();
                EntitySniffer.this.panicking = true;
                super.startExecuting();
            }

            @Override
            public void resetTask() {
                super.resetTask();
                EntitySniffer.this.panicking = false;
            }
        });
        this.tasks.addTask(2, new SnifferMate());
        this.tasks.addTask(3, new EntityAITempt(this, 1.25D, false, java.util.Collections.singleton(seeds())) {
            @Override
            public void startExecuting() {
                resetSniffing();
                EntitySniffer.this.tempted = true;
                super.startExecuting();
            }

            @Override
            public void resetTask() {
                super.resetTask();
                EntitySniffer.this.tempted = false;
            }
        });
        this.tasks.addTask(4, new SnifferBrain());
        this.tasks.addTask(5, new EntityAIWanderAvoidWater(this, 1.0D) {
            @Override
            public boolean shouldExecute() {
                return getState() == State.IDLING && super.shouldExecute();
            }
        });
        this.tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(7, new EntityAILookIdle(this));
    }

    private static Item seeds() {
        return Content120.TORCHFLOWER_SEEDS != null ? Content120.TORCHFLOWER_SEEDS : net.minecraft.init.Items.WHEAT_SEEDS;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(14.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.1D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(STATE, 0);
        this.dataManager.register(DROP_SEED_AT_TICK, 0);
    }

    public State getState() {
        int state = this.dataManager.get(STATE);
        return state >= 0 && state < State.values().length ? State.values()[state] : State.IDLING;
    }

    private void setState(State state) {
        this.dataManager.set(STATE, state.ordinal());
    }

    public boolean isSearching() {
        return getState() == State.SEARCHING;
    }

    /** Sniffer.transitionTo, with its sounds. */
    public EntitySniffer transitionTo(State state) {
        switch (state) {
            case SCENTING:
                playSound(PortiumSounds.ENTITY_SNIFFER_SCENTING, 1.0F, isChild() ? 1.3F : 1.0F);
                break;
            case SNIFFING:
                playSound(PortiumSounds.ENTITY_SNIFFER_SNIFFING, 1.0F, 1.0F);
                break;
            case DIGGING:
                this.dataManager.set(DROP_SEED_AT_TICK, this.ticksExisted + 120);
                break;
            case RISING:
                playSound(PortiumSounds.ENTITY_SNIFFER_DIGGING_STOP, 1.0F, 1.0F);
                break;
            case FEELING_HAPPY:
                playSound(PortiumSounds.ENTITY_SNIFFER_HAPPY, 1.0F, 1.0F);
                break;
            default:
                break;
        }
        setState(state);
        return this;
    }

    void resetSniffing() {
        this.digTarget = null;
        this.searchTarget = null;
        transitionTo(State.IDLING);
    }

    public boolean canSniff() {
        return !this.tempted && !this.panicking && !isInWater() && !isInLove() && this.onGround && !isRiding();
    }

    private BlockPos headBlock() {
        Vec3d head = headPosition();
        return new BlockPos(head.x, this.posY + 0.2D, head.z);
    }

    private Vec3d headPosition() {
        float yaw = this.rotationYaw * 0.017453292F;
        return new Vec3d(this.posX - MathHelper.sin(yaw) * 2.25D, this.posY, this.posZ + MathHelper.cos(yaw) * 2.25D);
    }

    /** {@code sniffer_diggable_block}. */
    public static boolean isDiggable(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.DIRT || block == Blocks.GRASS) return true;
        if (block.getRegistryName() == null) return false;
        String name = block.getRegistryName().getPath();
        return name.equals("rooted_dirt") || name.equals("moss_block") || name.equals("mud") || name.equals("muddy_mangrove_roots");
    }

    boolean canDig() {
        return !this.panicking && !this.tempted && !isChild() && !isInWater() && this.onGround && !isRiding() && canDig(headBlock().down());
    }

    private boolean canDig(BlockPos pos) {
        if (!isDiggable(this.world.getBlockState(pos)) || this.explored.contains(pos.toLong())) return false;
        Path path = getNavigator().getPathToPos(pos);
        return path != null;
    }

    @Nullable
    private BlockPos calculateDigPosition() {
        for (int i = 0; i < 5; i++) {
            Vec3d spot = RandomPositionGenerator.getLandPos(this, 10 + 2 * i, 3);
            if (spot == null) continue;
            BlockPos below = new BlockPos(spot).down();
            if (this.world.getWorldBorder().contains(below) && canDig(below)) return below;
        }
        return null;
    }

    private void dropSeed() {
        if (this.world.isRemote || this.dataManager.get(DROP_SEED_AT_TICK) != this.ticksExisted) return;
        Item seed = this.rand.nextBoolean() ? Content120.TORCHFLOWER_SEEDS : Content120.PITCHER_POD;
        if (seed == null) return;
        BlockPos head = headBlock();
        EntityItem item = new EntityItem(this.world, head.getX(), head.getY(), head.getZ(), new ItemStack(seed));
        item.setDefaultPickupDelay();
        this.world.spawnEntity(item);
        playSound(PortiumSounds.ENTITY_SNIFFER_DROP_SEED, 1.0F, 1.0F);
    }

    private void diggingParticles() {
        long time = this.diggingAnimationState.getAccumulatedTime();
        if (time > 1700L && time < 6000L) {
            BlockPos head = headBlock();
            IBlockState below = this.world.getBlockState(head.down());
            for (int i = 0; i < 30; i++) {
                this.world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, head.getX() + 0.5D, head.getY() - 0.15D, head.getZ() + 0.5D, 0.0D, 0.0D, 0.0D,
                        Block.getStateId(below));
            }
            if (this.ticksExisted % 10 == 0) {
                this.world.playSound(this.posX, this.posY, this.posZ, below.getBlock().getSoundType(below, this.world, head.down(), this).getHitSound(),
                        getSoundCategory(), 0.5F, 0.5F, false);
            }
        }
    }

    private void storeExploredPosition(BlockPos pos) {
        this.explored.add(0, pos.toLong());
        while (this.explored.size() > 20) this.explored.remove(this.explored.size() - 1);
    }

    @Override
    public void onUpdate() {
        State state = getState();
        if (state == State.DIGGING) {
            if (this.world.isRemote) diggingParticles();
            dropSeed();
        } else if (state == State.SEARCHING && this.world.isRemote && this.ticksExisted % 20 == 0) {
            this.world.playSound(this.posX, this.posY, this.posZ, PortiumSounds.ENTITY_SNIFFER_SEARCHING, getSoundCategory(), 1.0F, 1.0F, false);
        }
        super.onUpdate();
        if (this.sniffCooldown > 0) this.sniffCooldown--;
        if (this.world.isRemote && state != this.shownState) {
            this.shownState = state;
            this.diggingAnimationState.stop();
            this.sniffingAnimationState.stop();
            this.risingAnimationState.stop();
            this.feelingHappyAnimationState.stop();
            this.scentingAnimationState.stop();
            switch (state) {
                case SCENTING: this.scentingAnimationState.startIfStopped(this.ticksExisted); break;
                case SNIFFING: this.sniffingAnimationState.startIfStopped(this.ticksExisted); break;
                case DIGGING: this.diggingAnimationState.startIfStopped(this.ticksExisted); break;
                case RISING: this.risingAnimationState.startIfStopped(this.ticksExisted); break;
                case FEELING_HAPPY: this.feelingHappyAnimationState.startIfStopped(this.ticksExisted); break;
                default: break;
            }
        }
        // Digging dimensions: 0.4 lower.
        float height = (state == State.DIGGING ? HEIGHT - 0.4F : HEIGHT) * (isChild() ? 0.5F : 1.0F);
        if (Math.abs(this.height - height) > 1.0E-4F) setSize(WIDTH * (isChild() ? 0.5F : 1.0F), height);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.getItem() == seeds();
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        if (!(other instanceof EntitySniffer)) return false;
        State mine = getState(), theirs = ((EntitySniffer) other).getState();
        return mine != State.SNIFFING && mine != State.SEARCHING && mine != State.DIGGING && mine != State.RISING
                && theirs != State.SNIFFING && theirs != State.SEARCHING && theirs != State.DIGGING && theirs != State.RISING && super.canMateWith(other);
    }

    @Nullable
    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntitySniffer(this.world);
    }

    @Override
    public void onDeath(DamageSource cause) {
        transitionTo(State.IDLING);
        super.onDeath(cause);
    }

    @Override
    public float getEyeHeight() {
        return this.height * 0.6F;
    }

    @Override
    public double getMountedYOffset() {
        return 1.8D;
    }

    @Override
    public int getVerticalFaceSpeed() {
        return 50;
    }

    @Override
    public int getHorizontalFaceSpeed() {
        return 50;
    }

    @Override
    public void setGrowingAge(int age) {
        super.setGrowingAge(age);
    }

    /** Sniffer.setBaby: a baby sniffer takes two days to grow. */
    public void makeBaby() {
        setGrowingAge(-48000);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        State state = getState();
        return state == State.DIGGING || state == State.SEARCHING ? null : PortiumSounds.ENTITY_SNIFFER_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PortiumSounds.ENTITY_SNIFFER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PortiumSounds.ENTITY_SNIFFER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, Block block) {
        playSound(PortiumSounds.ENTITY_SNIFFER_STEP, 0.15F, 1.0F);
    }

    @Override
    public boolean processInteract(EntityPlayer player, net.minecraft.util.EnumHand hand) {
        boolean food = isBreedingItem(player.getHeldItem(hand));
        boolean used = super.processInteract(player, hand);
        if (used && food) {
            this.world.playSound(null, this.posX, this.posY, this.posZ, PortiumSounds.ENTITY_SNIFFER_EAT, getSoundCategory(), 1.0F,
                    0.8F + this.rand.nextFloat() * 0.4F);
        }
        return used;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        NBTTagList list = new NBTTagList();
        for (long pos : this.explored) list.appendTag(new NBTTagLong(pos));
        compound.setTag("portium:ExploredPositions", list);
        compound.setInteger("portium:SniffCooldown", this.sniffCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.explored.clear();
        NBTTagList list = compound.getTagList("portium:ExploredPositions", 4);
        for (int i = 0; i < list.tagCount(); i++) this.explored.add(((NBTTagLong) list.get(i)).getLong());
        this.sniffCooldown = compound.getInteger("portium:SniffCooldown");
    }

    @Override
    protected net.minecraft.util.ResourceLocation getLootTable() {
        return null;
    }

    // SnifferAi's sniffing, searching, digging, rising, feeling happy and scenting, as one task.
    @Nullable
    private BlockPos searchTarget;
    @Nullable
    private BlockPos digTarget;

    class SnifferBrain extends EntityAIBase {
        private int ticks;
        private int duration;

        SnifferBrain() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!canSniff() || getState() != State.IDLING) return false;
            if (EntitySniffer.this.sniffCooldown <= 0 && !isChild() && EntitySniffer.this.rand.nextInt(120) == 0) {
                begin(State.SNIFFING, 40 + EntitySniffer.this.rand.nextInt(41));
                return true;
            }
            if (EntitySniffer.this.rand.nextInt(240) == 0) {
                begin(State.SCENTING, 40 + EntitySniffer.this.rand.nextInt(41));
                return true;
            }
            return false;
        }

        private void begin(State state, int duration) {
            this.ticks = 0;
            this.duration = duration;
            transitionTo(state);
        }

        @Override
        public void startExecuting() {
            getNavigator().clearPath();
        }

        @Override
        public boolean shouldContinueExecuting() {
            return getState() != State.IDLING && !EntitySniffer.this.panicking && !EntitySniffer.this.tempted;
        }

        @Override
        public void updateTask() {
            this.ticks++;
            switch (getState()) {
                case SNIFFING:
                    if (!canSniff()) {
                        transitionTo(State.IDLING);
                    } else if (this.ticks >= this.duration) {
                        BlockPos target = calculateDigPosition();
                        if (target == null) {
                            transitionTo(State.IDLING);
                        } else {
                            EntitySniffer.this.searchTarget = target;
                            getNavigator().tryMoveToXYZ(target.getX() + 0.5D, target.getY() + 1.0D, target.getZ() + 0.5D, 1.25D);
                            begin(State.SEARCHING, 600);
                        }
                    }
                    break;
                case SEARCHING: {
                    BlockPos target = EntitySniffer.this.searchTarget;
                    if (!canSniff() || target == null || this.ticks >= this.duration) {
                        resetSniffing();
                        break;
                    }
                    if (getNavigator().noPath()) {
                        if (canDig()) {
                            EntitySniffer.this.digTarget = headBlock().down();
                            begin(State.DIGGING, 160 + EntitySniffer.this.rand.nextInt(21));
                        } else if (getDistanceSq(target.up()) > 4.0D) {
                            resetSniffing();
                        } else {
                            getLookHelper().setLookPosition(target.getX() + 0.5D, target.getY() + 1.0D, target.getZ() + 0.5D, 30.0F, 30.0F);
                            resetSniffing();
                        }
                    }
                    break;
                }
                case DIGGING:
                    getNavigator().clearPath();
                    if (this.ticks >= this.duration) {
                        // Timed out: the dig is done, eight minutes before the next.
                        EntitySniffer.this.sniffCooldown = SNIFFING_COOLDOWN_TICKS;
                        begin(State.RISING, 40);
                    } else if (!canDig() || isInLove()) {
                        resetSniffing();
                    }
                    break;
                case RISING:
                    getNavigator().clearPath();
                    if (this.ticks >= this.duration) {
                        if (EntitySniffer.this.digTarget != null) storeExploredPosition(EntitySniffer.this.digTarget);
                        EntitySniffer.this.digTarget = null;
                        begin(State.FEELING_HAPPY, 40 + EntitySniffer.this.rand.nextInt(61));
                    }
                    break;
                case FEELING_HAPPY:
                case SCENTING:
                    if (this.ticks >= this.duration) transitionTo(State.IDLING);
                    break;
                default:
                    break;
            }
        }

        @Override
        public void resetTask() {
            if (getState() != State.IDLING) resetSniffing();
        }
    }

    /** AnimalMakeLove for sniffers: the pair makes an egg, not a baby (Sniffer.spawnChildFromBreeding). */
    class SnifferMate extends EntityAIBase {
        @Nullable
        private EntitySniffer mate;
        private int spawnBabyDelay;

        SnifferMate() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!isInLove()) return false;
            this.mate = null;
            double best = Double.MAX_VALUE;
            for (EntitySniffer other : EntitySniffer.this.world.getEntitiesWithinAABB(EntitySniffer.class, getEntityBoundingBox().grow(8.0D))) {
                if (other != EntitySniffer.this && canMateWith(other) && getDistanceSq(other) < best) {
                    best = getDistanceSq(other);
                    this.mate = other;
                }
            }
            if (this.mate != null) resetSniffing();
            return this.mate != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.mate != null && this.mate.isEntityAlive() && this.mate.isInLove() && this.spawnBabyDelay < 60;
        }

        @Override
        public void resetTask() {
            this.mate = null;
            this.spawnBabyDelay = 0;
        }

        @Override
        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(this.mate, 10.0F, getVerticalFaceSpeed());
            getNavigator().tryMoveToEntityLiving(this.mate, 1.0D);
            if (++this.spawnBabyDelay >= 60 && getDistanceSq(this.mate) < 9.0D) layEgg();
        }

        private void layEgg() {
            setGrowingAge(6000);
            this.mate.setGrowingAge(6000);
            resetInLove();
            this.mate.resetInLove();
            Block egg = Content120.SNIFFER_EGG;
            if (egg != null) {
                EntityItem item = new EntityItem(EntitySniffer.this.world, EntitySniffer.this.posX, EntitySniffer.this.posY, EntitySniffer.this.posZ, new ItemStack(egg));
                item.setDefaultPickupDelay();
                EntitySniffer.this.world.spawnEntity(item);
            }
            playSound(PortiumSounds.ENTITY_SNIFFER_EGG_PLOP, 1.0F, (EntitySniffer.this.rand.nextFloat() - EntitySniffer.this.rand.nextFloat()) * 0.2F + 0.5F);
            if (EntitySniffer.this.world.getGameRules().getBoolean("doMobLoot")) {
                EntitySniffer.this.world.spawnEntity(new net.minecraft.entity.item.EntityXPOrb(EntitySniffer.this.world, EntitySniffer.this.posX,
                        EntitySniffer.this.posY, EntitySniffer.this.posZ, EntitySniffer.this.rand.nextInt(7) + 1));
            }
        }
    }
}
