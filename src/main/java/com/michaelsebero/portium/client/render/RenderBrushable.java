package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.block.v120.BlockBrushable;
import com.michaelsebero.portium.block.v120.TileEntityBrushable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** BrushableBlockRenderer: once dusted, the item inside shows through the side being brushed, further out each stage. */
@SideOnly(Side.CLIENT)
public class RenderBrushable extends TileEntitySpecialRenderer<TileEntityBrushable> {

    @Override
    public void render(TileEntityBrushable tile, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (tile.getWorld() == null) return;
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (!(state.getBlock() instanceof BlockBrushable)) return;
        int dusted = state.getValue(BlockBrushable.DUSTED);
        EnumFacing direction = tile.hitDirection();
        ItemStack stack = tile.item();
        if (dusted <= 0 || direction == null || stack.isEmpty()) return;
        float[] t = {0.5F, 0.0F, 0.5F};
        float f = dusted / 10.0F * 0.75F;
        switch (direction) {
            case EAST: t[0] = 0.73F + f; break;
            case WEST: t[0] = 0.25F - f; break;
            case UP: t[1] = 0.25F + f; break;
            case DOWN: t[1] = -0.23F - f; break;
            case NORTH: t[2] = 0.25F - f; break;
            default: t[2] = 0.73F + f; break;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + t[0], y + 0.5F + t[1], z + t[2]);
        GlStateManager.rotate(75.0F, 0.0F, 1.0F, 0.0F);
        boolean ew = direction == EnumFacing.EAST || direction == EnumFacing.WEST;
        GlStateManager.rotate((ew ? 90 : 0) + 11, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(0.5F, 0.5F, 0.5F);
        int light = tile.getWorld().getCombinedLight(tile.getPos().offset(direction), 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 65535, light >> 16);
        RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem().renderItem(stack, ItemCameraTransforms.TransformType.FIXED);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }
}
