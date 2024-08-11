package com.michaelsebero.portium.block.v120;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTable;

/**
 * BrushableBlockEntity: a loot table rolled at the first stroke, ten strokes 10 ticks apart to finish (the count falls
 * back by 2 every 4 ticks after 40 idle ones), the item dropped on the side brushed.
 */
public class TileEntityBrushable extends TileEntity {

    private int brushCount;
    private long brushCountResetsAtTick;
    private long coolDownEndsAtTick;
    private ItemStack item = ItemStack.EMPTY;
    @Nullable
    private EnumFacing hitDirection;
    @Nullable
    private ResourceLocation lootTable;
    private long lootTableSeed;

    public void setLootTable(ResourceLocation table, long seed) {
        this.lootTable = table;
        this.lootTableSeed = seed;
        this.markDirty();
    }

    @Nullable
    public EnumFacing hitDirection() {
        return this.hitDirection;
    }

    public ItemStack item() {
        return this.item;
    }

    /** True when this stroke finished it. */
    public boolean brush(long time, EntityPlayer player, EnumFacing side) {
        if (this.hitDirection == null) this.hitDirection = side;
        this.brushCountResetsAtTick = time + 40L;
        if (time < this.coolDownEndsAtTick || !(this.world instanceof WorldServer)) return false;
        this.coolDownEndsAtTick = time + 10L;
        this.unpackLootTable(player);
        int before = this.completionState();
        if (++this.brushCount >= 10) {
            this.brushingCompleted(player);
            return true;
        }
        this.world.scheduleUpdate(this.pos, this.getBlockType(), 40);
        int after = this.completionState();
        if (before != after) {
            IBlockState state = this.world.getBlockState(this.pos);
            this.world.setBlockState(this.pos, state.withProperty(BlockBrushable.DUSTED, after), 3);
        }
        this.sync();
        return false;
    }

    private void sync() {
        this.markDirty();
        IBlockState state = this.world.getBlockState(this.pos);
        this.world.notifyBlockUpdate(this.pos, state, state, 3);
    }

    public void unpackLootTable(@Nullable EntityPlayer player) {
        if (this.lootTable == null || !(this.world instanceof WorldServer)) return;
        WorldServer server = (WorldServer) this.world;
        LootTable table = server.getLootTableManager().getLootTableFromLocation(this.lootTable);
        if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
            net.minecraft.entity.player.EntityPlayerMP looter = (net.minecraft.entity.player.EntityPlayerMP) player;
            com.michaelsebero.portium.advancements.ModernTriggers116.CONTAINER_LOOT.trigger(looter, null, null, null, null, 0.0F, this.lootTable.toString());
            com.michaelsebero.portium.advancements.Triggers120.CONTAINER_LOOT.fire(new com.michaelsebero.portium.advancements.Triggers120.Event(looter)
                    .lootTable(this.lootTable.toString()));
        }
        LootContext.Builder context = new LootContext.Builder(server);
        if (player != null) context.withLuck(player.getLuck()).withPlayer(player);
        java.util.Random random = this.lootTableSeed == 0L ? new java.util.Random() : new java.util.Random(this.lootTableSeed);
        List<ItemStack> loot = table.generateLootForPools(random, context.build());
        this.item = loot.isEmpty() ? ItemStack.EMPTY : loot.get(0);
        this.lootTable = null;
        this.markDirty();
    }

    private void brushingCompleted(EntityPlayer player) {
        this.dropContent(player);
        IBlockState state = this.world.getBlockState(this.pos);
        this.world.playEvent(2001, this.pos, Block.getStateId(state));
        if (state.getBlock() instanceof BlockBrushable) {
            this.world.playSound(null, this.pos, ((BlockBrushable) state.getBlock()).brushCompletedSound(), net.minecraft.util.SoundCategory.PLAYERS, 1.0F, 1.0F);
        }
        Block next = state.getBlock() instanceof BlockBrushable ? ((BlockBrushable) state.getBlock()).turnsInto() : Blocks.AIR;
        this.world.setBlockState(this.pos, next.getDefaultState(), 3);
    }

    private void dropContent(EntityPlayer player) {
        this.unpackLootTable(player);
        if (this.item.isEmpty()) return;
        EnumFacing direction = this.hitDirection == null ? EnumFacing.UP : this.hitDirection;
        BlockPos at = this.pos.offset(direction);
        double width = 0.25D;
        double x = at.getX() + 0.5D * (1.0D - width) + width / 2.0D;
        double y = at.getY() + 0.5D + 0.125D;
        double z = at.getZ() + 0.5D * (1.0D - width) + width / 2.0D;
        EntityItem drop = new EntityItem(this.world, x, y, z, this.item.splitStack(this.world.rand.nextInt(21) + 10));
        drop.motionX = drop.motionY = drop.motionZ = 0.0D;
        this.world.spawnEntity(drop);
        this.item = ItemStack.EMPTY;
    }

    public void checkReset() {
        if (this.world == null || this.world.isRemote) return;
        long time = this.world.getTotalWorldTime();
        if (this.brushCount != 0 && time >= this.brushCountResetsAtTick) {
            int before = this.completionState();
            this.brushCount = Math.max(0, this.brushCount - 2);
            int after = this.completionState();
            if (before != after) {
                IBlockState state = this.world.getBlockState(this.pos);
                this.world.setBlockState(this.pos, state.withProperty(BlockBrushable.DUSTED, after), 3);
            }
            this.brushCountResetsAtTick = time + 4L;
        }
        if (this.brushCount == 0) {
            this.hitDirection = null;
            this.brushCountResetsAtTick = 0L;
            this.coolDownEndsAtTick = 0L;
        } else {
            this.world.scheduleUpdate(this.pos, this.getBlockType(), (int) Math.max(1L, this.brushCountResetsAtTick - time));
        }
    }

    private int completionState() {
        return this.brushCount == 0 ? 0 : this.brushCount < 3 ? 1 : this.brushCount < 6 ? 2 : 3;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("LootTable", 8)) {
            this.lootTable = new ResourceLocation(tag.getString("LootTable"));
            this.lootTableSeed = tag.getLong("LootTableSeed");
        } else if (tag.hasKey("item")) {
            this.item = new ItemStack(tag.getCompoundTag("item"));
        }
        this.hitDirection = tag.hasKey("hit_direction") ? EnumFacing.byIndex(tag.getInteger("hit_direction")) : null;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (this.lootTable != null) {
            tag.setString("LootTable", this.lootTable.toString());
            if (this.lootTableSeed != 0L) tag.setLong("LootTableSeed", this.lootTableSeed);
        } else {
            tag.setTag("item", this.item.writeToNBT(new NBTTagCompound()));
        }
        if (this.hitDirection != null) tag.setInteger("hit_direction", this.hitDirection.getIndex());
        return tag;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.writeToNBT(new NBTTagCompound());
        if (this.hitDirection != null) tag.setInteger("hit_direction", this.hitDirection.getIndex());
        tag.setTag("item", this.item.writeToNBT(new NBTTagCompound()));
        return tag;
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        NBTTagCompound tag = packet.getNbtCompound();
        this.item = tag.hasKey("item") ? new ItemStack(tag.getCompoundTag("item")) : ItemStack.EMPTY;
        this.hitDirection = tag.hasKey("hit_direction") ? EnumFacing.byIndex(tag.getInteger("hit_direction")) : null;
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }
}
