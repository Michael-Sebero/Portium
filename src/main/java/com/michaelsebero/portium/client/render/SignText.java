package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.block.sign.IDyedSign;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiUtilRenderComponents;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/** A sign side's lines (1.20's back text), in its dye's colour, glowing (1.17) with an outline if it glows. */
@SideOnly(Side.CLIENT)
public final class SignText {

    /**
     * Draws four lines centred, {@code lineHeight} apart and centred on the origin, each cut to {@code width}.
     * The matrix is the one 1.12 draws the front's text in.
     */
    public static void draw(FontRenderer font, ITextComponent[] lines, int width, int lineHeight, EnumDyeColor dye, boolean glowing) {
        int color = glowing ? IDyedSign.glowColor(dye) : IDyedSign.renderColor(dye);
        int outline = IDyedSign.glowOutline(dye);
        float lastX = OpenGlHelper.lastBrightnessX;
        float lastY = OpenGlHelper.lastBrightnessY;
        if (glowing) {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
            GlStateManager.disableLighting();
        }
        for (int j = 0; j < lines.length; j++) {
            ITextComponent text = lines[j];
            if (text == null) continue;
            List<ITextComponent> split = GuiUtilRenderComponents.splitText(text, width, font, false, true);
            String s = split != null && !split.isEmpty() ? split.get(0).getFormattedText() : "";
            if (s.isEmpty()) continue;
            int x = -font.getStringWidth(s) / 2;
            int y = j * lineHeight - lines.length * lineHeight / 2;
            if (glowing) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (dx != 0 || dy != 0) font.drawString(s, x + dx, y + dy, outline);
                    }
                }
            }
            font.drawString(s, x, y, color);
        }
        if (glowing) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
    }

    private SignText() {}
}
