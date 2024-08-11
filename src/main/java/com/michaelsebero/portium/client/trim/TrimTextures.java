package com.michaelsebero.portium.client.trim;

import com.michaelsebero.portium.Portium;
import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.item.trim.ArmorTrims;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * 1.20's paletted trim textures (PalettedPermutations), made at runtime as 1.20 makes them: each grey of a pattern's
 * texture that matches the key palette ({@code trim_palette}) takes the material palette's colour at that index. Worn
 * armour gets a texture per pattern, palette and layer; the items' overlays are atlas sprites
 * ({@code portium:trims/items/<piece>_trim_<palette>}) for Portium's trimmed item models.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class TrimTextures {

    public static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
    private static final Map<String, ResourceLocation> ARMOR = new HashMap<>();

    /** The worn texture of a trim on armour, or null. */
    @Nullable
    public static ResourceLocation armorTexture(ItemStack stack, boolean leggings) {
        String pattern = ArmorTrims.pattern(stack);
        ArmorTrims.Material material = ArmorTrims.material(stack);
        if (pattern == null || material == null || !(stack.getItem() instanceof ItemArmor)) return null;
        String palette = ArmorTrims.palette(material, ArmorTrims.armorMaterial((ItemArmor) stack.getItem()));
        String key = pattern + (leggings ? "_leggings_" : "_") + palette;
        ResourceLocation location = ARMOR.get(key);
        if (location == null) {
            location = new ResourceLocation(Tags.MOD_ID, "trims/models/armor/" + key);
            String source = "textures/trims/models/armor/" + pattern + (leggings ? "_leggings" : "") + ".png";
            Minecraft.getMinecraft().getTextureManager().loadTexture(location, new Paletted(new ResourceLocation(source), palette));
            ARMOR.put(key, location);
        }
        return location;
    }

    /** 1.20's {@code trim_type} item predicate (here {@code portium:trim_type}) on every piece of armour, for the trimmed item models. */
    public static void registerProperties() {
        net.minecraft.item.IItemPropertyGetter trimType = (stack, world, entity) -> {
            ArmorTrims.Material material = ArmorTrims.material(stack);
            return material != null && ArmorTrims.pattern(stack) != null ? material.modelIndex : 0.0F;
        };
        ResourceLocation id = new ResourceLocation(Tags.MOD_ID, "trim_type");
        for (net.minecraft.item.Item item : net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS) {
            if (item instanceof ItemArmor) item.addPropertyOverride(id, trimType);
        }
    }

    @SubscribeEvent
    public static void onStitch(TextureStitchEvent.Pre event) {
        if (!"textures".equals(event.getMap().getBasePath())) return;
        for (String piece : PIECES) {
            for (ArmorTrims.Material material : ArmorTrims.Material.values()) {
                sprite(event, piece, material.getName());
                if (material.hasDarker()) sprite(event, piece, material.getName() + "_darker");
            }
        }
    }

    private static void sprite(TextureStitchEvent.Pre event, String piece, String palette) {
        event.getMap().setTextureEntry(new PalettedSprite(Tags.MOD_ID + ":trims/items/" + piece + "_trim_" + palette,
                new ResourceLocation("textures/trims/items/" + piece + "_trim.png"), palette));
    }

    /** 1.20.1's upgrade line: "Upgrade:" and the pattern and material in the material's colour. */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        String pattern = ArmorTrims.pattern(event.getItemStack());
        ArmorTrims.Material material = ArmorTrims.material(event.getItemStack());
        if (pattern == null || material == null) return;
        String color = nearestFormatting(material.color);
        int at = Math.min(1, event.getToolTip().size());
        event.getToolTip().add(at, TextFormatting.GRAY + I18n.format("item.minecraft.smithing_template.upgrade"));
        event.getToolTip().add(at + 1, " " + color + I18n.format("trim_pattern.minecraft." + pattern));
        event.getToolTip().add(at + 2, " " + color + I18n.format("trim_material.minecraft." + material.getName()));
    }

    /** 1.12's tooltips take formatting codes only: the code closest to a material's colour. */
    private static String nearestFormatting(int rgb) {
        TextFormatting best = TextFormatting.WHITE;
        long bestDistance = Long.MAX_VALUE;
        int[] colors = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
                0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
        for (int i = 0; i < colors.length; i++) {
            int dr = (colors[i] >> 16 & 255) - (rgb >> 16 & 255), dg = (colors[i] >> 8 & 255) - (rgb >> 8 & 255), db = (colors[i] & 255) - (rgb & 255);
            long distance = (long) dr * dr + (long) dg * dg + (long) db * db;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = TextFormatting.fromColorIndex(i);
            }
        }
        return best.toString();
    }

    /** A pattern texture recoloured with a palette, ARGB. */
    static BufferedImage recolor(IResourceManager manager, ResourceLocation source, String palette) throws IOException {
        BufferedImage image = read(manager, source);
        int[] key = row(read(manager, new ResourceLocation("textures/trims/color_palettes/trim_palette.png")));
        int[] colors = row(read(manager, new ResourceLocation("textures/trims/color_palettes/" + palette + ".png")));
        Map<Integer, Integer> map = new HashMap<>();
        for (int i = 0; i < key.length && i < colors.length; i++) map.put(key[i] & 0xFFFFFF, colors[i] & 0xFFFFFF);
        BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) continue;
                Integer color = map.get(argb & 0xFFFFFF);
                out.setRGB(x, y, alpha << 24 | (color != null ? color : argb & 0xFFFFFF));
            }
        }
        return out;
    }

    private static BufferedImage read(IResourceManager manager, ResourceLocation location) throws IOException {
        try (IResource resource = manager.getResource(location); InputStream stream = resource.getInputStream()) {
            return ImageIO.read(stream);
        }
    }

    private static int[] row(BufferedImage image) {
        int[] row = new int[image.getWidth()];
        for (int x = 0; x < row.length; x++) row[x] = image.getRGB(x, 0);
        return row;
    }

    /** A worn trim texture, remade on every resource reload. */
    static class Paletted extends AbstractTexture {
        private final ResourceLocation source;
        private final String palette;

        Paletted(ResourceLocation source, String palette) {
            this.source = source;
            this.palette = palette;
        }

        @Override
        public void loadTexture(IResourceManager manager) throws IOException {
            deleteGlTexture();
            TextureUtil.uploadTextureImageAllocate(getGlTextureId(), recolor(manager, this.source, this.palette), false, false);
        }
    }

    /** A trim item overlay sprite, recoloured when the atlas is stitched. */
    static class PalettedSprite extends TextureAtlasSprite {
        private final ResourceLocation source;
        private final String palette;

        PalettedSprite(String name, ResourceLocation source, String palette) {
            super(name);
            this.source = source;
            this.palette = palette;
        }

        @Override
        public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
            return true;
        }

        @Override
        public boolean load(IResourceManager manager, ResourceLocation location, Function<ResourceLocation, TextureAtlasSprite> textureGetter) {
            try {
                BufferedImage image = recolor(manager, this.source, this.palette);
                int[] pixels = new int[image.getWidth() * image.getHeight()];
                image.getRGB(0, 0, image.getWidth(), image.getHeight(), pixels, 0, image.getWidth());
                setIconWidth(image.getWidth());
                setIconHeight(image.getHeight());
                this.framesTextureData.clear();
                int[][] frame = new int[Minecraft.getMinecraft().gameSettings.mipmapLevels + 1][];
                frame[0] = pixels;
                this.framesTextureData.add(frame);
                return false;
            } catch (IOException | RuntimeException e) {
                Portium.LOGGER.debug("Couldn't make trim sprite {}: {}", getIconName(), e.toString());
                return true;
            }
        }
    }

    private TrimTextures() {}
}
