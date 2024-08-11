package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderSquid;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.util.ResourceLocation;

/** 1.17's glow squid renderer: the squid's model and its own texture; its light comes from the entity (EntityGlowSquid). */
public class RenderGlowSquid extends RenderSquid {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/entity/squid/glow_squid.png");

    public RenderGlowSquid(RenderManager manager) {
        super(manager);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySquid entity) {
        return TEXTURE;
    }
}
