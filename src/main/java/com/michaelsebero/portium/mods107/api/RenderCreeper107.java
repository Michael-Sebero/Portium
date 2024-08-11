package com.michaelsebero.portium.mods107.api;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderCreeper;

/** 1.7.10's {@code RenderCreeper} (made without the render manager, which 1.12's takes): mods' creeper-like renderers extend it (Ars Magica 2's mana creeper). */
public class RenderCreeper107 extends RenderCreeper {

    public RenderCreeper107() {
        super(Minecraft.getMinecraft().getRenderManager());
    }
}
