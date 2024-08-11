package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * Template (see TraitCopy107) for a 1.7.10 mod's entities: 1.7.10's entity methods that 1.12 changed, with 1.7.10's defaults (made of 1.12's), and 1.12's
 * callbacks passed to them. Copied onto whatever game entity class the mod's entity extends.
 */
public abstract class Entity107 extends Entity {

    /** 1.7.10's {@code isPotionActive(id)} (living entities). */
    public boolean func_82165_m(int id) {
        return ((Object) this) instanceof net.minecraft.entity.EntityLivingBase && com.michaelsebero.portium.mods107.shim.ApiShims107.isPotionActive((net.minecraft.entity.EntityLivingBase) (Object) this, id);
    }

    /** While 1.7.10's {@code updateRiderPosition()} runs: 1.12's {@code updatePassenger} is the game's. */
    private boolean portium$riding;

    /** 1.7.10's {@code updateRiderPosition()}. */
    public void func_70043_V() {
        boolean was = this.portium$riding;
        this.portium$riding = true;
        try {
            for (Entity passenger : getPassengers()) updatePassenger(passenger);
        } finally {
            this.portium$riding = was;
        }
    }

    /** 1.12 places each passenger; 1.7.10 had one rider, placed by the mod's {@code updateRiderPosition()} (a broom's). */
    @Override
    public void updatePassenger(Entity passenger) {
        if (this.portium$riding || getPassengers().isEmpty() || getPassengers().get(0) != passenger) {
            super.updatePassenger(passenger);
            return;
        }
        func_70043_V();
    }

    /** {@code interactFirst(player)}: a right click on the entity (mounting a broom). */
    public boolean func_130002_c(net.minecraft.entity.player.EntityPlayer player) {
        return super.processInitialInteract(player, net.minecraft.util.EnumHand.MAIN_HAND);
    }

    @Override
    public boolean processInitialInteract(net.minecraft.entity.player.EntityPlayer player, net.minecraft.util.EnumHand hand) {
        return hand == net.minecraft.util.EnumHand.MAIN_HAND ? func_130002_c(player) : super.processInitialInteract(player, hand);
    }

    /** 1.7.10's {@code getShadowSize()}. */
    public float func_70053_R() {
        return this.height / 2.0F;
    }

    /** 1.7.10's {@code writeToNBT(tag)}, returning nothing. */
    public void func_70109_d(net.minecraft.nbt.NBTTagCompound tag) {
        super.writeToNBT(tag);
    }

    @Override
    public net.minecraft.nbt.NBTTagCompound writeToNBT(net.minecraft.nbt.NBTTagCompound tag) {
        func_70109_d(tag);
        return tag;
    }


    public Entity107(World world) {
        super(world);
    }

    /** The mover of the 1.12 call that 1.7.10's {@code moveEntity} stands in for. */
    private MoverType portium$mover = MoverType.SELF;

    /** {@code moveEntity(x, y, z)}. */
    public void func_70091_d(double x, double y, double z) {
        super.move(this.portium$mover, x, y, z);
    }

    /** 1.12's moves reach the mod's {@code moveEntity} (taint spores and taintacles stay put by overriding it). */
    @Override
    public void move(MoverType type, double x, double y, double z) {
        MoverType was = this.portium$mover;
        this.portium$mover = type;
        try {
            func_70091_d(x, y, z);
        } finally {
            this.portium$mover = was;
        }
    }

    /** {@code fall(distance)}. */
    public void func_70069_a(float distance) {
        super.fall(distance, 1.0F);
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
        func_70069_a(distance * damageMultiplier);
    }

    /** {@code isEntityInvulnerable()}. */
    public boolean func_85032_ar() {
        return super.getIsInvulnerable();
    }

    @Override
    public boolean isEntityInvulnerable(DamageSource source) {
        return func_85032_ar() || super.isEntityInvulnerable(source);
    }

    /** What 1.12's {@code changeDimension} made, for the call that 1.7.10's {@code travelToDimension} stands in for. */
    private Entity portium$moved;

    /** {@code travelToDimension(dimension)}. */
    public void func_71027_c(int dimension) {
        this.portium$moved = super.changeDimension(dimension);
    }

    @Override
    @javax.annotation.Nullable
    public Entity changeDimension(int dimension) {
        this.portium$moved = null;
        func_71027_c(dimension);
        Entity moved = this.portium$moved;
        this.portium$moved = null;
        return moved;
    }

    private net.minecraft.block.state.IBlockState portium$fallState;
    private net.minecraft.util.math.BlockPos portium$fallPos;

    /** {@code updateFallState(distance, onGround)}. */
    protected void func_70064_a(double distance, boolean onGround) {
        if (this.portium$fallPos != null) super.updateFallState(distance, onGround, this.portium$fallState, this.portium$fallPos);
    }

    @Override
    protected void updateFallState(double distance, boolean onGround, net.minecraft.block.state.IBlockState state, net.minecraft.util.math.BlockPos pos) {
        this.portium$fallState = state;
        this.portium$fallPos = pos;
        func_70064_a(distance, onGround);
    }

    /** {@code playStepSound(x, y, z, block)}. */
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        super.playStepSound(new net.minecraft.util.math.BlockPos(x, y, z), block);
    }

    @Override
    protected void playStepSound(net.minecraft.util.math.BlockPos pos, net.minecraft.block.Block block) {
        func_145780_a(pos.getX(), pos.getY(), pos.getZ(), block);
    }

    /** {@code getBrightnessForRender(partialTicks)} (client-only, as 1.12's). */
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public int func_70070_b(float partialTicks) {
        return super.getBrightnessForRender();
    }

    /** {@code func_145781_i(id)}: 1.7.10's hook when a watched value changed (1.12's data manager has its own). */
    public void func_145781_i(int id) {}

    /** {@code setSize(width, height)}: 1.12's is the same, under another id. */
    public void func_70105_a(float width, float height) {
        super.setSize(width, height);
    }

    /** As 1.7.10's EntityLivingBase: {@code attackTime} (kept by EntityShims107) counts down each tick. */
    @Override
    public void onEntityUpdate() {
        super.onEntityUpdate();
        com.michaelsebero.portium.mods107.shim.EntityShims107.tickAttackTime(this);
    }
}
