package com.michaelsebero.portium.mods107.client;

import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * The 1.7.10 mods' assets as a resource pack: their textures, sounds and language files, found in 1.12's lower case ({@code en_us.lang} for
 * {@code en_US.lang}), under what 1.12's lookups ask. Item models and block states, which 1.7.10 didn't have, are made by {@link GeneratedAssets107}.
 */
@SideOnly(Side.CLIENT)
public final class LegacyPack107 implements IResourcePack {

    private static int COUNT;
    private final Set<String> domains;
    private final BiFunction<String, String, String> paths;
    private final Function<String, InputStream> streams;

    public LegacyPack107(Set<String> domains, BiFunction<String, String, String> paths, Function<String, InputStream> streams) {
        org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").info("Resource pack of the mods: domains {}", domains);
        this.domains = domains;
        this.paths = paths;
        this.streams = streams;
    }

    @Override
    public InputStream getInputStream(ResourceLocation location) throws IOException {
        if (Boolean.getBoolean("portium.mods107.packlog") && COUNT++ < 40) org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").info("pack read {}", location);
        String real = this.paths.apply(location.getNamespace(), location.getPath());
        InputStream stream = real == null ? null : this.streams.apply(real);
        if (stream == null) {
            byte[] derived = derived(location);
            if (derived != null) return new java.io.ByteArrayInputStream(derived);
            byte[] generated = GeneratedAssets107.answer(location);
            if (generated != null) return new java.io.ByteArrayInputStream(generated);
            throw new FileNotFoundException(location.toString());
        }
        if ("sounds.json".equals(location.getPath()) && !"minecraft".equals(location.getNamespace())) return soundsInDomain(stream, location.getNamespace());
        return stream;
    }

    /**
     * A mod's {@code sounds.json}: 1.7.10 read its sound file names in the mod's own domain, 1.12 in Minecraft's
     * unless named; each unnamed one gets the mod's domain.
     */
    private static InputStream soundsInDomain(InputStream stream, String domain) throws IOException {
        com.google.gson.JsonObject events;
        try (java.io.Reader reader = new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)) {
            events = new com.google.gson.JsonParser().parse(reader).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("Unreadable sounds.json of " + domain, e);
        }
        for (java.util.Map.Entry<String, com.google.gson.JsonElement> event : events.entrySet()) {
            if (!event.getValue().isJsonObject() || !event.getValue().getAsJsonObject().has("sounds")) continue;
            com.google.gson.JsonArray sounds = event.getValue().getAsJsonObject().getAsJsonArray("sounds");
            for (int i = 0; i < sounds.size(); i++) {
                com.google.gson.JsonElement sound = sounds.get(i);
                if (sound.isJsonPrimitive() && !sound.getAsString().contains(":")) {
                    sounds.set(i, new com.google.gson.JsonPrimitive(domain + ":" + sound.getAsString()));
                } else if (sound.isJsonObject() && sound.getAsJsonObject().has("name")) {
                    com.google.gson.JsonObject entry = sound.getAsJsonObject();
                    boolean event116 = entry.has("type") && "event".equals(entry.get("type").getAsString());
                    String name = entry.get("name").getAsString();
                    if (!event116 && !name.contains(":")) entry.addProperty("name", domain + ":" + name);
                }
            }
        }
        return new java.io.ByteArrayInputStream(events.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    @Override
    public boolean resourceExists(ResourceLocation location) {
        if (Boolean.getBoolean("portium.mods107.packlog") && location.getNamespace().equals("thaumcraft"))
            org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").info("pack exists? {} real={} generated={}", location, this.paths.apply(location.getNamespace(), location.getPath()), GeneratedAssets107.has(location));
        return this.paths.apply(location.getNamespace(), location.getPath()) != null || GeneratedAssets107.has(location) || DERIVED.contains(location.toString());
    }

    /** Textures of 1.7.10's game that 1.12's lacks, made from 1.12's own (read from the game, not shipped). */
    private static final Set<String> DERIVED = java.util.Collections.singleton("minecraft:textures/gui/achievement/achievement_background.png");

    @javax.annotation.Nullable
    private static byte[] derived(ResourceLocation location) throws IOException {
        if (!DERIVED.contains(location.toString())) return null;
        // 1.7.10's achievement frame (160 by 32 at 96, 202), which mods draw their popups with: 1.12's toast frame (at 0, 0 of toasts.png).
        try (InputStream toasts = net.minecraft.client.Minecraft.class.getResourceAsStream("/assets/minecraft/textures/gui/toasts.png")) {
            if (toasts == null) return null;
            java.awt.image.BufferedImage source = javax.imageio.ImageIO.read(toasts);
            java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(256, 256, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = image.createGraphics();
            graphics.drawImage(source.getSubimage(0, 0, 160, 32), 96, 202, null);
            graphics.dispose();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(image, "png", out);
            return out.toByteArray();
        }
    }

    @Override
    public Set<String> getResourceDomains() {
        return this.domains;
    }

    @Nullable
    @Override
    public <T extends IMetadataSection> T getPackMetadata(MetadataSerializer serializer, String section) {
        return null;
    }

    @Override
    public BufferedImage getPackImage() throws IOException {
        throw new FileNotFoundException("pack.png");
    }

    @Override
    public String getPackName() {
        return "Portium: 1.7.10 mods";
    }
}
