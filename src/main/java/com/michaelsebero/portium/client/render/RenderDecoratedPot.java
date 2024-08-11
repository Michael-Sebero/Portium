package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.block.v120.BlockDecoratedPot;
import com.michaelsebero.portium.block.v120.DecoratedPots;
import com.michaelsebero.portium.block.v120.TileEntityDecoratedPot;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * DecoratedPotRenderer: the neck, top and bottom from decorated_pot_base (32x32), then each side from its own 16x16
 * pattern (a brick's plain side, or a sherd's picture). Also draws the pot's item.
 */
@SideOnly(Side.CLIENT)
public class RenderDecoratedPot extends TileEntitySpecialRenderer<TileEntityDecoratedPot> {

    private static final ResourceLocation BASE = texture("decorated_pot_base");

    private static final class Base extends ModelBase {
        final ModelRenderer neck;
        final ModelRenderer top;
        final ModelRenderer bottom;

        Base() {
            this.textureWidth = 32;
            this.textureHeight = 32;
            this.neck = new ModelRenderer(this, 0, 0);
            this.neck.addBox(4.0F, 17.0F, 4.0F, 8, 3, 8, -0.1F);
            this.neck.setTextureOffset(0, 5);
            this.neck.addBox(5.0F, 20.0F, 5.0F, 6, 1, 6, 0.2F);
            this.neck.setRotationPoint(0.0F, 37.0F, 16.0F);
            this.neck.rotateAngleX = (float) Math.PI;
            this.top = new ModelRenderer(this, -14, 13);
            this.top.addBox(0.0F, 0.0F, 0.0F, 14, 0, 14);
            this.top.setRotationPoint(1.0F, 16.0F, 1.0F);
            this.bottom = new ModelRenderer(this, -14, 13);
            this.bottom.addBox(0.0F, 0.0F, 0.0F, 14, 0, 14);
            this.bottom.setRotationPoint(1.0F, 0.0F, 1.0F);
        }
    }

    private static final class Sides extends ModelBase {
        final ModelRenderer back;
        final ModelRenderer left;
        final ModelRenderer right;
        final ModelRenderer front;

        Sides() {
            this.textureWidth = 16;
            this.textureHeight = 16;
            this.back = side(15.0F, 16.0F, 1.0F, 0.0F, 0.0F, (float) Math.PI);
            this.left = side(1.0F, 16.0F, 1.0F, 0.0F, -(float) Math.PI / 2F, (float) Math.PI);
            this.right = side(15.0F, 16.0F, 15.0F, 0.0F, (float) Math.PI / 2F, (float) Math.PI);
            this.front = side(1.0F, 16.0F, 15.0F, (float) Math.PI, 0.0F, 0.0F);
        }

        private ModelRenderer side(float x, float y, float z, float pitch, float yaw, float roll) {
            ModelRenderer side = new ModelRenderer(this, 1, 0);
            side.addBox(0.0F, 0.0F, 0.0F, 14, 16, 0);
            side.setRotationPoint(x, y, z);
            side.rotateAngleX = pitch;
            side.rotateAngleY = yaw;
            side.rotateAngleZ = roll;
            return side;
        }
    }

    private static final Base BASE_MODEL = new Base();
    private static final Sides SIDES = new Sides();

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(Tags.MOD_ID, "textures/entity/decorated_pot/" + name + ".png");
    }

    @Override
    public void render(TileEntityDecoratedPot pot, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        EnumFacing facing = EnumFacing.NORTH;
        if (pot.getWorld() != null) {
            IBlockState state = pot.getWorld().getBlockState(pot.getPos());
            if (state.getBlock() instanceof BlockDecoratedPot) facing = state.getValue(BlockDecoratedPot.FACING);
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        draw(pot.faces(), facing);
        GlStateManager.popMatrix();
    }

    /** The pot in block space (0..1), turned to face {@code facing}. */
    public static void draw(Item[] faces, EnumFacing facing) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.pushMatrix();
        GlStateManager.enableRescaleNormal();
        GlStateManager.translate(0.5F, 0.0F, 0.5F);
        GlStateManager.rotate(180.0F - facing.getHorizontalAngle(), 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(-0.5F, 0.0F, -0.5F);
        GlStateManager.disableCull();
        float scale = 0.0625F;
        mc.getTextureManager().bindTexture(BASE);
        BASE_MODEL.neck.render(scale);
        BASE_MODEL.top.render(scale);
        BASE_MODEL.bottom.render(scale);
        ModelRenderer[] sides = {SIDES.back, SIDES.left, SIDES.right, SIDES.front};
        GlStateManager.enableCull();
        for (int i = 0; i < 4; i++) {
            mc.getTextureManager().bindTexture(texture(DecoratedPots.pattern(faces[i])));
            sides[i].render(scale);
        }
        GlStateManager.popMatrix();
    }
}
