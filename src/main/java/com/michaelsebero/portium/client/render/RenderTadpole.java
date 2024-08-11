package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.client.model.ModelTadpole;
import com.michaelsebero.portium.entity.passive.EntityTadpole;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.19's tadpole renderer. */
@SideOnly(Side.CLIENT)
public class RenderTadpole extends RenderLiving<EntityTadpole> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/entity/tadpole/tadpole.png");

    public RenderTadpole(RenderManager manager) {
        super(manager, new ModelTadpole(), 0.14F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityTadpole entity) {
        return TEXTURE;
    }
}
