package com.michaelsebero.portium.mods107.api;

import net.minecraft.entity.Entity;
import net.minecraft.entity.IMerchant;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

/** 1.7.10's {@code IMerchant}, which mods' traders implement (Witchery's demon, goblin): 1.12 also asks where it is and its name. */
public interface LegacyMerchant107 extends IMerchant {

    @Override
    default World getWorld() {
        return ((Object) this) instanceof Entity ? ((Entity) (Object) this).world : null;
    }

    @Override
    default BlockPos getPos() {
        return ((Object) this) instanceof Entity ? new BlockPos((Entity) (Object) this) : BlockPos.ORIGIN;
    }

    @Override
    default ITextComponent getDisplayName() {
        return ((Object) this) instanceof Entity ? ((Entity) (Object) this).getDisplayName() : new TextComponentString("Merchant");
    }
}
