package com.michaelsebero.portium.entity.vehicle;

import com.michaelsebero.portium.init.Content120;
import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 1.19's mangrove boat and 1.20's cherry boat and bamboo raft (Boat.Type's woods 1.12 lacks), and the base of the chest
 * boats. A boat of 1.12's own woods stays vanilla's EntityBoat; this keeps its wood by name and tells vanilla's code
 * the nearest wood 1.12 has (oak), so the planks it drops when it breaks on landing are swapped for its own.
 */
public class EntityBoat120 extends EntityBoat {

    public static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo"};
    private static final DataParameter<Integer> WOOD = EntityDataManager.createKey(EntityBoat120.class, DataSerializers.VARINT);

    public EntityBoat120(World world) {
        super(world);
    }

    public EntityBoat120(World world, double x, double y, double z, int wood) {
        super(world, x, y, z);
        setWood(wood);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(WOOD, 0);
    }

    public int getWood() {
        int wood = this.dataManager.get(WOOD);
        return wood >= 0 && wood < WOODS.length ? wood : 0;
    }

    public String getWoodName() {
        return WOODS[getWood()];
    }

    public void setWood(int wood) {
        this.dataManager.set(WOOD, wood);
        setBoatType(wood < 6 ? EntityBoat.Type.byId(wood) : EntityBoat.Type.OAK);
    }

    public boolean isRaft() {
        return getWood() == 8;
    }

    public boolean hasChest() {
        return false;
    }

    @Override
    public Item getItemBoat() {
        Item item = Content120.boatItem(getWood(), hasChest());
        return item != null ? item : super.getItemBoat();
    }

    /** 1.20: a raft carries its riders higher. */
    @Override
    public double getMountedYOffset() {
        return isRaft() ? 0.25D : super.getMountedYOffset();
    }

    /** A boat breaking on landing drops its own wood's planks (1.12's code asks for planks of its boat type). */
    @Override
    public EntityItem entityDropItem(ItemStack stack, float offsetY) {
        if (getWood() >= 6 && stack.getItem() == Item.getItemFromBlock(Blocks.PLANKS)) {
            Block planks = PortiumBlocks.WOODS_120.get(getWoodName() + "_planks");
            if (planks != null) stack = new ItemStack(planks, stack.getCount());
        }
        return super.entityDropItem(stack, offsetY);
    }

    /** 1.20's single passenger sits a little forward of the middle in a chest boat, clear of the chest. */
    protected float singlePassengerOffset() {
        return 0.0F;
    }

    @Override
    public void updatePassenger(Entity passenger) {
        super.updatePassenger(passenger);
        float offset = singlePassengerOffset();
        if (offset != 0.0F && isPassenger(passenger) && getPassengers().size() == 1) {
            Vec3d shift = new Vec3d(offset, 0.0D, 0.0D).rotateYaw(-this.rotationYaw * 0.017453292F - ((float) Math.PI / 2F));
            passenger.setPosition(passenger.posX + shift.x, passenger.posY, passenger.posZ + shift.z);
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setString("portium:Wood", getWoodName());
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        String wood = compound.getString("portium:Wood");
        for (int i = 0; i < WOODS.length; i++) {
            if (WOODS[i].equals(wood)) setWood(i);
        }
    }
}
