package com.michaelsebero.portium.modern.mc.resources;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.data.IMetadataSectionSerializer;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/** A resource's {@code .mcmeta} section, read by any serializer (client side: metadata is what textures carry). */
final class ResourceMetadata {

    private ResourceMetadata() {}

    @Nullable
    static Object read(ResourceLocation location, Object serializer) {
        IMetadataSectionSerializer<?> reader = (IMetadataSectionSerializer<?>) serializer;
        ResourceLocation meta = new ResourceLocation(location.getNamespace(), location.getPath() + ".mcmeta");
        try (net.minecraft.client.resources.IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(meta);
             InputStream in = resource.getInputStream(); Reader text = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject root = new JsonParser().parse(text).getAsJsonObject();
            JsonElement section = root.get(reader.getSectionName());
            return section == null ? null : reader.deserialize(section, null, null);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
