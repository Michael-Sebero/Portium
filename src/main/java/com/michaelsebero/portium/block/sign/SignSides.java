package com.michaelsebero.portium.block.sign;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.BlockWallSign;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.world.World;

/**
 * 1.20's two-sided signs on 1.12's {@code TileEntitySign} (all signs: vanilla, Portium's woods, hanging signs). The front
 * is 1.12's {@code signText} with Portium's colour and glow ({@link IDyedSign}); the back is kept beside it, and so is
 * 1.20's wax.
 */
public final class SignSides {

    /** Implemented by {@code TileEntitySign} (MixinTileEntitySignSides). */
    public interface Sided {
        ITextComponent[] portium$getBackText();

        EnumDyeColor portium$getBackColor();

        boolean portium$setBackColor(EnumDyeColor color);

        boolean portium$isBackGlowing();

        boolean portium$setBackGlowing(boolean glowing);

        boolean portium$isWaxed();

        void portium$setWaxed(boolean waxed);

        /** Which side the editor opened by right-clicking is for (server: the player's click; reset when they're done). */
        boolean portium$isEditingBack();

        void portium$setEditingBack(boolean back);

        /** 1.12's isEditable, whose setter only clients have. */
        void portium$setEditable(boolean editable);
    }

    private SignSides() {}

    /**
     * 1.20's SignBlockEntity.isFacingFrontText: whether an entity stands on the front's side, within 90 degrees of the
     * way the front faces, measured from the middle of the sign's box.
     */
    public static boolean isFacingFront(World world, BlockPos pos, IBlockState state, Entity entity) {
        AxisAlignedBB box = state.getBoundingBox(world, pos);
        double dx = entity.posX - (pos.getX() + (box.minX + box.maxX) / 2.0D);
        double dz = entity.posZ - (pos.getZ() + (box.minZ + box.maxZ) / 2.0D);
        float angle = (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        return Math.abs(MathHelper.wrapDegrees(textYaw(state) - angle)) <= 90.0F;
    }

    /** The yaw the front's text faces, as 1.20's getYRotationDegrees (0: south, 90: west). */
    public static float textYaw(IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof PortiumHangingSigns.Hanging) return ((PortiumHangingSigns.Hanging) block).yRotation(state);
        if (block instanceof BlockStandingSign) return state.getValue(BlockStandingSign.ROTATION) * 22.5F;
        if (block instanceof BlockWallSign) return state.getValue(BlockWallSign.FACING).getHorizontalAngle();
        return 0.0F;
    }

    /** A side's lines: the front's are 1.12's. */
    public static ITextComponent[] text(TileEntitySign sign, boolean front) {
        return front ? sign.signText : ((Sided) sign).portium$getBackText();
    }

    /** Whether any line of a side runs a command when clicked (1.12's executeCommand runs those of the front). */
    public static boolean hasCommands(ITextComponent[] lines) {
        for (ITextComponent line : lines) {
            if (line == null) continue;
            for (ITextComponent part : line) {
                ClickEvent click = part.getStyle().getClickEvent();
                if (click != null && click.getAction() == ClickEvent.Action.RUN_COMMAND) return true;
            }
        }
        return false;
    }
}
