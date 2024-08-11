package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.client.model.ModelCamel;
import com.michaelsebero.portium.entity.passive.EntityCamel;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.20's camel renderer. */
@SideOnly(Side.CLIENT)
public class RenderCamel extends RenderLiving<EntityCamel> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/entity/camel/camel.png");

    public RenderCamel(RenderManager manager) {
        super(manager, new ModelCamel(), 0.7F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityCamel entity) {
        return TEXTURE;
    }
}
