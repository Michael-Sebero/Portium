package com.michaelsebero.portium.mods107.shim;

import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * A 1.7.10 mod's packet handlers. 1.7.10 ran them on the network thread, and mods' client handlers made particles and
 * changed what the renderer draws right there (Thaumcraft's effect packets); in 1.12 that thread mustn't touch the
 * client's world or renderer. Client handlers run on the game's thread instead (a reply they return is dropped:
 * client handlers of 1.7.10 mods answer nothing). Server handlers stay where 1.7.10 had them.
 */
public final class NetworkShims107 {

    private NetworkShims107() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerMessage(SimpleNetworkWrapper network, Class handlerClass, Class messageClass, int id, Side side) {
        IMessageHandler handler;
        try {
            java.lang.reflect.Constructor<?> constructor = handlerClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            handler = (IMessageHandler) constructor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Can't make the packet handler " + handlerClass.getName(), e);
        }
        registerMessage(network, handler, messageClass, id, side);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerMessage(SimpleNetworkWrapper network, IMessageHandler handler, Class messageClass, int id, Side side) {
        network.registerMessage(side == Side.CLIENT ? new OnGameThread(handler) : handler, messageClass, id, side);
    }

    /** A client handler run on the game's thread. */
    private static final class OnGameThread implements IMessageHandler<IMessage, IMessage> {

        private final IMessageHandler<IMessage, IMessage> handler;

        OnGameThread(IMessageHandler<IMessage, IMessage> handler) {
            this.handler = handler;
        }

        @Override
        public IMessage onMessage(IMessage message, MessageContext context) {
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(() -> {
                try {
                    this.handler.onMessage(message, context);
                } catch (RuntimeException | LinkageError e) {
                    org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").error("A 1.7.10 mod's packet {} failed on the client", message.getClass().getName(), e);
                }
            });
            return null;
        }
    }
}
