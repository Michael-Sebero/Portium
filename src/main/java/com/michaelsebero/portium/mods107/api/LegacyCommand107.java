package com.michaelsebero.portium.mods107.api;

import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

/** 1.7.10's {@code ICommand} (no server passed), which a mod's command implements directly (Witchery's chant): 1.12's from it. */
public interface LegacyCommand107 extends ICommand {

    void func_71515_b(ICommandSender sender, String[] args);

    boolean func_71519_b(ICommandSender sender);

    List<?> func_71516_a(ICommandSender sender, String[] args);

    @Override
    default void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        func_71515_b(sender, args);
    }

    @Override
    default boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return func_71519_b(sender);
    }

    @Override
    @SuppressWarnings("unchecked")
    default List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos) {
        List<?> list = func_71516_a(sender, args);
        return list == null ? Collections.emptyList() : (List<String>) list;
    }
}
