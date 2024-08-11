package com.michaelsebero.portium.mods107.client;

import com.michaelsebero.portium.mods107.api.IItemRenderer;
import com.michaelsebero.portium.mods107.api.IItemRenderer.ItemRenderType;
import com.michaelsebero.portium.mods107.api.IItemRenderer.ItemRendererHelper;
import com.michaelsebero.portium.mods107.shim.ClientShims107;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;
import java.util.List;

/**
 * 1.7.10 mods' item renderers ({@code IItemRenderer}: Thaumcraft's wands, thaumometer, jars, nodes) on 1.12's item
 * drawing. Each 1.7.10 item's model is wrapped: while the mod has an item renderer for the item that handles the view,
 * the model is "built in", so 1.12 hands the drawing to the item's stack renderer ({@link Bridge}), which calls the
 * mod's with 1.7.10's render type and the coordinate space 1.7.10 gave it. The view comes from the model's
 * perspective call, made just before.
 */
@SideOnly(Side.CLIENT)
public final class ItemRenderers107 {

    private ItemRenderers107() {}

    /** The view 1.12 is drawing an item in (set by the wrapped model's perspective call, on the render thread). */
    private static ItemCameraTransforms.TransformType view = ItemCameraTransforms.TransformType.GUI;

    private static ItemRenderType typeOf(ItemCameraTransforms.TransformType transform) {
        switch (transform) {
            case GUI:
                return ItemRenderType.INVENTORY;
            case FIRST_PERSON_LEFT_HAND:
            case FIRST_PERSON_RIGHT_HAND:
                return ItemRenderType.EQUIPPED_FIRST_PERSON;
            case THIRD_PERSON_LEFT_HAND:
            case THIRD_PERSON_RIGHT_HAND:
            case HEAD:
                return ItemRenderType.EQUIPPED;
            default:
                return ItemRenderType.ENTITY;
        }
    }

    /**
     * 1.7.10 drew the item of a block drawn by a rendering handler through that handler ({@code renderInventoryBlock},
     * through RenderBlocks' {@code renderBlockAsItem}): as an item renderer here.
     */
    private static final IItemRenderer BLOCK_ITEMS = new IItemRenderer() {
        @Override
        public boolean handleRenderType(ItemStack item, ItemRenderType type) {
            return true;
        }

        @Override
        public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
            return helper == ItemRendererHelper.INVENTORY_BLOCK || helper == ItemRendererHelper.ENTITY_ROTATION || helper == ItemRendererHelper.EQUIPPED_BLOCK;
        }

