package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderZombie;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** What a 1.7.10 mod's zombie renderers extend: 1.12's {@code RenderZombie} made by 1.7.10's constructor (see {@link RenderManagers107}). */
@SideOnly(Side.CLIENT)
public class RenderZombie107 extends RenderZombie {

    /** 1.7.10's zombie renderer's models: the biped's, its armor's, and the zombie villager's and their armor's. */
    public net.minecraft.client.model.ModelBiped field_77071_a = new net.minecraft.client.model.ModelZombie();
    public net.minecraft.client.model.ModelBiped field_82423_g = new net.minecraft.client.model.ModelBiped(1.0F);
    public net.minecraft.client.model.ModelBiped field_82425_h = new net.minecraft.client.model.ModelBiped(0.5F);
    public net.minecraft.client.model.ModelBiped field_82437_k = new net.minecraft.client.model.ModelZombie();
    public net.minecraft.client.model.ModelBiped field_82435_l = new net.minecraft.client.model.ModelZombie(1.0F, true);
    public net.minecraft.client.model.ModelBiped field_82436_m = new net.minecraft.client.model.ModelZombieVillager();
    public net.minecraft.client.model.ModelBiped field_82433_n = new net.minecraft.client.model.ModelZombieVillager(1.0F, 0.0F, true);

    public RenderZombie107() {
        super(RenderManagers107.manager());
        RenderManagers107.made(this);
    }

    /** {@code setRenderManager(manager)}. */
    public void func_76976_a(RenderManager manager) {
        RenderManagers107.set(this, manager);
    }
}
