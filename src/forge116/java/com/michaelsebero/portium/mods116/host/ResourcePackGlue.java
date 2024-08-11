package com.michaelsebero.portium.mods116.host;

import net.minecraft.resources.ResourcePackList;

/**
 * 1.16's list of resource packs, which a mod adds a pack finder to (Quark's emote packs): 1.12 keeps its own repository, so the
 * mod gets a list of its own that nothing reads, and its packs are not added.
 */
public final class ResourcePackGlue {

    private static final ResourcePackList LIST = new ResourcePackList();

    /** {@code Minecraft.getInstance().getResourcePackList()}. */
    public static ResourcePackList list(Object minecraft) {
        return LIST;
    }

    private ResourcePackGlue() {}
}
