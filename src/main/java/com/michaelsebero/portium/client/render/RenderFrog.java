package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.client.model.ModelFrog;
import com.michaelsebero.portium.entity.passive.EntityFrog;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.19's frog renderer: a texture per variant. */
@SideOnly(Side.CLIENT)
public class RenderFrog extends RenderLiving<EntityFrog> {

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[EntityFrog.Variant.values().length];

    static {
        for (EntityFrog.Variant variant : EntityFrog.Variant.values()) {
            TEXTURES[variant.ordinal()] = new ResourceLocation(Tags.MOD_ID, "textures/entity/frog/" + variant.name + "_frog.png");
        }
    }

    public RenderFrog(RenderManager manager) {
        super(manager, new ModelFrog(), 0.3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityFrog entity) {
        return TEXTURES[entity.getVariant().ordinal()];
    }
}
