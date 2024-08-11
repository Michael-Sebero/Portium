package com.michaelsebero.portium.mods107.api;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/**
 * Forge 1.7.10's {@code IExtendedEntityProperties} (removed in 1.12, where capabilities replaced it): data a mod keeps
 * on an entity, registered with {@code entity.registerExtendedProperties(name, properties)} (usually as the entity is
 * constructed) and saved with the entity. Ars Magica 2's mana and spells, Witchery's vampires and werewolves live here.
 * Kept per entity by EntityShims107, saved and loaded with the entity's own data (MixinEntityExtended107).
 */
public interface IExtendedEntityProperties {

    void saveNBTData(NBTTagCompound compound);

    void loadNBTData(NBTTagCompound compound);

    void init(Entity entity, World world);
}
