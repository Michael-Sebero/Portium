package com.michaelsebero.portium.entity.vehicle;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;

/**
 * 1.19's chest boat (ChestBoat, ContainerEntity): one rider, 27 slots opened by sneaking (or when someone already rides
 * it), its contents dropped when it breaks. Opens as 1.12 opens any plain inventory (a chest screen).
 */
public class EntityChestBoat120 extends EntityBoat120 implements IInventory {

    private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
    private boolean dropContentsWhenDead = true;

    public EntityChestBoat120(World world) {
        super(world);
    }

    public EntityChestBoat120(World world, double x, double y, double z, int wood) {
        super(world, x, y, z, wood);
    }

    @Override
    public boolean hasChest() {
        return true;
    }

    @Override
    protected float singlePassengerOffset() {
        return 0.15F;
    }

    @Override
    protected boolean canFitPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (canFitPassenger(player) && !player.isSneaking()) return super.processInitialInteract(player, hand);
        if (!this.world.isRemote) player.displayGUIChest(this);
        return true;
    }

    @Override
    public void setDead() {
        if (!this.world.isRemote && this.dropContentsWhenDead) InventoryHelper.dropInventoryItems(this.world, this, this);
        super.setDead();
    }

    @Override
    public Entity changeDimension(int dimension, net.minecraftforge.common.util.ITeleporter teleporter) {
        this.dropContentsWhenDead = false;
        return super.changeDimension(dimension, teleporter);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        ItemStackHelper.saveAllItems(compound, this.items);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.items = NonNullList.withSize(getSizeInventory(), ItemStack.EMPTY);
        ItemStackHelper.loadAllItems(compound, this.items);
    }

    @Override
    public int getSizeInventory() {
        return 27;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return this.items.get(index);
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        return ItemStackHelper.getAndSplit(this.items, index, count);
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        return ItemStackHelper.getAndRemove(this.items, index);
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        this.items.set(index, stack);
        if (!stack.isEmpty() && stack.getCount() > getInventoryStackLimit()) stack.setCount(getInventoryStackLimit());
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public void markDirty() {}

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return !this.isDead && player.getDistanceSq(this) <= 64.0D;
    }

    @Override
    public void openInventory(EntityPlayer player) {}

    @Override
    public void closeInventory(EntityPlayer player) {}

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return true;
    }

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {}

    @Override
    public int getFieldCount() {
        return 0;
    }

    @Override
    public void clear() {
        this.items.clear();
    }
}
