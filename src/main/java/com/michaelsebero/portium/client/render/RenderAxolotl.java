package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.client.model.ModelAxolotl;
import com.michaelsebero.portium.entity.passive.EntityAxolotl;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** 1.17's axolotl renderer: a texture per colour. */
public class RenderAxolotl extends RenderLiving<EntityAxolotl> {

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[EntityAxolotl.Variant.values().length];

    static {
        for (EntityAxolotl.Variant variant : EntityAxolotl.Variant.values()) {
            TEXTURES[variant.ordinal()] = new ResourceLocation(Tags.MOD_ID, "textures/entity/axolotl/axolotl_" + variant.name + ".png");
        }
    }

    public RenderAxolotl(RenderManager manager) {
        super(manager, new ModelAxolotl(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityAxolotl entity) {
        return TEXTURES[entity.getVariant().ordinal()];
    }
}
