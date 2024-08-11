package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** What a 1.7.10 mod's renderer extending {@code RenderPlayer} extends: 1.7.10's constructor took no manager (see {@link RenderManagers107}). */
@SideOnly(Side.CLIENT)
public class RenderPlayer107 extends RenderPlayer {

    public RenderPlayer107() {
        super(RenderManagers107.manager());
        RenderManagers107.made(this);
    }

    /** {@code setRenderManager(manager)}. */
    public void func_76976_a(RenderManager manager) {
        RenderManagers107.set(this, manager);
    }
}
