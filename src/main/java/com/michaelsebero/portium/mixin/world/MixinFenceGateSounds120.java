package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.block.building.WoodSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fence gates of 1.20's wood sets open and close with their own sounds (WoodSounds). */
@Mixin(BlockFenceGate.class)
public abstract class MixinFenceGateSounds120 {

    @Redirect(method = {"onBlockActivated", "neighborChanged"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;playEvent(Lnet/minecraft/entity/player/EntityPlayer;ILnet/minecraft/util/math/BlockPos;I)V"))
    private void portium$sound(World world, EntityPlayer player, int event, BlockPos pos, int data) {
        if (!WoodSounds.playEvent((Block) (Object) this, world, player, event, pos)) world.playEvent(player, event, pos, data);
    }
}
