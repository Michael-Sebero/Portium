package net.minecraftforge.fml.server;

import com.michaelsebero.portium.mods116.Mods116;
import net.minecraft.server.MinecraftServer;

/** Portium's replacement for Forge 1.13's: the running server is Forge 1.12's, which drives the server's stages. */
public class ServerLifecycleHooks {

    public static MinecraftServer getCurrentServer() {
        // 1.16's is set as the server is about to start, its player list already made; a 1.12 dedicated server exists
        // from before mods load (Supplementaries' config load then synced configs to a server's players it hadn't yet).
        MinecraftServer server = Mods116.currentServer();
        return server != null && server.func_184103_al() != null ? server : null;
    }

    /** Forge 1.12 handles exits itself. */
    public static void handleExit(int status) {
        System.exit(status);
    }
}
