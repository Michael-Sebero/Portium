package com.michaelsebero.portium.mods107.api;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An icon by the name of its texture ("thaumcraft:blocks/blockTube"): its place is its sprite's in the blocks' atlas (every icon a mod registers is put
 * there, see ClientAssets107), looked up when it's asked for; before the atlas has it, the whole texture.
 */
public final class SimpleIcon107 implements IIcon {

    /** Every icon's texture, for the atlas. */
    public static final Set<String> TEXTURES = ConcurrentHashMap.newKeySet();

    private final String name;
    private final String texture;

    /** {@code name} as the mod gave it ("thaumcraft:blockTube"); {@code folder} the texture folder it's in ("blocks/"). */
    public SimpleIcon107(String name, String folder) {
        this.name = name;
        int colon = name.indexOf(':');
        this.texture = (colon < 0 ? "minecraft" : name.substring(0, colon)) + ":" + folder + name.substring(colon + 1);
        TEXTURES.add(this.texture);
    }

    /** The texture as a model names it. */
    public String texture() {
        return this.texture;
    }

    private Object sprite() {
        return net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isClient() ? Client.sprite(this.texture) : null;
    }

    /** Client-only lookups, kept apart so a server never loads the atlas classes. */
    private static final class Client {
        static Object sprite(String texture) {
            net.minecraft.client.renderer.texture.TextureMap map = net.minecraft.client.Minecraft.getMinecraft().getTextureMapBlocks();
            if (map == null) return null;
            net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = map.getAtlasSprite(texture);
            return sprite == map.getMissingSprite() ? null : sprite;
        }

        static float minU(Object s) { return ((net.minecraft.client.renderer.texture.TextureAtlasSprite) s).getMinU(); }
        static float maxU(Object s) { return ((net.minecraft.client.renderer.texture.TextureAtlasSprite) s).getMaxU(); }
        static float minV(Object s) { return ((net.minecraft.client.renderer.texture.TextureAtlasSprite) s).getMinV(); }
        static float maxV(Object s) { return ((net.minecraft.client.renderer.texture.TextureAtlasSprite) s).getMaxV(); }
        static float u(Object s, double u) { return ((net.minecraft.client.renderer.texture.TextureAtlasSprite) s).getInterpolatedU(u); }
        static float v(Object s, double v) { return ((net.minecraft.client.renderer.texture.TextureAtlasSprite) s).getInterpolatedV(v); }
        static int width(Object s) { return ((net.minecraft.client.renderer.texture.TextureAtlasSprite) s).getIconWidth(); }
        static int height(Object s) { return ((net.minecraft.client.renderer.texture.TextureAtlasSprite) s).getIconHeight(); }
    }

    @Override public int func_94211_a() { Object s = sprite(); return s == null ? 16 : Client.width(s); }
    @Override public int func_94216_b() { Object s = sprite(); return s == null ? 16 : Client.height(s); }
    @Override public float func_94209_e() { Object s = sprite(); return s == null ? 0.0F : Client.minU(s); }
    @Override public float func_94212_f() { Object s = sprite(); return s == null ? 1.0F : Client.maxU(s); }
    @Override public float func_94214_a(double u) { Object s = sprite(); return s == null ? (float) (u / 16.0D) : Client.u(s, u); }
    @Override public float func_94206_g() { Object s = sprite(); return s == null ? 0.0F : Client.minV(s); }
    @Override public float func_94210_h() { Object s = sprite(); return s == null ? 1.0F : Client.maxV(s); }
    @Override public float func_94207_b(double v) { Object s = sprite(); return s == null ? (float) (v / 16.0D) : Client.v(s, v); }
    @Override public String func_94215_i() { return this.name; }
}
