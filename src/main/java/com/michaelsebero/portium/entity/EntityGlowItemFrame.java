package com.michaelsebero.portium.entity;

import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSounds;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/** The glow item frame (1.17): an item frame drawn at full light, with sounds of its own, dropping itself. */
public class EntityGlowItemFrame extends EntityItemFrame implements IEntityAdditionalSpawnData {

    private boolean droppingSelf;

    public EntityGlowItemFrame(World world) {
        super(world);
    }

    public EntityGlowItemFrame(World world, BlockPos pos, EnumFacing facing) {
        super(world, pos, facing);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender() {
        // Block light 15, the sky light where it is.
        return super.getBrightnessForRender() & 0xFFFF0000 | 15 << 4;
    }

    @Override
    public void dropItemOrSelf(@Nullable Entity entity, boolean dropSelf) {
        this.droppingSelf = dropSelf;
        try {
            super.dropItemOrSelf(entity, dropSelf);
        } finally {
            this.droppingSelf = false;
        }
    }

    @Nullable
    @Override
    public EntityItem entityDropItem(ItemStack stack, float offsetY) {
        // The frame 1.12 drops for itself is an item frame; this one is a glow item frame.
        if (this.droppingSelf && stack.getItem() == Items.ITEM_FRAME && PortiumItems.GLOW_ITEM_FRAME != null) {
            this.droppingSelf = false;
            stack = new ItemStack(PortiumItems.GLOW_ITEM_FRAME);
        }
        return super.entityDropItem(stack, offsetY);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        ItemStack held = this.getDisplayedItem();
        return held.isEmpty() && PortiumItems.GLOW_ITEM_FRAME != null ? new ItemStack(PortiumItems.GLOW_ITEM_FRAME) : held.copy();
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(glowSound(sound), volume, pitch);
    }

    @Override
    public void playPlaceSound() {
        this.playSound(PortiumSounds.ENTITY_GLOW_ITEM_FRAME_PLACE, 1.0F, 1.0F);
    }

    private static SoundEvent glowSound(SoundEvent sound) {
        if (sound == SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM) return PortiumSounds.ENTITY_GLOW_ITEM_FRAME_ADD_ITEM;
        if (sound == SoundEvents.ENTITY_ITEMFRAME_BREAK) return PortiumSounds.ENTITY_GLOW_ITEM_FRAME_BREAK;
        if (sound == SoundEvents.ENTITY_ITEMFRAME_PLACE) return PortiumSounds.ENTITY_GLOW_ITEM_FRAME_PLACE;
        if (sound == SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM) return PortiumSounds.ENTITY_GLOW_ITEM_FRAME_REMOVE_ITEM;
        if (sound == SoundEvents.ENTITY_ITEMFRAME_ROTATE_ITEM) return PortiumSounds.ENTITY_GLOW_ITEM_FRAME_ROTATE_ITEM;
        return sound;
    }

    // FML spawns mod entities with their position only; a frame also needs the block it hangs on and its facing.

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(this.hangingPosition.toLong());
        buffer.writeByte(this.facingDirection == null ? EnumFacing.SOUTH.getHorizontalIndex() : this.facingDirection.getHorizontalIndex());
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        this.hangingPosition = BlockPos.fromLong(buffer.readLong());
        this.updateFacingWithBoundingBox(EnumFacing.byHorizontalIndex(buffer.readByte()));
    }
}
