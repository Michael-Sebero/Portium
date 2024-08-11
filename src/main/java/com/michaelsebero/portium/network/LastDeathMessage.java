package com.michaelsebero.portium.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import javax.annotation.Nullable;

/** 1.19's {@code LastDeathLocation} in the player's login and respawn packets: where it last died, for the recovery compass. */
public class LastDeathMessage implements IMessage {

    private static volatile int clientDimension;
    @Nullable
    private static volatile BlockPos clientDeath;

    private boolean present;
    private int dimension;
    private BlockPos pos = BlockPos.ORIGIN;

    public LastDeathMessage() {}

    public LastDeathMessage(@Nullable BlockPos pos, int dimension) {
        this.present = pos != null;
        this.dimension = dimension;
        if (pos != null) this.pos = pos;
    }

    /** The client's last death in this dimension, or null. */
    @Nullable
    public static BlockPos clientDeath(int dimension) {
        BlockPos death = clientDeath;
        return death != null && clientDimension == dimension ? death : null;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.present = buf.readBoolean();
        if (this.present) {
            this.dimension = buf.readInt();
            this.pos = BlockPos.fromLong(buf.readLong());
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(this.present);
        if (this.present) {
            buf.writeInt(this.dimension);
            buf.writeLong(this.pos.toLong());
        }
    }

    public static class Handler implements IMessageHandler<LastDeathMessage, IMessage> {
        @Override
        public IMessage onMessage(LastDeathMessage message, MessageContext context) {
            net.minecraftforge.fml.common.FMLCommonHandler.instance().getWorldThread(context.netHandler).addScheduledTask(() -> {
                clientDimension = message.dimension;
                clientDeath = message.present ? message.pos : null;
            });
            return null;
        }
    }
}
