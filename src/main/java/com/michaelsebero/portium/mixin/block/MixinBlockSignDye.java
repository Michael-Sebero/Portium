package com.michaelsebero.portium.mixin.block;

import com.michaelsebero.portium.block.sign.IDyedSign;
import com.michaelsebero.portium.block.sign.SignSides;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSounds;
import com.michaelsebero.portium.item.BannerPatterns116;
import net.minecraft.block.BlockSign;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Right-clicking a sign, as 1.20's SignBlock.use, on the side the player faces (SignSides): its click commands run;
 * a waxed sign refuses anything else; a dye colours that side's text (1.14), a glow ink sac makes it glow and an ink sac
 * puts the glow out (1.17), honeycomb waxes the sign (1.20); otherwise the player edits that side's text (1.20: any
 * time, not only when placing it), unless someone else is.
 */
@Mixin(BlockSign.class)
public abstract class MixinBlockSignDye {

    @Inject(method = "onBlockActivated", at = @At("HEAD"), cancellable = true)
    private void portium$use(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing, float hitX, float hitY,
                             float hitZ, CallbackInfoReturnable<Boolean> cir) {
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileEntitySign) || !(tile instanceof SignSides.Sided)) return;
        TileEntitySign sign = (TileEntitySign) tile;
        SignSides.Sided sides = (SignSides.Sided) tile;
        cir.setReturnValue(true);
        if (world.isRemote) return;
        ItemStack stack = player.getHeldItem(hand);
        boolean front = SignSides.isFacingFront(world, pos, state, player);
        ITextComponent[] text = SignSides.text(sign, front);
        boolean commands = SignSides.hasCommands(text);
        if (commands) portium$runCommands(sign, front, player);
        if (sides.portium$isWaxed()) {
            world.playSound(null, pos, PortiumSounds.BLOCK_SIGN_WAXED_INTERACT_FAIL, SoundCategory.BLOCKS, 1.0F, 1.0F);
            return;
        }
        boolean otherEditing = sign.getIsEditable() && sign.getPlayer() != null && sign.getPlayer() != player && !sign.getPlayer().isDead
                && sign.getPlayer().world == world && sign.getPlayer().getDistanceSq(pos) < 64.0D;
        if (player.capabilities.allowEdit && !otherEditing && portium$apply(world, pos, state, sign, front, stack, player)) {
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            return;
        }
        if (commands) return;
        if (!otherEditing && player.capabilities.allowEdit && portium$plain(text)) {
            sides.portium$setEditingBack(!front);
            sides.portium$setEditable(true);
            sign.setPlayer(player);
            player.openEditSign(sign);
        }
    }

    /** A sign applicator (1.20's SignApplicator) on one side; whether it did anything. */
    private static boolean portium$apply(World world, BlockPos pos, IBlockState state, TileEntitySign sign, boolean front, ItemStack stack, EntityPlayer player) {
        if (stack.isEmpty()) return false;
        IDyedSign dyed = (IDyedSign) sign;
        SignSides.Sided sides = (SignSides.Sided) sign;
        boolean glowing = front ? dyed.portium$isGlowing() : sides.portium$isBackGlowing();
        boolean changed;
        SoundEvent sound;
        if (PortiumItems.HONEYCOMB != null && stack.getItem() == PortiumItems.HONEYCOMB) {
            sides.portium$setWaxed(true);
            if (world instanceof WorldServer) {
                // 1.20's wax-on particles (level event 3003); 1.12's nearest, as copper waxing uses.
                ((WorldServer) world).spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.0);
            }
            changed = true;
            sound = PortiumSounds.ITEM_HONEYCOMB_WAX_ON;
        } else if (PortiumItems.GLOW_INK_SAC != null && stack.getItem() == PortiumItems.GLOW_INK_SAC) {
            changed = !glowing && (front ? dyed.portium$setGlowing(true) : sides.portium$setBackGlowing(true));
            sound = PortiumSounds.ITEM_GLOW_INK_SAC_USE;
        } else if (stack.getItem() == net.minecraft.init.Items.DYE && stack.getMetadata() == 0 && glowing) {
            changed = front ? dyed.portium$setGlowing(false) : sides.portium$setBackGlowing(false);
            sound = PortiumSounds.ITEM_INK_SAC_USE;
        } else {
            EnumDyeColor color = BannerPatterns116.dyeColor(stack);
            if (color == null) return false;
            changed = front ? dyed.portium$setColor(color) : sides.portium$setBackColor(color);
            sound = PortiumSounds.ITEM_DYE_USE;
        }
        if (!changed) return false;
        sign.markDirty();
        world.notifyBlockUpdate(pos, state, state, 3);
        world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    /** 1.20's hasEditableText: every line plain text (no click events, translations or the like). */
    private static boolean portium$plain(ITextComponent[] text) {
        for (ITextComponent line : text) {
            if (line == null) continue;
            for (ITextComponent part : line) {
                if (!(part instanceof TextComponentString) || part.getStyle().getClickEvent() != null) return false;
            }
        }
        return true;
    }

    /** 1.12 runs the front's commands; the back's are run the same way, with its lines in the front's place meanwhile. */
    private static void portium$runCommands(TileEntitySign sign, boolean front, EntityPlayer player) {
        if (front) {
            sign.executeCommand(player);
            return;
        }
        ITextComponent[] saved = sign.signText.clone();
        ITextComponent[] back = ((SignSides.Sided) sign).portium$getBackText();
        System.arraycopy(back, 0, sign.signText, 0, Math.min(back.length, sign.signText.length));
        try {
            sign.executeCommand(player);
        } finally {
            System.arraycopy(saved, 0, sign.signText, 0, saved.length);
        }
    }
}
