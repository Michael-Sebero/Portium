package com.michaelsebero.portium.block.building;

import net.minecraft.block.BlockButtonWood;
import net.minecraft.block.SoundType;

/** Exposes the protected vanilla wooden button constructor for the five new wood types (1.13). */
public class BlockWoodButton extends BlockButtonWood {

    public BlockWoodButton() {
        this.setHardness(0.5F);
        this.setSoundType(SoundType.WOOD);
    }

    /** 1.20's wood sets click with their own sounds (WoodSounds); 1.12's otherwise. */
    @Override
    protected void playClickSound(@javax.annotation.Nullable net.minecraft.entity.player.EntityPlayer player, net.minecraft.world.World world,
            net.minecraft.util.math.BlockPos pos) {
        WoodSounds.Set set = WoodSounds.of(this);
        if (set == null) super.playClickSound(player, world, pos);
        else world.playSound(player, pos, set.buttonOn, net.minecraft.util.SoundCategory.BLOCKS, 0.3F, 0.6F);
    }

    @Override
    protected void playReleaseSound(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos) {
        WoodSounds.Set set = WoodSounds.of(this);
        if (set == null) super.playReleaseSound(world, pos);
        else world.playSound(null, pos, set.buttonOff, net.minecraft.util.SoundCategory.BLOCKS, 0.3F, 0.5F);
    }
}
