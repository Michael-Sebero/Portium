package com.michaelsebero.portium.network;

import com.michaelsebero.portium.world.v118.gen.ChunkGenerator118;
import com.michaelsebero.portium.world.v118.gen.Generation118Events;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Sent on login: whether the server's Overworld is of 1.18.2 generation (sea level 127, 1.18's heights). */
public class Generation118Message implements IMessage {

    public boolean overworld118;

    public Generation118Message() {}

    public Generation118Message(boolean overworld118) {
        this.overworld118 = overworld118;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.overworld118 = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(this.overworld118);
    }

    public static class Handler implements IMessageHandler<Generation118Message, IMessage> {

        @Override
        public IMessage onMessage(Generation118Message message, MessageContext context) {
            Generation118Events.clientOverworld118 = message.overworld118;
            return null;
        }
    }

    /** The sea level of a 1.18.2 Overworld. */
    public static final int SEA_LEVEL = 63 + ChunkGenerator118.OFFSET;
}
