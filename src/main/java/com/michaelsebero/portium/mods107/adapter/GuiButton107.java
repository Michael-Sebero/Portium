package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What a 1.7.10 mod's buttons extend: 1.7.10 drew a button with {@code drawButton(mc, mouseX, mouseY)}, 1.12 adds the
 * partial ticks, so a mod's override (Baubles' inventory icon, its name shown only while hovered) was never called and
 * 1.12 drew a plain button with the name on it. 1.12's calls the mod's; the default is 1.12's own.
 */
@SideOnly(Side.CLIENT)
public class GuiButton107 extends GuiButton {

    private float partialTicks;

    public GuiButton107(int id, int x, int y, String text) {
        super(id, x, y, text);
    }

    public GuiButton107(int id, int x, int y, int width, int height, String text) {
        super(id, x, y, width, height, text);
    }

    /** 1.7.10's {@code drawButton(mc, mouseX, mouseY)}. */
    public void func_146112_a(Minecraft mc, int mouseX, int mouseY) {
        super.drawButton(mc, mouseX, mouseY, this.partialTicks);
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
        this.partialTicks = partialTicks;
        func_146112_a(mc, mouseX, mouseY);
    }
}
