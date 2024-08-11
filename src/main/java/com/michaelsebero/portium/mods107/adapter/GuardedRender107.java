package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.client.DrawGuard107;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/** A 1.7.10 mod's entity renderer as 1.12 registers it: its drawing run inside {@link DrawGuard107}. */
@SideOnly(Side.CLIENT)
public final class GuardedRender107 extends Render<Entity> {

    private final Render<Entity> mod;

    @SuppressWarnings("unchecked")
    public GuardedRender107(Render<?> mod) {
        super(RenderManagers107.manager());
        this.mod = (Render<Entity>) mod;
    }

    @Override
    public boolean shouldRender(Entity entity, ICamera camera, double x, double y, double z) {
        return !DrawGuard107.off(this.mod) && this.mod.shouldRender(entity, camera, x, y, z);
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        DrawGuard107.run(this.mod, this.mod.getClass().getName(), () -> this.mod.doRender(entity, x, y, z, yaw, partialTicks));
    }

    @Override
    public void doRenderShadowAndFire(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        DrawGuard107.run(this.mod, this.mod.getClass().getName(), () -> this.mod.doRenderShadowAndFire(entity, x, y, z, yaw, partialTicks));
    }

    @Nullable
    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
