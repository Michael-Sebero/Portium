package com.michaelsebero.portium.mixin.network;

import com.michaelsebero.portium.block.sign.SignSides;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.CPacketUpdateSign;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20: text sent from a sign's editor goes to the side it was opened for (MixinBlockSignDye), and the edit then ends:
 * the sign isn't editable again until someone right-clicks it (1.12 left it editable by whoever placed it).
 */
@Mixin(NetHandlerPlayServer.class)
public abstract class MixinNetHandlerPlayServerSign {

    @Shadow
    public EntityPlayerMP player;

    @Inject(method = "processUpdateSign", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/PacketThreadUtil;checkThreadAndEnqueue(Lnet/minecraft/network/Packet;Lnet/minecraft/network/INetHandler;Lnet/minecraft/util/IThreadListener;)V"))
    private void portium$backText(CPacketUpdateSign packet, CallbackInfo ci) {
        WorldServer world = this.player.getServerWorld();
        if (!world.isBlockLoaded(packet.getPosition())) return;
        TileEntity tile = world.getTileEntity(packet.getPosition());
        if (!(tile instanceof TileEntitySign) || !(tile instanceof SignSides.Sided)) return;
        TileEntitySign sign = (TileEntitySign) tile;
        SignSides.Sided sides = (SignSides.Sided) tile;
        if (!sides.portium$isEditingBack()) return;
        ci.cancel();
        if (!sign.getIsEditable() || sign.getPlayer() != this.player) return;
        this.player.markPlayerActive();
        ITextComponent[] back = sides.portium$getBackText();
        String[] lines = packet.getLines();
        for (int i = 0; i < Math.min(lines.length, back.length); i++) {
            back[i] = new TextComponentString(TextFormatting.getTextWithoutFormattingCodes(lines[i]));
        }
        portium$endEdit(sign);
        sign.markDirty();
        IBlockState state = world.getBlockState(packet.getPosition());
        world.notifyBlockUpdate(packet.getPosition(), state, state, 3);
    }

    @Inject(method = "processUpdateSign", at = @At("RETURN"))
    private void portium$endEdit(CPacketUpdateSign packet, CallbackInfo ci) {
        if (!this.player.server.isCallingFromMinecraftThread()) return;
        TileEntity tile = this.player.getServerWorld().isBlockLoaded(packet.getPosition()) ? this.player.getServerWorld().getTileEntity(packet.getPosition()) : null;
        if (tile instanceof TileEntitySign && tile instanceof SignSides.Sided && ((TileEntitySign) tile).getPlayer() == this.player) {
            portium$endEdit((TileEntitySign) tile);
        }
    }

    private static void portium$endEdit(TileEntitySign sign) {
        ((SignSides.Sided) sign).portium$setEditingBack(false);
        ((SignSides.Sided) sign).portium$setEditable(false);
    }
}
