package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.client.EntityRendering116;
import com.michaelsebero.portium.modern.Srg;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * What Minecraft 1.16.5's living renderer is built on, as {@link EntityRenderer116} is for the plain one: still a draw-by-1.16
 * renderer (1.16's {@code render} under a matrix stack, 1.16 models), but a 1.12 {@code RenderLivingBase} by type, which is how
 * 1.16's own layer classes (arrows, bee stingers) take it once their parameter types are renamed. The 1.12 model it holds is
 * none, and 1.12's drawing of it never runs (the 1.16 render does everything), so the type is all that is used.
 */
@SideOnly(Side.CLIENT)
public abstract class LivingRenderer116<T extends EntityLivingBase> extends RenderLivingBase<T> implements Renderer116 {

    private static final ModelBase NO_MODEL = new ModelBase() {};

    protected LivingRenderer116(RenderManager manager) {
        super(manager, NO_MODEL, 0.0F);
    }

    /** 1.16's: draws the entity with the stack (at it) into the buffers, at that light; nothing of its own here. */
    @Srg("func_225623_a_")
    public void render(T entity, float yaw, float partialTicks, Object matrixStack, Object buffers, int light) {}

    @Override
    @SuppressWarnings("unchecked")
    public void draw116(Entity entity, float yaw, float partialTicks, Object matrixStack, Object buffers, int light) {
        render((T) entity, yaw, partialTicks, matrixStack, buffers, light);
    }

    /** 1.16's {@code getRenderOffset(entity, partialTicks)}: none of its own (GeckoLib's renderers add to it). */
    @Srg("func_225627_b_")
    public net.minecraft.util.math.Vec3d getRenderOffset(Entity entity, float partialTicks) {
        return net.minecraft.util.math.Vec3d.ZERO;
    }

    /** 1.16's {@code getBlockLight(entity, pos)}: full when burning, else the block light there. */
    @Srg("func_225624_a_")
    protected int getBlockLight(Entity entity, net.minecraft.util.math.BlockPos pos) {
        return Renderer116.blockLight(entity, pos);
    }

    @Srg("func_239381_b_")
    protected int getSkyLight(Entity entity, net.minecraft.util.math.BlockPos pos) {
        return Renderer116.skyLight(entity, pos);
    }

    @Srg("func_229100_c_")
    public int getPackedLight(Entity entity, float partialTicks) {
        net.minecraft.util.math.BlockPos pos = Renderer116.lightPos(entity, partialTicks);
        return Renderer116.packedLight(getBlockLight(entity, pos), getSkyLight(entity, pos));
    }

    @Override
    public net.minecraft.util.math.Vec3d offset116(Entity entity, float partialTicks) {
        return getRenderOffset(entity, partialTicks);
    }

    @Override
    public int light116(Entity entity, float partialTicks) {
        return getPackedLight(entity, partialTicks);
    }

    /** 1.16's: whether the entity is drawn this frame, by its distance (1.12's override checks the frustum too). */
    @Srg("func_225626_a_")
    public boolean shouldRender(T entity, @Nullable ClippingHelper camera, double cameraX, double cameraY, double cameraZ) {
        return entity.isInRangeToRender3d(cameraX, cameraY, cameraZ);
    }

    @Override
    public boolean shouldRender(T entity, ICamera camera, double cameraX, double cameraY, double cameraZ) {
        if (!shouldRender(entity, (ClippingHelper) null, cameraX, cameraY, cameraZ)) return false;
        return entity.ignoreFrustumCheck || camera.isBoundingBoxInFrustum(entity.getRenderBoundingBox().grow(0.5D));
    }

    /** 1.12's drawing of the model it holds doesn't run: only 1.16's render does. */
    @Override
    public void doRender(T entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityRendering116.render(this, entity, x, y, z, yaw, partialTicks);
    }
}