        @Override
        public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
            net.minecraft.block.Block block = ((net.minecraft.item.ItemBlock) item.getItem()).getBlock();
            if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) GL11.glTranslatef(0.5F, 0.5F, 0.5F);
            new com.michaelsebero.portium.mods107.api.RenderBlocks().func_147800_a(block, item.getMetadata(), 1.0F);
        }
    };

    /** Whether an item is a 1.7.10 block's whose rendering handler draws it in inventories. */
    private static boolean drawnByBlockHandler(Item item) {
        if (!(item instanceof net.minecraft.item.ItemBlock)) return false;
        net.minecraft.block.Block block = ((net.minecraft.item.ItemBlock) item).getBlock();
        if (!(block instanceof com.michaelsebero.portium.mods107.adapter.LegacyBlock107)) return false;
        int type = ((com.michaelsebero.portium.mods107.adapter.LegacyBlock107) block).func_149645_b();
        if (type == 0 || type == -1 || ClientShims107.blockHandler(type) == null) return false;
        return com.michaelsebero.portium.mods107.api.RenderBlocks.func_147739_a(type);
    }

    @Nullable
    private static IItemRenderer rendererFor(ItemStack stack, ItemRenderType type) {
        // With the 1.7.10 mods' drawing off, items show as their icons (their own renderers would draw nothing).
        if (stack == null || stack.isEmpty() || !com.michaelsebero.portium.mods107.Mods107.rendering()) return null;
        IItemRenderer renderer = ClientShims107.itemRenderer(stack.getItem());
        if (renderer == null && drawnByBlockHandler(stack.getItem())) renderer = BLOCK_ITEMS;
        try {
            return renderer != null && renderer.handleRenderType(stack, type) ? renderer : null;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** The stack renderer of every 1.7.10 item: the mod's item renderer, in 1.7.10's space for the view. */
    public static final class Bridge extends TileEntityItemStackRenderer {

        @Override
        public void renderByItem(ItemStack stack) {
            ItemRenderType type = typeOf(view);
            IItemRenderer renderer = rendererFor(stack, type);
            if (renderer == null) return;
            com.michaelsebero.portium.mods107.api.RenderBlocks blocks = new com.michaelsebero.portium.mods107.api.RenderBlocks();
            DrawGuard107.run(renderer, renderer.getClass().getName(), () -> {
                GL11.glPushMatrix();
                switch (type) {
                    case INVENTORY:
                        // 1.12's unit cube in the slot is 1.7.10's 16 pixels, y down.
                        GL11.glTranslatef(0.0F, 1.0F, 0.0F);
                        GL11.glScalef(1.0F / 16.0F, -1.0F / 16.0F, 1.0F / 16.0F);
                        if (renderer.shouldUseRenderHelper(type, stack, ItemRendererHelper.INVENTORY_BLOCK)) {
                            // 1.7.10's three-quarter view of a block in a slot.
                            GL11.glTranslatef(-2.0F, 3.0F, 0.0F);
                            GL11.glScalef(10.0F, 10.0F, 10.0F);
                            GL11.glTranslatef(1.0F, 0.5F, 1.0F);
                            GL11.glScalef(1.0F, 1.0F, -1.0F);
                            GL11.glRotatef(210.0F, 1.0F, 0.0F, 0.0F);
                            GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
                            GL11.glRotatef(-90.0F, 0.0F, 1.0F, 0.0F);
                        }
                        renderer.renderItem(type, stack, blocks);
                        break;
                    case ENTITY:
                        // 1.7.10 drew items on the ground about their middle, at Forge's sizes (renderEntityItem): half,
                        // or a quarter for a 3D block of a render type other than the plain ones.
                        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
                        float scale = 0.5F;
                        boolean is3d = renderer.shouldUseRenderHelper(type, stack, ItemRendererHelper.BLOCK_3D);
                        int renderType = 1;
                        if (stack.getItem() instanceof net.minecraft.item.ItemBlock
                                && ((net.minecraft.item.ItemBlock) stack.getItem()).getBlock() instanceof com.michaelsebero.portium.mods107.adapter.LegacyBlock107) {
                            renderType = ((com.michaelsebero.portium.mods107.adapter.LegacyBlock107) ((net.minecraft.item.ItemBlock) stack.getItem()).getBlock()).func_149645_b();
                            is3d |= com.michaelsebero.portium.mods107.api.RenderBlocks.func_147739_a(renderType);
                        }
                        if (is3d && !(renderType == 1 || renderType == 19 || renderType == 12 || renderType == 2)) scale = 0.25F;
                        GL11.glScalef(scale, scale, scale);
                        renderer.renderItem(type, stack, blocks, null);
                        break;
                    case EQUIPPED_FIRST_PERSON:
                        // 1.12 has placed the hand as 1.7.10 did (0.56, -0.52, -0.72) and moved to the cube's corner;
                        // 1.7.10 then turned the item 45 degrees and scaled it to 0.4.
                        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
                        GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
                        GL11.glScalef(0.4F, 0.4F, 0.4F);
                        equipped(renderer, type, stack, blocks);
                        break;
                    default:
                        if (view == ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND || view == ItemCameraTransforms.TransformType.THIRD_PERSON_LEFT_HAND) {
                            thirdPerson(renderer, stack, view == ItemCameraTransforms.TransformType.THIRD_PERSON_LEFT_HAND ? -1.0F : 1.0F);
                        } else {
                            GL11.glTranslatef(0.5F, 0.5F, 0.5F);
                        }
                        equipped(renderer, type, stack, blocks);
                        break;
                }
                GL11.glPopMatrix();
            });
        }
    }

    /**
     * From 1.12's held item space (LayerHeldItem: the arm, then Rx(-90) Ry(180) T(side/16, 0.125, -0.625), then the
     * cube's corner) back to the arm's, then 1.7.10's RenderPlayer item placement for the kind of item.
     */
    private static void thirdPerson(IItemRenderer renderer, ItemStack stack, float side) {
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        GL11.glTranslatef(-side / 16.0F, -0.125F, 0.625F);
        GL11.glRotatef(-180.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
        GL11.glTranslatef(-0.0625F, 0.4375F, 0.0625F);
        boolean block3d;
        try {
            block3d = renderer.shouldUseRenderHelper(ItemRenderType.EQUIPPED, stack, ItemRendererHelper.BLOCK_3D);
        } catch (RuntimeException | LinkageError e) {
            block3d = false;
        }
        if (block3d || renderer == BLOCK_ITEMS) {
            GL11.glTranslatef(0.0F, 0.1875F, -0.3125F);
            GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
            GL11.glScalef(-0.375F, -0.375F, 0.375F);
        } else if (stack.getItem().isFull3D()) {
            GL11.glTranslatef(0.0F, 0.1875F, 0.0F);
            GL11.glScalef(0.625F, -0.625F, 0.625F);
            GL11.glRotatef(-100.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
        } else {
            GL11.glTranslatef(0.25F, 0.1875F, -0.1875F);
            GL11.glScalef(0.375F, 0.375F, 0.375F);
            GL11.glRotatef(60.0F, 0.0F, 0.0F, 1.0F);
            GL11.glRotatef(-90.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(20.0F, 0.0F, 0.0F, 1.0F);
        }
    }

    /** 1.7.10 Forge's {@code renderEquippedItem}: the renderer's frame for the hand views. */
    private static void equipped(IItemRenderer renderer, ItemRenderType type, ItemStack stack, com.michaelsebero.portium.mods107.api.RenderBlocks blocks) {
        if (renderer.shouldUseRenderHelper(type, stack, ItemRendererHelper.EQUIPPED_BLOCK)) {
            // The renderer draws in a 0..1 cube.
            GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        } else {
            // As a flat item was held.
            GL11.glTranslatef(0.0F, -0.3F, 0.0F);
            GL11.glScalef(1.5F, 1.5F, 1.5F);
            GL11.glRotatef(50.0F, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(335.0F, 0.0F, 0.0F, 1.0F);
            GL11.glTranslatef(-0.9375F, -0.0625F, 0.0F);
        }
        renderer.renderItem(type, stack, blocks, Minecraft.getMinecraft().player);
    }

    /** An item's model that is drawn by its 1.7.10 item renderer where the mod has one. */
    public static final class Model implements IBakedModel {

        private final IBakedModel model;
        private final Item item;
        /** The stack being drawn (from 1.12's override pass), or null for the item's own model. */
        @Nullable private final ItemStack stack;
        private boolean builtIn;

        public Model(IBakedModel model, Item item) {
            this(model, item, null);
        }

        private Model(IBakedModel model, Item item, @Nullable ItemStack stack) {
            this.model = model;
            this.item = item;
            this.stack = stack;
        }

        @Override
        public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {
            view = type;
            ItemStack probe = this.stack != null ? this.stack : new ItemStack(this.item);
            this.builtIn = rendererFor(probe, typeOf(type)) != null;
            if (this.builtIn) return Pair.of(this, null);
            Pair<? extends IBakedModel, Matrix4f> own = this.model.handlePerspective(type);
            return own.getLeft() == this.model ? Pair.of(this, own.getRight()) : own;
        }

        @Override
        public boolean isBuiltInRenderer() {
            return this.builtIn;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
            return this.model.getQuads(state, side, rand);
        }

        @Override
        public boolean isAmbientOcclusion() {
            return this.model.isAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return this.model.isGui3d();
        }

        @Override
        public TextureAtlasSprite getParticleTexture() {
            return this.model.getParticleTexture();
        }

        @Override
        @SuppressWarnings("deprecation")
        public ItemCameraTransforms getItemCameraTransforms() {
            return this.model.getItemCameraTransforms();
        }

        @Override
        public ItemOverrideList getOverrides() {
            Model self = this;
            return new ItemOverrideList(java.util.Collections.emptyList()) {
                @Override
                public IBakedModel handleItemState(IBakedModel original, ItemStack stack, @Nullable net.minecraft.world.World world,
                                                   @Nullable net.minecraft.entity.EntityLivingBase entity) {
                    IBakedModel chosen = self.model.getOverrides().handleItemState(self.model, stack, world, entity);
                    return new Model(chosen, self.item, stack);
                }
            };
        }
    }
}
