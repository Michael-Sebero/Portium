package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** What a 1.7.10 mod's entity renderers extend: 1.12's {@code Render} made without a manager, as 1.7.10's was (see {@link RenderManagers107}). */
@SideOnly(Side.CLIENT)
public abstract class Render107 extends Render<Entity> {

    protected Render107() {
        super(RenderManagers107.manager());
        RenderManagers107.made(this);
    }

    /** {@code bindEntityTexture(entity)}. */
    @SuppressWarnings("unchecked")
    public void func_110777_b(Entity entity) {
        net.minecraft.util.ResourceLocation texture = func_110775_a107(entity);
        if (texture != null) bindTexture(texture);
    }

    private net.minecraft.util.ResourceLocation func_110775_a107(Entity entity) {
        try {
            java.lang.reflect.Method method = net.minecraft.client.renderer.entity.Render.class.getDeclaredMethod(com.michaelsebero.portium.mods107.shim.WorldShims107.srgOrMethod(
                    net.minecraft.client.renderer.entity.Render.class, "func_110775_a", "getEntityTexture"), net.minecraft.entity.Entity.class);
            method.setAccessible(true);
            return (net.minecraft.util.ResourceLocation) method.invoke(this, entity);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** {@code setRenderManager(manager)}. */
    public void func_76976_a(RenderManager manager) {
        RenderManagers107.set(this, manager);
    }

    public static void fillPending() {
        RenderManagers107.fillPending();
    }
}
