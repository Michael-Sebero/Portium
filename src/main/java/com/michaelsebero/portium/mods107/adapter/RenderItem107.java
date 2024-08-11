package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 1.7.10's {@code RenderItem}, which was both an entity renderer for dropped items and the helper mods draw stacks with in GUIs. 1.12's is only
 * the second; this is a {@code Render} that does both, by 1.12's.
 */
@SideOnly(Side.CLIENT)
public class RenderItem107 extends Render<Entity> {

    /** {@code zLevel}. */
    public float field_77023_b;
    /** {@code renderWithColor}. */
    public boolean field_77024_a = true;
    /** {@code renderInFrame}. */
    public static boolean field_82407_g;

    private RenderEntityItem entityRender;

    public RenderItem107() {
        super(Minecraft.getMinecraft().getRenderManager());
    }

    private net.minecraft.client.renderer.RenderItem items() {
        return Minecraft.getMinecraft().getRenderItem();
    }

    /** {@code setRenderManager(manager)}. */
    public void func_76976_a(RenderManager manager) {
        this.entityRender = null;
    }

    /** {@code doRender(item, x, y, z, yaw, partialTicks)}. */
    public void func_76986_a(EntityItem item, double x, double y, double z, float yaw, float partialTicks) {
        if (this.entityRender == null) this.entityRender = new RenderEntityItem(Minecraft.getMinecraft().getRenderManager(), items());
        this.entityRender.doRender(item, x, y, z, yaw, partialTicks);
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof EntityItem) func_76986_a((EntityItem) entity, x, y, z, yaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }

    /** {@code renderIcon(x, y, icon, width, height)}: an icon of 1.7.10's atlas, which isn't drawn here. */
    public void func_94149_a(int x, int y, com.michaelsebero.portium.mods107.api.IIcon icon, int width, int height) {}

    /** {@code renderItemIntoGUI(font, textures, stack, x, y)}. */
    public void func_77015_a(FontRenderer font, TextureManager textures, ItemStack stack, int x, int y) {
        items().zLevel = this.field_77023_b;
        items().renderItemIntoGUI(stack, x, y);
    }

    /** {@code renderItemAndEffectIntoGUI(font, textures, stack, x, y)}. */
    public void func_82406_b(FontRenderer font, TextureManager textures, ItemStack stack, int x, int y) {
        items().zLevel = this.field_77023_b;
        items().renderItemAndEffectIntoGUI(stack, x, y);
    }

    /** {@code renderItemOverlayIntoGUI(font, textures, stack, x, y)}. */
    public void func_77021_b(FontRenderer font, TextureManager textures, ItemStack stack, int x, int y) {
        items().zLevel = this.field_77023_b;
        items().renderItemOverlayIntoGUI(font, stack, x, y, null);
    }
}
