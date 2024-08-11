package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.entity.Entity;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;

/** What a 1.7.10 mod's teleporters extend: 1.7.10's placing took the entity's position, 1.12's only its yaw. */
public class Teleporter107 extends Teleporter {

    public Teleporter107(WorldServer world) {
        super(world);
    }

    /** {@code placeInPortal(entity, x, y, z, yaw)}. */
    public void func_77185_a(Entity entity, double x, double y, double z, float yaw) {
        super.placeInPortal(entity, yaw);
    }

    @Override
    public void placeInPortal(Entity entity, float yaw) {
        func_77185_a(entity, entity.posX, entity.posY, entity.posZ, yaw);
    }

    /** {@code placeInExistingPortal(entity, x, y, z, yaw)}. */
    public boolean func_77184_b(Entity entity, double x, double y, double z, float yaw) {
        return super.placeInExistingPortal(entity, yaw);
    }

    @Override
    public boolean placeInExistingPortal(Entity entity, float yaw) {
        return func_77184_b(entity, entity.posX, entity.posY, entity.posZ, yaw);
    }
}
