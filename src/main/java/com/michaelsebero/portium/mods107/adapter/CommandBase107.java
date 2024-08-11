package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

/** What a 1.7.10 mod's commands extend: 1.7.10's {@code processCommand}, permission check and tab completion, which took no server. */
public abstract class CommandBase107 extends CommandBase {

    /** {@code processCommand(sender, args)}. */
    public abstract void func_71515_b(ICommandSender sender, String[] args);

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        try {
            func_71515_b(sender, args);
        } catch (RuntimeException e) {
            if (e.getCause() instanceof CommandException) throw (CommandException) e.getCause();
            throw e;
        }
    }

    /** {@code canCommandSenderUseCommand(sender)}. */
    public boolean func_71519_b(ICommandSender sender) {
        return sender.canUseCommand(getRequiredPermissionLevel(), getName());
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return func_71519_b(sender);
    }

    /** {@code addTabCompletionOptions(sender, args)}. */
    @SuppressWarnings("rawtypes")
    public List func_71516_a(ICommandSender sender, String[] args) {
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos) {
        List<String> list = func_71516_a(sender, args);
        return list == null ? Collections.emptyList() : list;
    }
}
