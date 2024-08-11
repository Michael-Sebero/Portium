package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.world.World;

/**
 * What a 1.16 mod's ground navigators (Ars Nouveau's carbuncle navigator, from Minecolonies) extend in place of 1.16's
 * {@code GroundPathNavigator}: 1.12's, with 1.16's names for what 1.12 names differently.
 */
public class GroundPathNavigator116 extends PathNavigateGround {

    public GroundPathNavigator116(EntityLiving entity, World world) {
        super(entity, world);
    }

    /** 1.16's {@code setCanSwim(boolean)}. */
    @Srg("func_212239_d")
    public void setCanSwim116(boolean canSwim) {
        setCanSwim(canSwim);
    }
}
