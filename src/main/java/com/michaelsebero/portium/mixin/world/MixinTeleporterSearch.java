package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.PortiumConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.12's search for an existing portal reads every block within 128 of the arrival point, and a read in a chunk nobody has
 * generated generates it: some three hundred chunks at the moment the player arrives. A chunk never generated holds no
 * portal, so it reads as air instead (1.16 looks only at what exists, through its points of interest).
 */
@Mixin(Teleporter.class)
public abstract class MixinTeleporterSearch {

    /** Chunks asked about during one search: 1 had been generated, 2 had not. */
    @Unique
    private final Long2ByteOpenHashMap portium$generated = new Long2ByteOpenHashMap();

    @Inject(method = "placeInExistingPortal", at = @At("HEAD"))
    private void portium$startSearch(net.minecraft.entity.Entity entity, float yaw, CallbackInfoReturnable<Boolean> cir) {
        this.portium$generated.clear();
    }

    @Redirect(method = "placeInExistingPortal", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
    private IBlockState portium$existingStateOnly(WorldServer world, BlockPos pos) {
        if (!PortiumConfig.mechanics.portalSearchSkipsUngenerated) return world.getBlockState(pos);
        long chunk = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        byte known = this.portium$generated.get(chunk);
        if (known == 0) {
            // Loaded, or on disk: reading it loads it. Neither: never generated, so nothing there.
            known = world.isBlockLoaded(pos, false) || world.getChunkProvider().isChunkGeneratedAt(pos.getX() >> 4, pos.getZ() >> 4) ? (byte) 1 : (byte) 2;
            this.portium$generated.put(chunk, known);
        }
        return known == 1 ? world.getBlockState(pos) : Blocks.AIR.getDefaultState();
    }
}
