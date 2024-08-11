package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.client.model.ModelGoat;
import com.michaelsebero.portium.entity.passive.EntityGoat;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** 1.17's goat renderer. */
public class RenderGoat extends RenderLiving<EntityGoat> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/entity/goat/goat.png");

    public RenderGoat(RenderManager manager) {
        super(manager, new ModelGoat(), 0.7F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityGoat entity) {
        return TEXTURE;
    }
}
