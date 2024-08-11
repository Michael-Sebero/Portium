package com.michaelsebero.portium.mods107.api;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.eventhandler.Event;

/** Forge 1.7.10's {@code AchievementEvent} (1.12 has advancements instead): kept so a mod's handler (Ars Magica 2's) loads; never posted. */
@Event.HasResult
public class AchievementEvent107 extends Event {

    public Achievement achievement;
    public EntityPlayer entityPlayer;

    public AchievementEvent107() {}
}
