package com.michaelsebero.portium.mods107.api;

/** 1.7.10's {@code IconFlipped}: an icon drawn mirrored. */
public class IconFlipped implements IIcon {

    private final IIcon icon;
    private final boolean flipU;
    private final boolean flipV;

    public IconFlipped(IIcon icon, boolean flipU, boolean flipV) {
        this.icon = icon;
        this.flipU = flipU;
        this.flipV = flipV;
    }

    @Override public int func_94211_a() { return this.icon.func_94211_a(); }
    @Override public int func_94216_b() { return this.icon.func_94216_b(); }
    @Override public float func_94209_e() { return this.flipU ? this.icon.func_94212_f() : this.icon.func_94209_e(); }
    @Override public float func_94212_f() { return this.flipU ? this.icon.func_94209_e() : this.icon.func_94212_f(); }
    @Override public float func_94214_a(double u) { return this.icon.func_94214_a(this.flipU ? 16.0D - u : u); }
    @Override public float func_94206_g() { return this.flipV ? this.icon.func_94210_h() : this.icon.func_94206_g(); }
    @Override public float func_94210_h() { return this.flipV ? this.icon.func_94206_g() : this.icon.func_94210_h(); }
    @Override public float func_94207_b(double v) { return this.icon.func_94207_b(this.flipV ? 16.0D - v : v); }
    @Override public String func_94215_i() { return this.icon.func_94215_i(); }

    /** The texture of the icon flipped (a model can't flip it; it's the same picture). */
    public IIcon portium$icon() {
        return this.icon;
    }
}
