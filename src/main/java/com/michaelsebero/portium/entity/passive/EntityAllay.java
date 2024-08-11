package com.michaelsebero.portium.entity.passive;

import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWaterFlying;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntityFlyHelper;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateFlying;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * 1.19's allay (Allay, AllayAi): hand it an item and it collects every matching item it finds within 32 blocks and brings
 * them to the player who gave it, or to a note block it heard play in the last 30 seconds. Dances by a playing jukebox,
 * and a dancing allay given an amethyst shard duplicates (five-minute cooldown). It never hurts the player it likes.
 */
public class EntityAllay extends EntityCreature {

    public static final float[] THROW_SOUND_PITCHES = {0.5625F, 0.625F, 0.75F, 0.9375F, 1.0F, 1.0F, 1.125F, 1.25F, 1.5F, 1.875F, 2.0F, 2.25F, 2.5F, 3.0F, 3.75F, 4.0F};
    private static final DataParameter<Boolean> DANCING = EntityDataManager.createKey(EntityAllay.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> CAN_DUPLICATE = EntityDataManager.createKey(EntityAllay.class, DataSerializers.BOOLEAN);

    private final InventoryBasic inventory = new InventoryBasic("Inventory", false, 1);
    @Nullable
    private UUID likedPlayer;
    @Nullable
    private BlockPos likedNoteblock;
    private int likedNoteblockCooldown;
    private int pickupCooldown;
    @Nullable
    private BlockPos jukeboxPos;
    private long duplicationCooldown;
    private boolean panicking;
    private float holdingItemAnimationTicks, holdingItemAnimationTicks0;
    private float dancingAnimationTicks;
    private float spinningAnimationTicks, spinningAnimationTicks0;

    public EntityAllay(World world) {
        super(world);
        setSize(0.35F, 0.6F);
        this.moveHelper = new EntityFlyHelper(this);
        setCanPickUpLoot(false);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIPanic(this, 2.5D) {
            @Override
            public void startExecuting() {
                super.startExecuting();
                EntityAllay.this.panicking = true;
                setDancing(false);
            }

            @Override
            public void resetTask() {
                super.resetTask();
                EntityAllay.this.panicking = false;
            }
        });
        this.tasks.addTask(2, new GoToWantedItem());
        this.tasks.addTask(3, new GiveItemsToTarget());
        this.tasks.addTask(4, new StayCloseToTarget());
        this.tasks.addTask(5, new EntityAIWanderAvoidWaterFlying(this, 1.0D) {
            @Override
            public boolean shouldExecute() {
                return !isDancing() && super.shouldExecute();
            }
        });
        this.tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(7, new EntityAILookIdle(this));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.FLYING_SPEED);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(2.0D);
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20.0D);
        getEntityAttribute(SharedMonsterAttributes.FLYING_SPEED).setBaseValue(0.1D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.1D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(48.0D);
    }

    @Override
    protected PathNavigate createNavigator(World world) {
        PathNavigateFlying navigator = new PathNavigateFlying(this, world);
        navigator.setCanOpenDoors(false);
        navigator.setCanFloat(true);
        navigator.setCanEnterDoors(true);
        return navigator;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DANCING, false);
        this.dataManager.register(CAN_DUPLICATE, true);
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (isInWater()) {
            moveRelative(strafe, vertical, forward, 0.02F);
            move(net.minecraft.entity.MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.8D; this.motionY *= 0.8D; this.motionZ *= 0.8D;
        } else if (isInLava()) {
            moveRelative(strafe, vertical, forward, 0.02F);
            move(net.minecraft.entity.MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.5D; this.motionY *= 0.5D; this.motionZ *= 0.5D;
        } else {
            moveRelative(strafe, vertical, forward, this.onGround ? getAIMoveSpeed() : (float) getEntityAttribute(SharedMonsterAttributes.FLYING_SPEED).getAttributeValue());
            move(net.minecraft.entity.MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.91D; this.motionY *= 0.91D; this.motionZ *= 0.91D;
        }
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double dx = this.posX - this.prevPosX, dz = this.posZ - this.prevPosZ;
        float swing = Math.min(MathHelper.sqrt(dx * dx + dz * dz) * 4.0F, 1.0F);
        this.limbSwingAmount += (swing - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    @Override
    public float getEyeHeight() {
        return this.height * 0.6F;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.getTrueSource() instanceof EntityPlayer && source.getTrueSource().getUniqueID().equals(this.likedPlayer)) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
    }

    @Override
    protected void updateFallState(double y, boolean onGround, IBlockState state, BlockPos pos) {
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.block.Block block) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return hasItemInHand() ? PortiumSounds.ENTITY_ALLAY_AMBIENT_WITH_ITEM : PortiumSounds.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PortiumSounds.ENTITY_ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PortiumSounds.ENTITY_ALLAY_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.world.isRemote && isEntityAlive()) {
            if (this.ticksExisted % 10 == 0) heal(1.0F);
            if (this.pickupCooldown > 0) this.pickupCooldown--;
            if (this.likedNoteblockCooldown > 0) this.likedNoteblockCooldown--;
            if (this.pickupCooldown == 0 && hasItemInHand()) pickUpNearbyItems();
            if (this.ticksExisted % 20 == 0) listenForJukebox();
        }
        if (isDancing() && shouldStopDancing() && this.ticksExisted % 20 == 0) {
            setDancing(false);
            this.jukeboxPos = null;
        }
        if (this.duplicationCooldown > 0L) this.duplicationCooldown--;
        if (!this.world.isRemote && this.duplicationCooldown == 0L && !canDuplicate()) this.dataManager.set(CAN_DUPLICATE, true);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            this.holdingItemAnimationTicks0 = this.holdingItemAnimationTicks;
            this.holdingItemAnimationTicks = MathHelper.clamp(this.holdingItemAnimationTicks + (hasItemInHand() ? 1.0F : -1.0F), 0.0F, 5.0F);
            if (isDancing()) {
                this.dancingAnimationTicks++;
                this.spinningAnimationTicks0 = this.spinningAnimationTicks;
                this.spinningAnimationTicks = MathHelper.clamp(this.spinningAnimationTicks + (isSpinning() ? 1.0F : -1.0F), 0.0F, 15.0F);
            } else {
                this.dancingAnimationTicks = 0.0F;
                this.spinningAnimationTicks = 0.0F;
                this.spinningAnimationTicks0 = 0.0F;
            }
        } else if (this.panicking) {
            setDancing(false);
        }
    }

    /** 1.12 has no game events: a jukebox playing within 10 blocks (JUKEBOX_PLAY's radius) is looked for once a second. */
    private void listenForJukebox() {
        if (isDancing()) return;
        BlockPos center = new BlockPos(this);
        for (BlockPos pos : BlockPos.getAllInBoxMutable(center.add(-10, -10, -10), center.add(10, 10, 10))) {
            IBlockState state = this.world.getBlockState(pos);
            if (state.getBlock() == Blocks.JUKEBOX && state.getValue(BlockJukebox.HAS_RECORD) && pos.distanceSq(this.posX, this.posY, this.posZ) <= 100.0D) {
                setJukeboxPlaying(pos.toImmutable(), true);
                return;
            }
        }
    }

    public void setJukeboxPlaying(BlockPos pos, boolean playing) {
        if (playing) {
            if (!isDancing()) {
                this.jukeboxPos = pos;
                setDancing(true);
            }
        } else if (pos.equals(this.jukeboxPos) || this.jukeboxPos == null) {
            this.jukeboxPos = null;
            setDancing(false);
        }
    }

    private boolean shouldStopDancing() {
        if (this.jukeboxPos == null || this.jukeboxPos.distanceSq(this.posX, this.posY, this.posZ) > 100.0D) return true;
        IBlockState state = this.world.getBlockState(this.jukeboxPos);
        return state.getBlock() != Blocks.JUKEBOX || !state.getValue(BlockJukebox.HAS_RECORD);
    }

    /** AllayAi.hearNoteblock: the first note block it hears becomes its liked one; hearing it again keeps it for 30 s. */
    public void hearNoteblock(BlockPos pos) {
        if (this.likedNoteblock == null || this.likedNoteblock.equals(pos)) {
            this.likedNoteblock = pos.toImmutable();
            this.likedNoteblockCooldown = 600;
        }
    }

    public boolean isDancing() {
        return this.dataManager.get(DANCING);
    }

    public void setDancing(boolean dancing) {
        if (!this.world.isRemote && (!dancing || !this.panicking)) this.dataManager.set(DANCING, dancing);
    }

    public boolean isSpinning() {
        return this.dancingAnimationTicks % 55.0F < 15.0F;
    }

    @SideOnly(Side.CLIENT)
    public float getHoldingItemAnimationProgress(float partialTicks) {
        return (this.holdingItemAnimationTicks0 + (this.holdingItemAnimationTicks - this.holdingItemAnimationTicks0) * partialTicks) / 5.0F;
    }

    @SideOnly(Side.CLIENT)
    public float getSpinningProgress(float partialTicks) {
        return (this.spinningAnimationTicks0 + (this.spinningAnimationTicks - this.spinningAnimationTicks0) * partialTicks) / 15.0F;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getBrightnessForRender() {
        return 0xF000F0;
    }

    public boolean hasItemInHand() {
        return !getHeldItemMainhand().isEmpty();
    }

    public InventoryBasic getInventory() {
        return this.inventory;
    }

    public boolean wantsToPickUp(ItemStack stack) {
        ItemStack held = getHeldItemMainhand();
        return !held.isEmpty() && this.world.getGameRules().getBoolean("mobGriefing") && canAdd(stack) && considersEqual(held, stack);
    }

    private boolean canAdd(ItemStack stack) {
        ItemStack slot = this.inventory.getStackInSlot(0);
        return slot.isEmpty() || ItemStack.areItemsEqual(slot, stack) && ItemStack.areItemStackTagsEqual(slot, stack) && slot.getCount() < slot.getMaxStackSize();
    }

    private static boolean considersEqual(ItemStack held, ItemStack other) {
        if (held.getItem() != other.getItem() || held.getHasSubtypes() && held.getMetadata() != other.getMetadata()) return false;
        NBTTagCompound a = held.getTagCompound();
        if (a == null || !a.hasKey("Potion")) return true;
        NBTTagCompound b = other.getTagCompound();
        if (b == null || !b.hasKey("Potion")) return false;
        NBTBase pa = a.getTag("Potion"), pb = b.getTag("Potion");
        return pa.equals(pb);
    }

    private void pickUpNearbyItems() {
        for (EntityItem item : this.world.getEntitiesWithinAABB(EntityItem.class, getEntityBoundingBox().grow(1.0D))) {
            if (item.isDead || item.getItem().isEmpty() || item.cannotPickup() || !wantsToPickUp(item.getItem())) continue;
            ItemStack stack = item.getItem();
            ItemStack slot = this.inventory.getStackInSlot(0);
            int moved;
            if (slot.isEmpty()) {
                moved = stack.getCount();
                this.inventory.setInventorySlotContents(0, stack.copy());
            } else {
                moved = Math.min(stack.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(moved);
            }
            onItemPickup(item, moved);
            stack.shrink(moved);
            if (stack.isEmpty()) item.setDead();
            else item.setItem(stack);
        }
    }

    @Nullable
    private EntityPlayerMP likedPlayer() {
        if (this.likedPlayer == null) return null;
        EntityPlayer player = this.world.getPlayerEntityByUUID(this.likedPlayer);
        return player instanceof EntityPlayerMP && !player.isSpectator() && player.getDistanceSq(this) < 64.0D * 64.0D ? (EntityPlayerMP) player : null;
    }

    /** AllayAi.getItemDepositPosition: its liked note block while that's fresh, else its liked player. */
    @Nullable
    Vec3d depositTarget() {
        if (this.likedNoteblock != null) {
            if (this.likedNoteblockCooldown > 0 && this.likedNoteblock.distanceSq(this.posX, this.posY, this.posZ) <= 64.0D * 64.0D
                    && this.world.getBlockState(this.likedNoteblock).getBlock() == Blocks.NOTEBLOCK) {
                return new Vec3d(this.likedNoteblock).add(0.5D, 0.5D, 0.5D);
            }
            this.likedNoteblock = null;
        }
        EntityPlayerMP player = likedPlayer();
        return player == null ? null : new Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ);
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        ItemStack held = getHeldItemMainhand();
        if (isDancing() && PortiumItems.AMETHYST_SHARD != null && stack.getItem() == PortiumItems.AMETHYST_SHARD && canDuplicate()) {
            if (!this.world.isRemote) {
                duplicateAllay();
                this.world.setEntityState(this, (byte) 18);
                this.world.playSound(null, this.posX, this.posY, this.posZ, PortiumSounds.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.NEUTRAL, 2.0F, 1.0F);
                if (!player.capabilities.isCreativeMode) stack.shrink(1);
            }
            return true;
        }
        if (held.isEmpty() && !stack.isEmpty()) {
            if (!this.world.isRemote) {
                ItemStack one = stack.copy();
                one.setCount(1);
                setItemStackToSlot(EntityEquipmentSlot.MAINHAND, one);
                if (!player.capabilities.isCreativeMode) stack.shrink(1);
                this.world.playSound(null, this.posX, this.posY, this.posZ, PortiumSounds.ENTITY_ALLAY_ITEM_GIVEN, SoundCategory.NEUTRAL, 2.0F, 1.0F);
                this.likedPlayer = player.getUniqueID();
            }
            return true;
        }
        if (!held.isEmpty() && hand == EnumHand.MAIN_HAND && stack.isEmpty()) {
            if (!this.world.isRemote) {
                setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
                this.world.playSound(null, this.posX, this.posY, this.posZ, PortiumSounds.ENTITY_ALLAY_ITEM_TAKEN, SoundCategory.NEUTRAL, 2.0F, 1.0F);
                swingArm(EnumHand.MAIN_HAND);
                ItemStack contents = this.inventory.removeStackFromSlot(0);
                if (!contents.isEmpty()) throwItem(contents, getPositionVector());
                this.likedPlayer = null;
                if (!player.inventory.addItemStackToInventory(held)) player.dropItem(held, false);
            }
            return true;
        }
        return super.processInteract(player, hand);
    }

    /** An item entity's thrower, when an allay threw it (1.12's EntityItem only knows a player's name). */
    public static final String THROWER_KEY = "portium:Thrower";

    /** BehaviorUtils.throwItem toward a position. */
    void throwItem(ItemStack stack, Vec3d target) {
        EntityItem item = new EntityItem(this.world, this.posX, this.posY + getEyeHeight() - 0.3D, this.posZ, stack);
        Vec3d dir = target.subtract(item.posX, item.posY, item.posZ).normalize().scale(0.2D);
        item.motionX = dir.x;
        item.motionY = dir.y + 0.09D;
        item.motionZ = dir.z;
        item.setDefaultPickupDelay();
        // 1.19's BehaviorUtils.throwItem records the thrower (thrown_item_picked_up_by_player).
        item.getEntityData().setUniqueId(THROWER_KEY, this.getUniqueID());
        this.world.spawnEntity(item);
        if (this.world.getTotalWorldTime() % 7L == 0L && this.rand.nextDouble() < 0.9D) {
            float pitch = THROW_SOUND_PITCHES[this.rand.nextInt(THROW_SOUND_PITCHES.length)];
            this.world.playSound(null, this.posX, this.posY, this.posZ, PortiumSounds.ENTITY_ALLAY_ITEM_THROWN, SoundCategory.NEUTRAL, 1.0F, pitch);
        }
    }

    private boolean canDuplicate() {
        return this.dataManager.get(CAN_DUPLICATE);
    }

    private void resetDuplicationCooldown() {
        this.duplicationCooldown = 6000L;
        this.dataManager.set(CAN_DUPLICATE, false);
    }

    private void duplicateAllay() {
        EntityAllay allay = new EntityAllay(this.world);
        allay.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, this.rotationPitch);
        allay.enablePersistence();
        allay.resetDuplicationCooldown();
        resetDuplicationCooldown();
        this.world.spawnEntity(allay);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void handleStatusUpdate(byte id) {
        if (id == 18) {
            for (int i = 0; i < 3; i++) {
                this.world.spawnParticle(EnumParticleTypes.HEART, this.posX + (this.rand.nextDouble() - 0.5D) * this.width, this.posY + this.rand.nextDouble() * this.height + 0.5D,
                        this.posZ + (this.rand.nextDouble() - 0.5D) * this.width, this.rand.nextGaussian() * 0.02D, this.rand.nextGaussian() * 0.02D, this.rand.nextGaussian() * 0.02D);
            }
        } else {
            super.handleStatusUpdate(id);
        }
    }

    @Override
    protected void dropEquipment(boolean wasRecentlyHit, int lootingModifier) {
        ItemStack contents = this.inventory.removeStackFromSlot(0);
        if (!contents.isEmpty()) entityDropItem(contents, 0.0F);
        ItemStack held = getHeldItemMainhand();
        if (!held.isEmpty() && !EnchantmentHelper.hasVanishingCurse(held)) {
            entityDropItem(held, 0.0F);
            setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public double getYOffset() {
        return 0.4D;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        net.minecraft.nbt.NBTTagList inv = new net.minecraft.nbt.NBTTagList();
        ItemStack contents = this.inventory.getStackInSlot(0);
        if (!contents.isEmpty()) inv.appendTag(contents.writeToNBT(new NBTTagCompound()));
        compound.setTag("Inventory", inv);
        compound.setLong("DuplicationCooldown", this.duplicationCooldown);
        compound.setBoolean("CanDuplicate", canDuplicate());
        if (this.likedPlayer != null) compound.setUniqueId("portium:LikedPlayer", this.likedPlayer);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        net.minecraft.nbt.NBTTagList inv = compound.getTagList("Inventory", 10);
        this.inventory.setInventorySlotContents(0, inv.tagCount() > 0 ? new ItemStack(inv.getCompoundTagAt(0)) : ItemStack.EMPTY);
        this.duplicationCooldown = compound.getInteger("DuplicationCooldown");
        if (compound.hasKey("CanDuplicate")) this.dataManager.set(CAN_DUPLICATE, compound.getBoolean("CanDuplicate"));
        this.likedPlayer = compound.hasUniqueId("portium:LikedPlayer") ? compound.getUniqueId("portium:LikedPlayer") : null;
    }

    // ---- AllayAi's idle activity, as tasks.

    /** GoToWantedItem: flies to the nearest matching item within 32 blocks. */
    class GoToWantedItem extends EntityAIBase {
        @Nullable
        private EntityItem target;

        GoToWantedItem() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (EntityAllay.this.pickupCooldown > 0 || !hasItemInHand()) return false;
            this.target = null;
            double best = 32.0D * 32.0D;
            List<EntityItem> items = EntityAllay.this.world.getEntitiesWithinAABB(EntityItem.class, getEntityBoundingBox().grow(32.0D, 16.0D, 32.0D));
            for (EntityItem item : items) {
                double distance = getDistanceSq(item);
                if (distance < best && !item.cannotPickup() && wantsToPickUp(item.getItem()) && canEntityBeSeen(item)) {
                    best = distance;
                    this.target = item;
                }
            }
            return this.target != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.target != null && this.target.isEntityAlive() && hasItemInHand() && !getNavigator().noPath();
        }

        @Override
        public void startExecuting() {
            getNavigator().tryMoveToXYZ(this.target.posX, this.target.posY, this.target.posZ, 1.75D);
        }
    }

    /** GoAndGiveItemsToTarget: carries what it collected to the deposit target and throws it there. */
    class GiveItemsToTarget extends EntityAIBase {
        private int recalc;

        GiveItemsToTarget() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            return !EntityAllay.this.inventory.getStackInSlot(0).isEmpty() && depositTarget() != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return shouldExecute();
        }

        @Override
        public void updateTask() {
            Vec3d target = depositTarget();
            if (target == null) return;
            getLookHelper().setLookPosition(target.x, target.y, target.z, 30.0F, 30.0F);
            double distance = target.distanceTo(new Vec3d(EntityAllay.this.posX, EntityAllay.this.posY + getEyeHeight(), EntityAllay.this.posZ));
            if (distance < 3.0D) {
                ItemStack one = EntityAllay.this.inventory.decrStackSize(0, 1);
                if (!one.isEmpty()) {
                    // 1.20's GoAndGiveItemsToTarget.triggerDropItemOnBlock: to its liked note block, for its liked player.
                    BlockPos noteblock = EntityAllay.this.likedNoteblock;
                    EntityPlayerMP liked = likedPlayer();
                    if (noteblock != null && liked != null && target.squareDistanceTo(new Vec3d(noteblock).add(0.5D, 0.5D, 0.5D)) < 1.0E-4D) {
                        com.michaelsebero.portium.advancements.Triggers120.ALLAY_DROP_ITEM_ON_BLOCK.fire(
                                new com.michaelsebero.portium.advancements.Triggers120.Event(liked).item(one.copy()).block(noteblock, null));
                    }
                    throwItem(one, target.add(0.0D, 1.0D, 0.0D));
                    EntityAllay.this.pickupCooldown = 60;
                }
            } else if (--this.recalc <= 0) {
                this.recalc = 10;
                getNavigator().tryMoveToXYZ(target.x, target.y, target.z, 2.25D);
            }
        }
    }

    /** StayCloseToTarget: keeps within 4 to 16 blocks of the deposit target while there's nothing to fetch. */
    class StayCloseToTarget extends EntityAIBase {
        StayCloseToTarget() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            Vec3d target = depositTarget();
            return target != null && target.squareDistanceTo(EntityAllay.this.posX, EntityAllay.this.posY, EntityAllay.this.posZ) > 16.0D;
        }

        @Override
        public boolean shouldContinueExecuting() {
            Vec3d target = depositTarget();
            return target != null && !getNavigator().noPath() && target.squareDistanceTo(EntityAllay.this.posX, EntityAllay.this.posY, EntityAllay.this.posZ) > 4.0D;
        }

        @Override
        public void startExecuting() {
            Vec3d target = depositTarget();
            if (target != null) getNavigator().tryMoveToXYZ(target.x, target.y, target.z, 2.25D);
        }
    }
}
