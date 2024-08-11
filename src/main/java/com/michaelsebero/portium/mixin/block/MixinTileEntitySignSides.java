package com.michaelsebero.portium.mixin.block;

import com.michaelsebero.portium.block.sign.SignSides;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.20's back text and wax on every sign, saved as 1.20 saves them ({@code back_text}: messages as JSON, color,
 * has_glowing_text; {@code is_waxed}) beside 1.12's front lines, and sent with the sign.
 */
@Mixin(TileEntitySign.class)
public abstract class MixinTileEntitySignSides implements SignSides.Sided {

    @Shadow
    private boolean isEditable;

    @Unique
    private ITextComponent[] portium$back;
    @Unique
    private EnumDyeColor portium$backColor;
    @Unique
    private boolean portium$backGlowing;
    @Unique
    private boolean portium$waxed;
    @Unique
    private boolean portium$editingBack;

    @Override
    public ITextComponent[] portium$getBackText() {
        // Made lazily: a mixin's field initializer isn't run for every way a block entity is made.
        if (this.portium$back == null) {
            this.portium$back = new ITextComponent[4];
            for (int i = 0; i < 4; i++) this.portium$back[i] = new TextComponentString("");
        }
        return this.portium$back;
    }

    @Override
    public EnumDyeColor portium$getBackColor() {
        return this.portium$backColor == null ? EnumDyeColor.BLACK : this.portium$backColor;
    }

    @Override
    public boolean portium$setBackColor(EnumDyeColor color) {
        if (color == this.portium$getBackColor()) return false;
        this.portium$backColor = color;
        return true;
    }

    @Override
    public boolean portium$isBackGlowing() {
        return this.portium$backGlowing;
    }

    @Override
    public boolean portium$setBackGlowing(boolean glowing) {
        if (glowing == this.portium$backGlowing) return false;
        this.portium$backGlowing = glowing;
        return true;
    }

    @Override
    public boolean portium$isWaxed() {
        return this.portium$waxed;
    }

    @Override
    public void portium$setWaxed(boolean waxed) {
        this.portium$waxed = waxed;
    }

    @Override
    public boolean portium$isEditingBack() {
        return this.portium$editingBack;
    }

    @Override
    public void portium$setEditingBack(boolean back) {
        this.portium$editingBack = back;
    }

    @Override
    public void portium$setEditable(boolean editable) {
        this.isEditable = editable;
    }

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void portium$writeSides(NBTTagCompound compound, CallbackInfoReturnable<NBTTagCompound> cir) {
        NBTTagCompound back = new NBTTagCompound();
        NBTTagList messages = new NBTTagList();
        for (ITextComponent line : this.portium$getBackText()) {
            messages.appendTag(new NBTTagString(ITextComponent.Serializer.componentToJson(line == null ? new TextComponentString("") : line)));
        }
        back.setTag("messages", messages);
        back.setString("color", this.portium$getBackColor().getName());
        back.setBoolean("has_glowing_text", this.portium$backGlowing);
        cir.getReturnValue().setTag("back_text", back);
        cir.getReturnValue().setBoolean("is_waxed", this.portium$waxed);
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void portium$readSides(NBTTagCompound compound, CallbackInfo ci) {
        ITextComponent[] lines = this.portium$getBackText();
        NBTTagCompound back = compound.getCompoundTag("back_text");
        NBTTagList messages = back.getTagList("messages", 8);
        for (int i = 0; i < 4; i++) {
            ITextComponent line = null;
            if (i < messages.tagCount()) {
                try {
                    line = ITextComponent.Serializer.jsonToComponent(messages.getStringTagAt(i));
                } catch (RuntimeException e) {
                    line = new TextComponentString(messages.getStringTagAt(i));
                }
            }
            lines[i] = line == null ? new TextComponentString("") : line;
        }
        EnumDyeColor color = EnumDyeColor.BLACK;
        for (EnumDyeColor candidate : EnumDyeColor.values()) {
            if (candidate.getName().equals(back.getString("color"))) color = candidate;
        }
        this.portium$backColor = color;
        this.portium$backGlowing = back.getBoolean("has_glowing_text");
        this.portium$waxed = compound.getBoolean("is_waxed");
    }
}
