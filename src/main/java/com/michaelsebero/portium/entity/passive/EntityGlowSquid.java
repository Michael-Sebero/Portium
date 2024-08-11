package com.michaelsebero.portium.entity.passive;

import com.michaelsebero.portium.Portium;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSounds;
import com.michaelsebero.portium.proxy.ParticleKind;
import net.minecraft.block.material.Material;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * 1.17's glow squid: a squid that glows (drawn at full block light) and gives off glow specks, goes dark for 100 ticks
 * when hurt, squirts teal ink, drops glow ink sacs, and spawns only in dark water at least 33 blocks below sea level.
 */
public class EntityGlowSquid extends EntitySquid {

    private static final DataParameter<Integer> DARK_TICKS_REMAINING = EntityDataManager.createKey(EntityGlowSquid.class, DataSerializers.VARINT);

    public EntityGlowSquid(World world) {
        super(world);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DARK_TICKS_REMAINING, 0);
    }

    public int getDarkTicksRemaining() {
        return this.dataManager.get(DARK_TICKS_REMAINING);
    }

    private void setDarkTicks(int ticks) {
        this.dataManager.set(DARK_TICKS_REMAINING, ticks);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("DarkTicksRemaining", this.getDarkTicksRemaining());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.setDarkTicks(compound.getInteger("DarkTicksRemaining"));
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        int dark = this.getDarkTicksRemaining();
        if (dark > 0 && !this.world.isRemote) this.setDarkTicks(dark - 1);
        if (this.world.isRemote) {
            Portium.proxy.spawnParticle(ParticleKind.GLOW, this.world, this.posX + (this.rand.nextDouble() - 0.5D) * this.width * 0.6D * 2.0D,
                    this.posY + this.rand.nextDouble() * this.height, this.posZ + (this.rand.nextDouble() - 0.5D) * this.width * 0.6D * 2.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !this.world.isRemote) this.setDarkTicks(100);
        return hurt;
    }

    /** The light it is drawn with: block light 15, falling to the light where it is over the first ten of its dark ticks. */
    @SideOnly(Side.CLIENT)
    @Override
    public int getBrightnessForRender() {
        int packed = super.getBrightnessForRender();
        int glow = (int) MathHelper.clampedLerp(0.0D, 15.0D, 1.0D - this.getDarkTicksRemaining() / 10.0D);
        int block = glow == 15 ? 15 : Math.max(glow, packed >> 4 & 15);
        return packed & 0xFFFF0000 | block << 4;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return PortiumSounds.ENTITY_GLOW_SQUID_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PortiumSounds.ENTITY_GLOW_SQUID_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PortiumSounds.ENTITY_GLOW_SQUID_DEATH;
    }

    /** Its drops come from {@link #dropFewItems}: one to three glow ink sacs, and up to one more per level of looting. */
    @Nullable
    @Override
    protected ResourceLocation getLootTable() {
        return null;
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier) {
        if (PortiumItems.GLOW_INK_SAC == null) return;
        int count = 1 + this.rand.nextInt(3) + (lootingModifier > 0 ? this.rand.nextInt(lootingModifier + 1) : 0);
        this.dropItem(PortiumItems.GLOW_INK_SAC, count);
    }

    /** 1.17's rule: water at least 33 blocks below sea level with no light at all (sky or block). */
    @Override
    public boolean getCanSpawnHere() {
        BlockPos pos = new BlockPos(this);
        return pos.getY() <= this.world.getSeaLevel() - 33 && this.world.getLightFor(EnumSkyBlock.SKY, pos) == 0
                && this.world.getLightFor(EnumSkyBlock.BLOCK, pos) == 0 && this.world.getBlockState(pos).getMaterial() == Material.WATER;
    }
}
