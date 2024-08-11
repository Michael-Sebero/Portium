package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.7.10's renderers were made without a manager (it gave itself to them when they registered); 1.12's take it in their constructors. A renderer made
 * before the manager exists gets it at the next stage.
 */
@SideOnly(Side.CLIENT)
public final class RenderManagers107 {

    private static final List<Render<?>> PENDING = new ArrayList<>();

    /** The manager for a constructor's super call (null if there isn't one yet; {@link #made} then keeps the renderer). */
    public static RenderManager manager() {
        return Minecraft.getMinecraft().getRenderManager();
    }

    public static void made(Render<?> render) {
        if (manager() == null) PENDING.add(render);
    }

    public static void set(Render<?> render, RenderManager manager) {
        try {
            Field field = Render.class.getDeclaredField(com.michaelsebero.portium.mods107.shim.WorldShims107.srgOrIn(Render.class, "field_76990_c", "renderManager"));
            field.setAccessible(true);
            field.set(render, manager);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Render.renderManager", e);
        }
    }

    static void fillPending() {
        RenderManager manager = manager();
        if (manager == null) return;
        for (Render<?> render : PENDING) set(render, manager);
        PENDING.clear();
    }

    private RenderManagers107() {}
}
