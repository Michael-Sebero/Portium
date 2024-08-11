package com.michaelsebero.portium.mods107.api;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A 1.12 sprite as a 1.7.10 icon: what 1.7.10 code draws a vanilla block with (its model's texture). */
@SideOnly(Side.CLIENT)
public final class SpriteIcon107 implements IIcon {

    private final TextureAtlasSprite sprite;

    public SpriteIcon107(TextureAtlasSprite sprite) {
        this.sprite = sprite;
    }

    @Override
    public int func_94211_a() {
        return this.sprite.getIconWidth();
    }

    @Override
    public int func_94216_b() {
        return this.sprite.getIconHeight();
    }

    @Override
    public float func_94209_e() {
        return this.sprite.getMinU();
    }

    @Override
    public float func_94212_f() {
        return this.sprite.getMaxU();
    }

    @Override
    public float func_94214_a(double u) {
        return this.sprite.getInterpolatedU(u);
    }

    @Override
    public float func_94206_g() {
        return this.sprite.getMinV();
    }

    @Override
    public float func_94210_h() {
        return this.sprite.getMaxV();
    }

    @Override
    public float func_94207_b(double v) {
        return this.sprite.getInterpolatedV(v);
    }

    @Override
    public String func_94215_i() {
        return this.sprite.getIconName();
    }
}
