package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.LegacyBlocks107;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** Template (see TraitCopy107) for a 1.7.10 mod's mobs: what changed in EntityLiving, as in {@link Entity107}. */
public abstract class EntityLiving107 extends EntityLiving {

    public EntityLiving107(World world) {
        super(world);
    }

    // ---- sounds: 1.7.10 named them

    /** {@code getLivingSound()}. */
    @Nullable
    protected String func_70639_aQ() {
        net.minecraft.util.SoundEvent sound = super.getAmbientSound();
        return sound == null ? null : com.michaelsebero.portium.util.SideSafe.soundName(sound).toString();
    }

    @Nullable
    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() {
        return LegacyBlocks107.soundOrNull(func_70639_aQ());
    }

    /** {@code getHurtSound()}. */
    @Nullable
    protected String func_70621_aR() {
        net.minecraft.util.SoundEvent sound = super.getHurtSound(net.minecraft.util.DamageSource.GENERIC);
        return sound == null ? null : com.michaelsebero.portium.util.SideSafe.soundName(sound).toString();
    }

    @Nullable
    @Override
    protected net.minecraft.util.SoundEvent getHurtSound(net.minecraft.util.DamageSource source) {
        return LegacyBlocks107.soundOrNull(func_70621_aR());
    }

    /** {@code getDeathSound()}. */
    @Nullable
    protected String func_70673_aS() {
        net.minecraft.util.SoundEvent sound = super.getDeathSound();
        return sound == null ? null : com.michaelsebero.portium.util.SideSafe.soundName(sound).toString();
    }

    @Nullable
    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() {
        return LegacyBlocks107.soundOrNull(func_70673_aS());
    }

    /** {@code isOnSameTeam(other)}. */
    public boolean func_142014_c(net.minecraft.entity.EntityLivingBase other) {
        return super.isOnSameTeam(other);
    }

    @Override
    public boolean isOnSameTeam(Entity other) {
        return other instanceof net.minecraft.entity.EntityLivingBase ? func_142014_c((net.minecraft.entity.EntityLivingBase) other) : super.isOnSameTeam(other);
    }

    /** {@code moveEntityWithHeading(strafe, forward)}. */
    public void func_70612_e(float strafe, float forward) {
        super.travel(strafe, 0.0F, forward);
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        func_70612_e(strafe, forward);
    }

    /** {@code onSpawnWithEgg(data)}. */
    @Nullable
    public IEntityLivingData func_110161_a(@Nullable IEntityLivingData data) {
        return super.onInitialSpawn(this.world.getDifficultyForLocation(new BlockPos(this)), data);
    }

    @Nullable
    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        return func_110161_a(data);
    }

    /** {@code interact(player)}. */
    public boolean func_70085_c(EntityPlayer player) {
        return super.processInteract(player, EnumHand.MAIN_HAND);
    }

    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        return hand == EnumHand.MAIN_HAND ? func_70085_c(player) : super.processInteract(player, hand);
    }

    /** {@code addRandomArmor()}. */
    protected void func_82164_bB() {
        super.setEquipmentBasedOnDifficulty(this.world.getDifficultyForLocation(new BlockPos(this)));
    }

    @Override
    protected void setEquipmentBasedOnDifficulty(DifficultyInstance difficulty) {
        func_82164_bB();
    }

    /** {@code enchantEquipment()}. */
    protected void func_82162_bC() {
        super.setEnchantmentBasedOnDifficulty(this.world.getDifficultyForLocation(new BlockPos(this)));
    }

    @Override
    protected void setEnchantmentBasedOnDifficulty(DifficultyInstance difficulty) {
        func_82162_bC();
    }

    /** {@code dropRareDrop(looting)}: 1.12 has none; a mod's override is called with its drops. */
    protected void func_70600_l(int looting) {}

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        super.dropFewItems(recentlyHit, looting);
        if (recentlyHit && this.rand.nextInt(200 - looting) < 5) func_70600_l(looting);
    }

    /** {@code findPlayerToAttack()}: 1.12 targets by its AI. */
    @Nullable
    protected Entity func_70782_k() {
        return null;
    }

    /** {@code setCustomNameTag(name)}. */
    public void func_94058_c(String name) {
        setCustomNameTag(name);
    }

    /** {@code setCurrentItemOrArmor(slot, stack)}. */
    public void func_70062_b(int slot, ItemStack stack) {
        setItemStackToSlot(LegacyBlocks107.slot(slot), LegacyBlocks107.nn(stack));
    }

    /** {@code getEquipmentInSlot(slot)}. */
    public ItemStack func_71124_b(int slot) {
        return LegacyBlocks107.nul(getItemStackFromSlot(LegacyBlocks107.slot(slot)));
    }

    /** {@code getHeldItem()}. */
    public ItemStack func_70694_bm() {
        return LegacyBlocks107.nul(getHeldItemMainhand());
    }
}
