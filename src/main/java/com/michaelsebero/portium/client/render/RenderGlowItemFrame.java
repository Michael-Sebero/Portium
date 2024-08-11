package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.RenderItemFrame;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

/** 1.12's item frame renderer drawing the glow item frame's models ({@code portium:glow_item_frame}, normal and map). */
public class RenderGlowItemFrame extends RenderItemFrame {

    public static final ModelResourceLocation FRAME = new ModelResourceLocation(Tags.MOD_ID + ":glow_item_frame", "normal");
    public static final ModelResourceLocation MAP = new ModelResourceLocation(Tags.MOD_ID + ":glow_item_frame", "map");

    public RenderGlowItemFrame(RenderManager manager) {
        super(manager, Minecraft.getMinecraft().getRenderItem());
        ObfuscationReflectionHelper.setPrivateValue(RenderItemFrame.class, this, FRAME, "field_177072_f");
        ObfuscationReflectionHelper.setPrivateValue(RenderItemFrame.class, this, MAP, "field_177073_g");
    }
}
