package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.7.10's {@code RenderSnowball(item, damage)}: a thrown item drawn as a sprite of this item and damage. */
@SideOnly(Side.CLIENT)
public class RenderSnowball107 extends RenderSnowball<Entity> {

    private final int damage;

    public RenderSnowball107(Item item, int damage) {
        super(RenderManagers107.manager(), item, Minecraft.getMinecraft().getRenderItem());
        this.damage = damage;
        RenderManagers107.made(this);
    }

    /** {@code setRenderManager(manager)}. */
    public void func_76976_a(RenderManager manager) {
        RenderManagers107.set(this, manager);
    }

    @Override
    public ItemStack getStackToRender(Entity entity) {
        ItemStack stack = super.getStackToRender(entity);
        stack.setItemDamage(this.damage);
        return stack;
    }
}
