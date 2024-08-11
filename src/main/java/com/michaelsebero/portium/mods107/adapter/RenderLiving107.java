package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** What a 1.7.10 mod's mob renderers extend: 1.12's {@code RenderLiving} made by 1.7.10's constructor (see {@link RenderManagers107}). */
@SideOnly(Side.CLIENT)
public class RenderLiving107 extends RenderLiving<EntityLiving> {

    public RenderLiving107(ModelBase model, float shadowSize) {
        super(RenderManagers107.manager(), model, shadowSize);
        RenderManagers107.made(this);
        addLayer(new LegacyPasses());
    }

    /** The model of 1.7.10's extra render passes, set by {@code setRenderPassModel}. */
    private ModelBase passModel;

    /** Set when the mod's render passes or equipped items threw: they are skipped from then on. */
    private boolean passesOff;

    /**
     * 1.7.10's drawing after the model, in the model's own space as 1.12's layers are: the render passes
     * ({@code shouldRenderPass}, which may draw by itself and asks for the pass model: a golem's core and upgrades) and
     * {@code renderEquippedItems} (what a golem carries).
     */
    private final class LegacyPasses implements net.minecraft.client.renderer.entity.layers.LayerRenderer<EntityLiving> {
        @Override
        public void doRenderLayer(EntityLiving entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
                float headPitch, float scale) {
            if (RenderLiving107.this.passesOff) return;
            try {
                for (int pass = 0; pass < 4; pass++) {
                    int answer = func_77032_a(entity, pass, partialTicks);
                    if (answer > 0 && RenderLiving107.this.passModel != null) {
                        RenderLiving107.this.passModel.setLivingAnimations(entity, limbSwing, limbSwingAmount, partialTicks);
                        RenderLiving107.this.passModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
                    }
                }
                func_77029_c(entity, partialTicks);
            } catch (RuntimeException | LinkageError e) {
                // The mob still draws; only these extras stop, for this renderer, once reported.
                RenderLiving107.this.passesOff = true;
                org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").error("1.7.10 render passes of {} failed; switched off for this session",
                        RenderLiving107.this.getClass().getName(), e);
            } finally {
                net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }

    /** {@code shouldRenderPass(entity, pass, partialTicks)}: above 0 draws the pass model; none by default. */
    protected int func_77032_a(net.minecraft.entity.EntityLivingBase entity, int pass, float partialTicks) {
        return -1;
    }

    /** {@code bindEntityTexture(entity)}. */
    @SuppressWarnings("unchecked")
    public void func_110777_b(net.minecraft.entity.Entity entity) {
        net.minecraft.util.ResourceLocation texture = func_110775_a107(entity);
        if (texture != null) bindTexture(texture);
    }

    private net.minecraft.util.ResourceLocation func_110775_a107(net.minecraft.entity.Entity entity) {
        try {
            java.lang.reflect.Method method = net.minecraft.client.renderer.entity.Render.class.getDeclaredMethod(com.michaelsebero.portium.mods107.shim.WorldShims107.srgOrMethod(
                    net.minecraft.client.renderer.entity.Render.class, "func_110775_a", "getEntityTexture"), net.minecraft.entity.Entity.class);
            method.setAccessible(true);
            return (net.minecraft.util.ResourceLocation) method.invoke(this, entity);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** {@code setRenderManager(manager)}. */
    public void func_76976_a(RenderManager manager) {
        RenderManagers107.set(this, manager);
    }

    /** {@code setRenderPassModel(model)}: the model 1.7.10's render passes draw (see {@link LegacyPasses}). */
    public void func_77042_a(ModelBase model) {
        this.passModel = model;
    }

    /** {@code renderEquippedItems(entity, partialTicks)}: what the mob holds or carries, drawn by {@link LegacyPasses}. */
    protected void func_77029_c(net.minecraft.entity.EntityLivingBase entity, float partialTicks) {}

    /** {@code passSpecialRender(entity, x, y, z)}: the name tag, drawn by 1.12. */
    protected void func_77033_b(net.minecraft.entity.EntityLivingBase entity, double x, double y, double z) {}

    /** {@code preRenderCallback(entity, partialTicks)}, for the mod's override by 1.7.10's type. */
    @Override
    protected void preRenderCallback(EntityLiving entity, float partialTicks) {}

    /** Without a texture of its own, the blocks' (a mod's renderer overrides this under 1.7.10's name, whose erasure is the bridge of this). */
    @Override
    protected net.minecraft.util.ResourceLocation getEntityTexture(EntityLiving entity) {
        return net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE;
    }
}
