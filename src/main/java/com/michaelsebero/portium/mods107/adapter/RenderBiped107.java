package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** What a 1.7.10 mod's biped renderers extend: 1.12's {@code RenderBiped} made by 1.7.10's constructor (see {@link RenderManagers107}). */
@SideOnly(Side.CLIENT)
public class RenderBiped107 extends RenderBiped<EntityLiving> {

    /** {@code modelBipedMain}, and the armor models 1.7.10's biped renderer had. */
    public ModelBiped field_77071_a;
    public ModelBiped field_82423_g = new ModelBiped(1.0F);
    public ModelBiped field_82425_h = new ModelBiped(0.5F);

    public RenderBiped107(ModelBiped model, float shadowSize) {
        super(RenderManagers107.manager(), model, shadowSize);
        this.field_77071_a = model;
        RenderManagers107.made(this);
    }

    /** 1.7.10's {@code RenderBiped(model, shadowSize, scale)}: the scale was for its held items, which 1.12 places itself. */
    public RenderBiped107(ModelBiped model, float shadowSize, float scale) {
        this(model, shadowSize);
    }

    /** {@code setRenderManager(manager)}. */
    public void func_76976_a(RenderManager manager) {
        RenderManagers107.set(this, manager);
    }
}
