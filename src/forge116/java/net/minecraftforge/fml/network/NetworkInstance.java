package net.minecraftforge.fml.network;

import net.minecraft.util.ResourceLocation;

/**
 * Forge 1.16's registered channel instance. Portium keeps its channels in {@link NetworkRegistry} itself; this class
 * stands in for code that names the type (GeckoLib builds a channel from one it finds with {@code findTarget}, which
 * Portium never finds, so it makes its own).
 */
public class NetworkInstance {

    private final ResourceLocation channelName;

    public NetworkInstance(ResourceLocation channelName) {
        this.channelName = channelName;
    }

    public ResourceLocation getChannelName() {
        return this.channelName;
    }
}
