package com.michaelsebero.portium.entity.passive;

import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.MoverType;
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
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * 1.17's goat, its brain (GoatAi, RamTarget, PrepareRamNearestTarget, LongJumpToRandomPos, LongJumpMidJump) as 1.12
 * goals. It rams the nearest living thing it can see (not goats) every 30 s to 5 min (screaming goats every 5-15 s),
 * leaps up to 5 blocks to ledges it can't walk to every 30-60 s, takes 10 less fall damage, gives milk and is bred
 * with wheat. One goat in fifty, and of their kids, screams.
 */
public class EntityGoat extends EntityAnimal {

    private static final DataParameter<Boolean> SCREAMING = EntityDataManager.createKey(EntityGoat.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> LEFT_HORN = EntityDataManager.createKey(EntityGoat.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> RIGHT_HORN = EntityDataManager.createKey(EntityGoat.class, DataSerializers.BOOLEAN);
    /** Entity events: lowering the head to ram, and raising it. */
    private static final byte LOWER_HEAD = 58, RAISE_HEAD = 59;

    private boolean loweringHead;
    private int lowerHeadTick;
    private int ramCooldown;
    private int longJumpCooldown;
    /** Mid-jump, it keeps its speed through the air (1.17's discardFriction) and lands with a step. */
    private boolean midJump;
    private int midJumpTicks;
    private EntityAITempt temptTask;

    public EntityGoat(World world) {
        super(world);
        this.setSize(0.9F, 1.3F);
    }

    @Override
    protected void initEntityAI() {
        this.temptTask = new EntityAITempt(this, 1.25D, Items.WHEAT, false);
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIPanic(this, 2.0D));
        this.tasks.addTask(2, new EntityAIMate(this, 1.0D));
        this.tasks.addTask(3, this.temptTask);
        this.tasks.addTask(4, new RamGoal(this));
        this.tasks.addTask(5, new LongJumpGoal(this));
        this.tasks.addTask(6, new EntityAIFollowParent(this, 1.25D));
        this.tasks.addTask(7, new EntityAIWanderAvoidWater(this, 1.0D));
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(9, new EntityAILookIdle(this));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(10.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.2F);
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(2.0D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(SCREAMING, false);
        this.dataManager.register(LEFT_HORN, true);
        this.dataManager.register(RIGHT_HORN, true);
    }

    public boolean hasLeftHorn() {
        return this.dataManager.get(LEFT_HORN);
    }

    public boolean hasRightHorn() {
        return this.dataManager.get(RIGHT_HORN);
    }

    /** 1.19.3: the goat's horn, its instrument fixed by the goat (seeded by its UUID), regular or screaming. */
    public ItemStack createHorn() {
        net.minecraft.item.Item horn = com.michaelsebero.portium.init.Content120.GOAT_HORN;
        if (horn == null) return ItemStack.EMPTY;
        return com.michaelsebero.portium.item.ItemGoatHorn.random(horn, isScreamingGoat(), new java.util.Random(getUniqueID().hashCode()));
    }

    /** 1.19.3's Goat.dropHorn: one of its horns (either, if it has both) falls off as an item. */
    public boolean dropHorn() {
        boolean left = hasLeftHorn(), right = hasRightHorn();
        if (!left && !right) return false;
        DataParameter<Boolean> which = !left ? RIGHT_HORN : !right ? LEFT_HORN : this.rand.nextBoolean() ? LEFT_HORN : RIGHT_HORN;
        this.dataManager.set(which, false);
        ItemStack horn = createHorn();
        if (!horn.isEmpty()) {
            net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(this.world, this.posX, this.posY, this.posZ, horn);
            item.motionX = (this.rand.nextFloat() * 0.4F) - 0.2F;
            item.motionY = 0.3F + this.rand.nextFloat() * 0.4F;
            item.motionZ = (this.rand.nextFloat() * 0.4F) - 0.2F;
            this.world.spawnEntity(item);
        }
        return true;
    }

    /** 1.19's {@code snaps_goat_horn}: natural logs, stone, packed ice and the iron, coal, copper and emerald ores. */
    static boolean snapsHorn(net.minecraft.block.state.IBlockState state) {
        net.minecraft.block.Block block = state.getBlock();
        if (block instanceof net.minecraft.block.BlockLog || block == net.minecraft.init.Blocks.STONE || block == net.minecraft.init.Blocks.PACKED_ICE
                || block == net.minecraft.init.Blocks.IRON_ORE || block == net.minecraft.init.Blocks.COAL_ORE || block == net.minecraft.init.Blocks.EMERALD_ORE) {
            return true;
        }
        return block.getRegistryName() != null && block.getRegistryName().getPath().equals("copper_ore");
    }

    @Override
    protected void onGrowingAdult() {
        super.onGrowingAdult();
        this.dataManager.set(LEFT_HORN, true);
        this.dataManager.set(RIGHT_HORN, true);
    }

    public boolean isScreamingGoat() {
        return this.dataManager.get(SCREAMING);
    }

    public void setScreamingGoat(boolean screaming) {
        this.dataManager.set(SCREAMING, screaming);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setBoolean("IsScreamingGoat", this.isScreamingGoat());
        compound.setBoolean("HasLeftHorn", hasLeftHorn());
        compound.setBoolean("HasRightHorn", hasRightHorn());
        compound.setInteger("portium:RamCooldown", this.ramCooldown);
        compound.setInteger("portium:LongJumpCooldown", this.longJumpCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.setScreamingGoat(compound.getBoolean("IsScreamingGoat"));
        if (compound.hasKey("HasLeftHorn")) this.dataManager.set(LEFT_HORN, compound.getBoolean("HasLeftHorn"));
        if (compound.hasKey("HasRightHorn")) this.dataManager.set(RIGHT_HORN, compound.getBoolean("HasRightHorn"));
        this.ramCooldown = compound.getInteger("portium:RamCooldown");
        this.longJumpCooldown = compound.getInteger("portium:LongJumpCooldown");
    }

    @Nullable
    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        this.longJumpCooldown = 600 + this.rand.nextInt(601);
        this.ramCooldown = 600 + this.rand.nextInt(5401);
        this.setScreamingGoat(this.rand.nextDouble() < 0.02D);
        return super.onInitialSpawn(difficulty, data);
    }

    @Override
    public EntityGoat createChild(EntityAgeable mate) {
        EntityGoat kid = new EntityGoat(this.world);
        kid.setScreamingGoat(mate instanceof EntityGoat && ((EntityGoat) mate).isScreamingGoat() || this.rand.nextDouble() < 0.02D);
        return kid;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.getItem() == Items.WHEAT;
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.getItem() == Items.BUCKET && !this.isChild()) {
            player.playSound(this.isScreamingGoat() ? PortiumSounds.ENTITY_GOAT_SCREAMING_MILK : PortiumSounds.ENTITY_GOAT_MILK, 1.0F, 1.0F);
            if (!player.capabilities.isCreativeMode) {
                stack.shrink(1);
                if (stack.isEmpty()) player.setHeldItem(hand, new ItemStack(Items.MILK_BUCKET));
                else if (!player.inventory.addItemStackToInventory(new ItemStack(Items.MILK_BUCKET))) player.dropItem(new ItemStack(Items.MILK_BUCKET), false);
            } else if (!player.inventory.hasItemStack(new ItemStack(Items.MILK_BUCKET))) {
                player.inventory.addItemStackToInventory(new ItemStack(Items.MILK_BUCKET));
            }
            return true;
        }
        boolean food = this.isBreedingItem(stack);
        boolean used = super.processInteract(player, hand);
        if (used && food && !this.world.isRemote) {
            this.world.playSound(null, this.posX, this.posY, this.posZ, this.isScreamingGoat() ? PortiumSounds.ENTITY_GOAT_SCREAMING_EAT : PortiumSounds.ENTITY_GOAT_EAT,
                    SoundCategory.NEUTRAL, 1.0F, 0.8F + this.rand.nextFloat() * 0.4F);
        }
        return used;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isScreamingGoat() ? PortiumSounds.ENTITY_GOAT_SCREAMING_AMBIENT : PortiumSounds.ENTITY_GOAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return this.isScreamingGoat() ? PortiumSounds.ENTITY_GOAT_SCREAMING_HURT : PortiumSounds.ENTITY_GOAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isScreamingGoat() ? PortiumSounds.ENTITY_GOAT_SCREAMING_DEATH : PortiumSounds.ENTITY_GOAT_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, Block block) {
        this.playSound(PortiumSounds.ENTITY_GOAT_STEP, 0.15F, 1.0F);
    }

    /** 1.17 takes 10 off the fall damage, which is a fall 10 blocks shorter at this multiplier. */
    @Override
    public void fall(float distance, float damageMultiplier) {
        super.fall(damageMultiplier > 0.0F ? distance - 10.0F / damageMultiplier : distance, damageMultiplier);
    }

    /** The head turns at most 15 degrees from the body (1.17's getMaxHeadYRot). */
    @Override
    public void setRotationYawHead(float rotation) {
        float difference = MathHelper.clamp(MathHelper.wrapDegrees(rotation - this.renderYawOffset), -15.0F, 15.0F);
        super.setRotationYawHead(this.renderYawOffset + difference);
    }

    @Override
    public void handleStatusUpdate(byte id) {
        if (id == LOWER_HEAD) this.loweringHead = true;
        else if (id == RAISE_HEAD) this.loweringHead = false;
        else super.handleStatusUpdate(id);
    }

    /** The head's extra pitch while it lowers it to ram, up to 30 degrees over a second. */
    public float getRammingXHeadRot() {
        return this.lowerHeadTick / 20.0F * 30.0F * ((float) Math.PI / 180.0F);
    }

    @Override
    public void onLivingUpdate() {
        this.lowerHeadTick = MathHelper.clamp(this.loweringHead ? this.lowerHeadTick + 1 : this.lowerHeadTick - 2, 0, 20);
        super.onLivingUpdate();
        if (this.world.isRemote) return;
        if (this.ramCooldown > 0) this.ramCooldown--;
        if (this.longJumpCooldown > 0) this.longJumpCooldown--;
        if (this.midJump) {
            this.midJumpTicks++;
            if (this.onGround && this.midJumpTicks > 1 || this.isInWater() || this.isInLava()) this.land();
        }
    }

    private void land() {
        this.midJump = false;
        if (this.onGround) {
            this.motionX *= 0.1D;
            this.motionY *= 0.1D;
            this.motionZ *= 0.1D;
            this.playSound(PortiumSounds.ENTITY_GOAT_STEP, 1.0F, 1.0F);
        }
        this.longJumpCooldown = 600 + this.rand.nextInt(601);
    }

    /** Mid-jump it keeps its speed through the air, only falling (1.17's discardFriction), as the jump was aimed for. */
    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (this.midJump && !this.onGround && !this.isInWater() && !this.isInLava()) {
            this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            if (!this.hasNoGravity()) this.motionY -= 0.08D;
            return;
        }
        super.travel(strafe, vertical, forward);
    }

