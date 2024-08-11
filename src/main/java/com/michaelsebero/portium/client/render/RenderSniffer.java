package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.client.model.ModelSniffer;
import com.michaelsebero.portium.entity.passive.EntitySniffer;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.20's sniffer renderer. */
@SideOnly(Side.CLIENT)
public class RenderSniffer extends RenderLiving<EntitySniffer> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/entity/sniffer/sniffer.png");

    public RenderSniffer(RenderManager manager) {
        super(manager, new ModelSniffer(), 1.1F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySniffer entity) {
        return TEXTURE;
    }
}
