package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.client.model.ModelTrident;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Draws the 3D trident, the conduit shell and the decorated pot (with its sherds) for their item models. */
public class PortiumItemStackRenderer extends TileEntityItemStackRenderer {

    private final ModelTrident trident = new ModelTrident();

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        Item item = stack.getItem();
        if (item == PortiumItems.TRIDENT) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(RenderTrident.TEXTURE);
            GlStateManager.pushMatrix();
            GlStateManager.scale(1.0F, -1.0F, -1.0F);
            this.trident.render();
            if (stack.hasEffect()) GlintRenderer.render(this.trident::render);
            GlStateManager.popMatrix();
        } else if (item == Item.getItemFromBlock(PortiumBlocks.CONDUIT)) {
            RenderConduit.renderInactiveShell(0.0, 0.0, 0.0);
        } else if (com.michaelsebero.portium.init.Content120.DECORATED_POT != null && item == Item.getItemFromBlock(com.michaelsebero.portium.init.Content120.DECORATED_POT)) {
            net.minecraft.nbt.NBTTagCompound tag = stack.getSubCompound("BlockEntityTag");
            RenderDecoratedPot.draw(com.michaelsebero.portium.block.v120.DecoratedPots.load(tag), net.minecraft.util.EnumFacing.SOUTH);
        }
    }
}
