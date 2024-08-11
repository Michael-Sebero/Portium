package com.michaelsebero.portium.client.render;

import java.util.List;

import com.michaelsebero.portium.block.sign.IDyedSign;
import com.michaelsebero.portium.block.sign.PortiumHangingSigns;
import com.michaelsebero.portium.tile.TileEntityHangingSign;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiUtilRenderComponents;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * HangingSignRenderer: the board, the plank (wall signs) and the chains (a V when attached), then up to four lines of
 * 60 pixels at 0.9 of a sign's text size, 9 apart. Both sides (1.20): the front from 1.12's lines, the back from SignSides.
 */
@SideOnly(Side.CLIENT)
public class TileEntityHangingSignRenderer extends TileEntitySpecialRenderer<TileEntityHangingSign> {

    private static final class Model extends ModelBase {
        final ModelRenderer board;
        final ModelRenderer plank;
        final ModelRenderer normalChains;
        final ModelRenderer vChains;

        Model() {
            this.textureWidth = 64;
            this.textureHeight = 32;
            this.board = new ModelRenderer(this, 0, 12);
            this.board.addBox(-7.0F, 0.0F, -1.0F, 14, 10, 2);
            this.plank = new ModelRenderer(this, 0, 0);
            this.plank.addBox(-8.0F, -6.0F, -2.0F, 16, 2, 4);
            this.normalChains = new ModelRenderer(this, 0, 0);
            this.normalChains.addChild(chain(0, -5.0F, -(float) Math.PI / 4F));
            this.normalChains.addChild(chain(6, -5.0F, (float) Math.PI / 4F));
            this.normalChains.addChild(chain(0, 5.0F, -(float) Math.PI / 4F));
            this.normalChains.addChild(chain(6, 5.0F, (float) Math.PI / 4F));
            this.vChains = new ModelRenderer(this, 14, 6);
            this.vChains.addBox(-6.0F, -6.0F, 0.0F, 12, 6, 0);
        }

        private ModelRenderer chain(int u, float x, float yaw) {
            ModelRenderer chain = new ModelRenderer(this, u, 6);
            chain.addBox(-1.5F, 0.0F, 0.0F, 3, 6, 0);
            chain.setRotationPoint(x, -6.0F, 0.0F);
            chain.rotateAngleY = yaw;
            return chain;
        }
    }

    private final Model model = new Model();

    @Override
    public void render(TileEntityHangingSign sign, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        IBlockState state = sign.getWorld() == null ? null : sign.getWorld().getBlockState(sign.getPos());
        if (state == null || !(state.getBlock() instanceof PortiumHangingSigns.Hanging)) return;
        PortiumHangingSigns.Hanging block = (PortiumHangingSigns.Hanging) state.getBlock();
        boolean ceiling = block instanceof PortiumHangingSigns.Ceiling;
        boolean attached = ceiling && sign.isAttached();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y + 0.9375, z + 0.5);
        GlStateManager.rotate(-block.yRotation(state), 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(0.0F, -0.3125F, 0.0F);
        if (destroyStage >= 0) {
            this.bindTexture(DESTROY_STAGES[destroyStage]);
            GlStateManager.matrixMode(5890);
            GlStateManager.pushMatrix();
            GlStateManager.scale(4.0F, 2.0F, 1.0F);
            GlStateManager.translate(0.0625F, 0.0625F, 0.0625F);
            GlStateManager.matrixMode(5888);
        } else {
            this.bindTexture(block.getSignTexture());
        }
        GlStateManager.enableRescaleNormal();
        GlStateManager.disableCull();
        GlStateManager.pushMatrix();
        GlStateManager.scale(1.0F, -1.0F, -1.0F);
        float scale = 0.0625F;
        this.model.board.render(scale);
        if (!ceiling) this.model.plank.render(scale);
        if (attached) this.model.vChains.render(scale);
        else this.model.normalChains.render(scale);
        GlStateManager.popMatrix();
        GlStateManager.enableCull();
        if (destroyStage < 0) {
            GlStateManager.pushMatrix();
            this.renderText(sign);
            GlStateManager.popMatrix();
            // 1.20's back text, on the board's other face.
            if (sign instanceof com.michaelsebero.portium.block.sign.SignSides.Sided) {
                com.michaelsebero.portium.block.sign.SignSides.Sided sides = (com.michaelsebero.portium.block.sign.SignSides.Sided) sign;
                GlStateManager.pushMatrix();
                GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
                float f = 0.015625F * 0.9F;
                GlStateManager.translate(0.0F, -0.32F, 0.073F);
                GlStateManager.scale(f, -f, f);
                GlStateManager.glNormal3f(0.0F, 0.0F, -f);
                GlStateManager.depthMask(false);
                com.michaelsebero.portium.client.render.SignText.draw(this.getFontRenderer(), sides.portium$getBackText(), 60, 9,
                        sides.portium$getBackColor(), sides.portium$isBackGlowing());
                GlStateManager.depthMask(true);
                GlStateManager.popMatrix();
            }
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
        if (destroyStage >= 0) {
            GlStateManager.matrixMode(5890);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(5888);
        }
    }

    private void renderText(TileEntityHangingSign sign) {
        FontRenderer font = this.getFontRenderer();
        float f = 0.015625F * 0.9F;
        GlStateManager.translate(0.0F, -0.32F, 0.073F);
        GlStateManager.scale(f, -f, f);
        GlStateManager.glNormal3f(0.0F, 0.0F, -f);
        GlStateManager.depthMask(false);
        int color = 0;
        boolean glowing = false;
        if (sign instanceof IDyedSign) {
            EnumDyeColor dye = ((IDyedSign) sign).portium$getColor();
            glowing = ((IDyedSign) sign).portium$isGlowing();
            color = glowing ? IDyedSign.glowColor(dye) : IDyedSign.renderColor(dye);
        }
        float lastX = OpenGlHelper.lastBrightnessX;
        float lastY = OpenGlHelper.lastBrightnessY;
        if (glowing) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        int lines = sign.signText.length;
        for (int j = 0; j < lines; ++j) {
            ITextComponent text = sign.signText[j];
            if (text == null) continue;
            List<ITextComponent> split = GuiUtilRenderComponents.splitText(text, 60, font, false, true);
            String s = split != null && !split.isEmpty() ? split.get(0).getFormattedText() : "";
            if (j == sign.lineBeingEdited) s = "> " + s + " <";
            font.drawString(s, -font.getStringWidth(s) / 2, j * 9 - lines * 9 / 2, color);
        }
        if (glowing) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
        GlStateManager.depthMask(true);
    }
}
