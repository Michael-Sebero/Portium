package com.michaelsebero.portium.mods116.host;

import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.ContainerType;

/** 1.16's container methods asked of any container (1.12's class here), which a 1.16 mod's answers itself. */
public final class ContainerGlue {

    /** {@code container.getType()}: a 1.16 mod's menu type; 1.12's own containers have none. */
    public static ContainerType<?> getType(Container container) {
        return (ContainerType<?>) com.michaelsebero.portium.mods116.shim.ContainerShims116.type(container);
    }

    private ContainerGlue() {}

    /** 1.16's {@code container.trackInt(holder)}: kept by Container116 (synced as a 1.12 window property), the holder returned typed. */
    public static net.minecraft.util.IntReferenceHolder trackInt(Container container, net.minecraft.util.IntReferenceHolder holder) {
        try {
            if (track == null) track = Class.forName("com.michaelsebero.portium.mods116.adapter.Container116").getMethod("trackInt", Object.class, Object.class);
            track.invoke(null, container, holder);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Couldn't track a menu's number", e);
        }
        return holder;
    }

    /** Container116.trackInt (main code, which this glue, compiled against 1.16, can't name: it extends 1.12's container). */
    private static java.lang.reflect.Method track;
}