    boolean isTempted() {
        return this.temptTask != null && this.temptTask.isRunning();
    }

    private boolean busy() {
        return this.isTempted() || this.isInLove() || this.midJump;
    }

    private boolean ramTargetable(EntityLivingBase target) {
        if (target == this || !target.isEntityAlive() || target instanceof EntityGoat || !this.world.getWorldBorder().contains(target.getEntityBoundingBox())) return false;
        if (target instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) target;
            if (player.isSpectator() || player.isCreative() || this.world.getDifficulty() == EnumDifficulty.PEACEFUL) return false;
        }
        if (target instanceof EntityAxolotl && ((EntityAxolotl) target).isPlayingDead()) return false;
        return !this.isOnSameTeam(target);
    }

    private boolean isWalkable(BlockPos pos) {
        PathNavigate navigator = this.getNavigator();
        return navigator.canEntityStandOnPos(pos)
                && this.getPathPriority(navigator.getNodeProcessor().getPathNodeType(this.world, pos.getX(), pos.getY(), pos.getZ())) == 0.0F;
    }

    private static boolean reaches(@Nullable Path path, BlockPos target) {
        if (path == null) return false;
        PathPoint end = path.getFinalPathPoint();
        return end != null && end.x == target.getX() && end.y == target.getY() && end.z == target.getZ();
    }

    /** RamTarget and PrepareRamNearestTarget: walk to a spot 4-7 blocks from the target in line with it, wait a second with the head down, then charge. */
    static class RamGoal extends EntityAIBase {

        private final EntityGoat goat;
        private EntityLivingBase target;
        private BlockPos start;
        private BlockPos targetPos;
        /** Ticks spent at the run-up spot with the head down; -1 until it gets there. */
        private int waitedAtStart = -1;
        private Vec3d ramTarget;
        private Vec3d ramDirection;
        private int ticks;

        RamGoal(EntityGoat goat) {
            this.goat = goat;
            this.setMutexBits(7);
        }

        @Override
        public boolean shouldExecute() {
            // 1.17's sensor looks every 20 ticks; this looks every 10.
            if (this.goat.ramCooldown > 0 || this.goat.busy() || !this.goat.onGround || this.goat.ticksExisted % 10 != 0) return false;
            List<EntityLivingBase> nearby = this.goat.world.getEntitiesWithinAABB(EntityLivingBase.class, this.goat.getEntityBoundingBox().grow(16.0D, 16.0D, 16.0D),
                    entity -> entity != null && this.goat.ramTargetable(entity) && this.goat.getDistanceSq(entity) <= 256.0D && this.goat.canEntityBeSeen(entity));
            if (nearby.isEmpty()) return false;
            nearby.sort(Comparator.comparingDouble(this.goat::getDistanceSq));
            // As 1.17: only the closest is tried, and failing to find a run-up waits the shortest cooldown.
            if (this.choose(nearby.get(0))) return true;
            this.goat.ramCooldown = this.goat.isScreamingGoat() ? 100 : 600;
            return false;
        }

        private boolean choose(EntityLivingBase candidate) {
            this.waitedAtStart = -1;
            Optional<BlockPos> spot = this.startPosition(candidate);
            if (!spot.isPresent()) {
                this.target = null;
                return false;
            }
            this.target = candidate;
            this.start = spot.get();
            this.targetPos = new BlockPos(candidate);
            return true;
        }

        private Optional<BlockPos> startPosition(EntityLivingBase candidate) {
            BlockPos origin = new BlockPos(candidate);
            if (!this.goat.isWalkable(origin)) return Optional.empty();
            List<BlockPos> spots = new ArrayList<>();
            for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
                BlockPos pos = origin;
                for (int i = 0; i < 7; i++) {
                    BlockPos next = pos.offset(direction);
                    if (!this.goat.isWalkable(next)) break;
                    pos = next;
                }
                if (Math.abs(pos.getX() - origin.getX()) + Math.abs(pos.getZ() - origin.getZ()) >= 4) spots.add(pos);
            }
            BlockPos here = new BlockPos(this.goat);
            spots.sort(Comparator.comparingDouble(here::distanceSq));
            for (BlockPos spot : spots) {
                if (spot.equals(here) || reaches(this.goat.getNavigator().getPathToPos(spot), spot)) return Optional.of(spot);
            }
            return Optional.empty();
        }

        @Override
        public void startExecuting() {
            this.ticks = 0;
            this.ramTarget = null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            if (this.ticks > (this.ramTarget == null ? 160 : 200)) return false;
            if (this.ramTarget != null) return true;
            return this.target != null && this.target.isEntityAlive();
        }

        @Override
        public void updateTask() {
            this.ticks++;
            if (this.ramTarget != null) {
                this.ram();
                return;
            }
            if (this.target == null) return;
            this.goat.getLookHelper().setLookPositionWithEntity(this.target, 30.0F, 30.0F);
            if (!new BlockPos(this.target).equals(this.targetPos)) {
                this.goat.world.setEntityState(this.goat, RAISE_HEAD);
                this.goat.getNavigator().clearPath();
                if (!this.choose(this.target)) this.target = null;
                return;
            }
            BlockPos here = new BlockPos(this.goat);
            if (!here.equals(this.start)) {
                if (this.goat.getNavigator().noPath()) {
                    this.goat.getNavigator().tryMoveToXYZ(this.start.getX() + 0.5D, this.start.getY(), this.start.getZ() + 0.5D, 1.25D);
                }
                return;
            }
            this.goat.getNavigator().clearPath();
            this.goat.world.setEntityState(this.goat, LOWER_HEAD);
            if (++this.waitedAtStart >= 20) {
                // The near edge of the target's block, seen from here.
                double dx = 0.5D * Math.signum(this.targetPos.getX() - here.getX());
                double dz = 0.5D * Math.signum(this.targetPos.getZ() - here.getZ());
                this.ramTarget = new Vec3d(this.targetPos.getX() + 0.5D + dx, this.targetPos.getY(), this.targetPos.getZ() + 0.5D + dz);
                this.goat.world.playSound(null, this.goat.posX, this.goat.posY, this.goat.posZ,
                        this.goat.isScreamingGoat() ? PortiumSounds.ENTITY_GOAT_SCREAMING_PREPARE_RAM : PortiumSounds.ENTITY_GOAT_PREPARE_RAM,
                        SoundCategory.HOSTILE, 1.0F, this.goat.getSoundPitch());
                this.ramDirection = new Vec3d(here.getX() - this.ramTarget.x, 0.0D, here.getZ() - this.ramTarget.z).normalize();
                this.goat.getNavigator().tryMoveToXYZ(this.ramTarget.x, this.ramTarget.y, this.ramTarget.z, 3.0D);
                this.ticks = 0;
            }
        }

        private void ram() {
            AxisAlignedBB box = this.goat.getEntityBoundingBox();
            List<EntityLivingBase> hit = this.goat.world.getEntitiesWithinAABB(EntityLivingBase.class, box, entity -> entity != null && this.goat.ramTargetable(entity));
            if (!hit.isEmpty()) {
                EntityLivingBase victim = hit.get(0);
                EntityLivingBase revenge = victim.getRevengeTarget();
                float damage = this.goat.isChild() ? 1.0F : (float) this.goat.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
                victim.attackEntityFrom(DamageSource.causeMobDamage(this.goat), damage);
                // 1.17's ram damage is setNoAggro: the victim doesn't turn on the goat for it.
                victim.setRevengeTarget(revenge);
                PotionEffect speed = this.goat.getActivePotionEffect(MobEffects.SPEED);
                PotionEffect slowness = this.goat.getActivePotionEffect(MobEffects.SLOWNESS);
                float effects = 0.25F * ((speed != null ? speed.getAmplifier() + 1 : 0) - (slowness != null ? slowness.getAmplifier() + 1 : 0));
                float force = MathHelper.clamp(this.goat.getAIMoveSpeed() * 1.65F, 0.2F, 3.0F) + effects;
                float blocked = victim instanceof EntityPlayer && ((EntityPlayer) victim).isActiveItemStackBlocking() ? 0.5F : 1.0F;
                victim.knockBack(this.goat, blocked * force * (this.goat.isChild() ? 1.0F : 2.5F), this.ramDirection.x, this.ramDirection.z);
                this.goat.world.playSound(null, this.goat.posX, this.goat.posY, this.goat.posZ,
                        this.goat.isScreamingGoat() ? PortiumSounds.ENTITY_GOAT_SCREAMING_RAM_IMPACT : PortiumSounds.ENTITY_GOAT_RAM_IMPACT,
                        SoundCategory.HOSTILE, 1.0F, 1.0F);
                this.ramTarget = null;
                this.target = null;
            } else if (this.rammedHornBreakingBlock()) {
                // 1.19.3: a ram into a log, stone or ore knocks a horn off.
                this.goat.world.playSound(null, this.goat.posX, this.goat.posY, this.goat.posZ,
                        this.goat.isScreamingGoat() ? PortiumSounds.ENTITY_GOAT_SCREAMING_RAM_IMPACT : PortiumSounds.ENTITY_GOAT_RAM_IMPACT,
                        SoundCategory.NEUTRAL, 1.0F, 1.0F);
                if (this.goat.dropHorn() && PortiumSounds.ENTITY_GOAT_HORN_BREAK != null) {
                    this.goat.world.playSound(null, this.goat.posX, this.goat.posY, this.goat.posZ, PortiumSounds.ENTITY_GOAT_HORN_BREAK,
                            SoundCategory.NEUTRAL, 1.0F, 1.0F);
                }
                this.ramTarget = null;
                this.target = null;
            } else if (this.goat.getNavigator().noPath()) {
                this.ramTarget = null;
                this.target = null;
            }
        }

        /** RamTarget.hasRammedHornBreakingBlock: the block a step ahead of the charge, at its feet or head. */
        private boolean rammedHornBreakingBlock() {
            if (this.ramDirection == null) return false;
            BlockPos ahead = new BlockPos(this.goat.posX - this.ramDirection.x, this.goat.posY, this.goat.posZ - this.ramDirection.z);
            return snapsHorn(this.goat.world.getBlockState(ahead)) || snapsHorn(this.goat.world.getBlockState(ahead.up()));
        }

        @Override
        public void resetTask() {
            boolean rammed = this.ticks > 0 && this.ramDirection != null && this.target == null;
            this.goat.world.setEntityState(this.goat, RAISE_HEAD);
            this.goat.getNavigator().clearPath();
            // A charge (hit or miss) waits the full time; giving up before charging waits the shortest.
            boolean screaming = this.goat.isScreamingGoat();
            if (rammed) this.goat.ramCooldown = screaming ? 100 + this.goat.rand.nextInt(201) : 600 + this.goat.rand.nextInt(5401);
            else this.goat.ramCooldown = screaming ? 100 : 600;
            this.target = null;
            this.ramTarget = null;
            this.ramDirection = null;
            this.waitedAtStart = -1;
        }
    }

    /** LongJumpToRandomPos and LongJumpMidJump: pick a spot within 5 blocks it can't walk to and leap there on a clear arc. */
    static class LongJumpGoal extends EntityAIBase {

        private final EntityGoat goat;
        private final List<Jump> candidates = new ArrayList<>();
        private Jump chosen;
        private Vec3d initialPosition;
        private int findJumpTries;
        /** Ticks since it picked its jump; it leaps after 40. */
        private int preparing;

        LongJumpGoal(EntityGoat goat) {
            this.goat = goat;
            this.setMutexBits(7);
        }

        @Override
        public boolean shouldExecute() {
            if (this.goat.longJumpCooldown > 0 || this.goat.busy() || !this.goat.onGround || !this.goat.getNavigator().noPath()) return false;
            IBlockState below = this.goat.world.getBlockState(new BlockPos(this.goat));
            return below.getBlock().getRegistryName() == null || !"honey_block".equals(below.getBlock().getRegistryName().getPath());
        }

        @Override
        public void startExecuting() {
            this.chosen = null;
            this.findJumpTries = 20;
            this.candidates.clear();
            this.initialPosition = this.goat.getPositionVector();
            BlockPos origin = new BlockPos(this.goat);
            for (BlockPos pos : BlockPos.getAllInBoxMutable(origin.add(-5, -5, -5), origin.add(5, 5, 5))) {
                if (pos.getX() == origin.getX() && pos.getZ() == origin.getZ()) continue;
                BlockPos target = pos.toImmutable();
                if (!this.goat.isWalkable(target)) continue;
                Vec3d vector = this.optimalJumpVector(new Vec3d(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D));
                if (vector != null) this.candidates.add(new Jump(target, vector, MathHelper.ceil(target.distanceSq(origin))));
            }
        }

        @Override
        public boolean shouldContinueExecuting() {
            if (this.goat.midJump) return true;
            boolean go = this.initialPosition != null && this.initialPosition.equals(this.goat.getPositionVector()) && this.findJumpTries > 0
                    && (this.chosen != null || !this.candidates.isEmpty());
            if (!go) this.goat.longJumpCooldown = (600 + this.goat.rand.nextInt(601)) / 2;
            return go;
        }

        @Override
        public boolean isInterruptible() {
            return this.chosen == null && !this.goat.midJump;
        }

        @Override
        public void updateTask() {
            if (this.goat.midJump) return;
            if (this.chosen != null) {
                this.goat.getLookHelper().setLookPosition(this.chosen.target.getX() + 0.5D, this.chosen.target.getY() + 0.5D, this.chosen.target.getZ() + 0.5D, 30.0F, 30.0F);
                if (++this.preparing >= 40) {
                    this.goat.rotationYaw = this.goat.renderYawOffset;
                    Vec3d vector = this.chosen.vector;
                    double length = vector.length();
                    PotionEffect jumpBoost = this.goat.getActivePotionEffect(MobEffects.JUMP_BOOST);
                    double boosted = length + (jumpBoost != null ? 0.1F * (jumpBoost.getAmplifier() + 1) : 0.0D);
                    vector = vector.scale(boosted / length);
                    this.goat.motionX = vector.x;
                    this.goat.motionY = vector.y;
                    this.goat.motionZ = vector.z;
                    this.goat.velocityChanged = true;
                    this.goat.midJump = true;
                    this.goat.midJumpTicks = 0;
                    this.goat.world.playSound(null, this.goat.posX, this.goat.posY, this.goat.posZ,
                            this.goat.isScreamingGoat() ? PortiumSounds.ENTITY_GOAT_SCREAMING_LONG_JUMP : PortiumSounds.ENTITY_GOAT_LONG_JUMP,
                            SoundCategory.NEUTRAL, 1.0F, 1.0F);
                }
                return;
            }
            --this.findJumpTries;
            Jump jump = this.pickWeighted();
            if (jump == null) return;
            this.candidates.remove(jump);
            this.goat.getLookHelper().setLookPosition(jump.target.getX() + 0.5D, jump.target.getY() + 0.5D, jump.target.getZ() + 0.5D, 30.0F, 30.0F);
            // Only a spot it can't walk to is worth the leap.
            if (!reaches(this.goat.getNavigator().getPathToPos(jump.target), jump.target)) {
                this.chosen = jump;
                this.preparing = 0;
                this.goat.getNavigator().clearPath();
            }
        }

        @Override
        public void resetTask() {
            this.chosen = null;
            this.candidates.clear();
        }

        @Nullable
        private Jump pickWeighted() {
            int total = 0;
            for (Jump jump : this.candidates) total += jump.weight;
            if (total <= 0) return null;
            int roll = this.goat.rand.nextInt(total);
            for (Jump jump : this.candidates) {
                roll -= jump.weight;
                if (roll < 0) return jump;
            }
            return null;
        }

        /** The smallest launch vector, of those at 65-80 degrees, whose arc reaches the spot without hitting anything. */
        @Nullable
        private Vec3d optimalJumpVector(Vec3d target) {
            Vec3d best = null;
            for (int angle = 65; angle < 85; angle += 5) {
                Vec3d vector = this.jumpVectorForAngle(target, angle);
                if (best == null || vector != null && vector.lengthSquared() < best.lengthSquared()) best = vector;
            }
            return best;
        }

        @Nullable
        private Vec3d jumpVectorForAngle(Vec3d target, int degrees) {
            Vec3d from = this.goat.getPositionVector();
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
            float width = this.goat.width * 0.7F;
            float height = this.goat.height * 0.7F;
            Vec3d step = to.subtract(from);
            double size = Math.min(width, height);
            int count = MathHelper.ceil(step.length() / size);
            Vec3d direction = step.normalize();
            Vec3d at = from;
            for (int i = 0; i < count; ++i) {
                at = i == count - 1 ? to : at.add(direction.scale(size * 0.9F));
                AxisAlignedBB box = new AxisAlignedBB(at.x - width / 2.0D, at.y, at.z - width / 2.0D, at.x + width / 2.0D, at.y + height, at.z + width / 2.0D);
                if (!this.goat.world.getCollisionBoxes(this.goat, box).isEmpty()) return false;
            }
            return true;
        }

        private static final class Jump {
            final BlockPos target;
            final Vec3d vector;
            final int weight;

            Jump(BlockPos target, Vec3d vector, int weight) {
                this.target = target;
                this.vector = vector;
                this.weight = weight;
            }
        }
    }

    /** 1.18's rule: stone, snow, snow block, packed ice or gravel below, and bright enough (light above 8). */
    @Override
    public boolean getCanSpawnHere() {
        BlockPos pos = new BlockPos(this.posX, this.getEntityBoundingBox().minY, this.posZ);
        IBlockState belowState = this.world.getBlockState(pos.down());
        Block below = belowState.getBlock();
        boolean ground = below == Blocks.STONE || below == Blocks.SNOW_LAYER || below == Blocks.SNOW || below == Blocks.PACKED_ICE || below == Blocks.GRAVEL;
        int light = Math.max(this.world.getLightFor(EnumSkyBlock.SKY, pos), this.world.getLightFor(EnumSkyBlock.BLOCK, pos));
        return ground && light > 8 && belowState.canEntitySpawn(this);
    }
}
