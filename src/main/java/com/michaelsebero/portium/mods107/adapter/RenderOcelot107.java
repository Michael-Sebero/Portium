package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.renderer.entity.RenderOcelot;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** What a 1.7.10 mod's renderer extending {@code RenderOcelot} extends: 1.7.10's constructor took no manager (see {@link RenderManagers107}). */
@SideOnly(Side.CLIENT)
public class RenderOcelot107 extends RenderOcelot {

    public RenderOcelot107(net.minecraft.client.model.ModelBase model, float shadowSize) {
        super(RenderManagers107.manager());
        RenderManagers107.made(this);
    }

    /** {@code setRenderManager(manager)}. */
    public void func_76976_a(RenderManager manager) {
        RenderManagers107.set(this, manager);
    }
}
