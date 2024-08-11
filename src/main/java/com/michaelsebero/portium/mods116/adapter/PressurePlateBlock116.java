package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import net.minecraft.block.BlockPressurePlate;

/**
 * What a 1.16 mod's pressure plates are, made or extended: 1.12's pressure plate (with Portium's additions to blocks)
 * made from 1.16's properties and sensitivity (1.16's enum, taken as an object: the same two constants by name).
 */
public class PressurePlateBlock116 extends BlockPressurePlate {

    public PressurePlateBlock116(Object sensitivity, Block$Properties properties) {
        super(properties.getMaterial(), sensitivity instanceof Enum && "MOBS".equals(((Enum<?>) sensitivity).name()) ? Sensitivity.MOBS : Sensitivity.EVERYTHING);
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
    }
}
