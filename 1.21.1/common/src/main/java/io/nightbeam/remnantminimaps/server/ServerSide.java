package io.nightbeam.remnantminimaps.server;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** The optional server half: what the loaders call, passed on to each part of it. */
public final class ServerSide {
    private ServerSide() {}

    public static void onServerStarting(MinecraftServer server) {
        // Reads the server settings, so it goes first.
        MapTeleport.onServerStarting(server);
        WorldInfoSync.onServerStarting(server);
    }

    public static void onServerStopped() {
        MapTeleport.onServerStopped();
        WorldInfoSync.onServerStopped();
    }

    public static void onServerTick(MinecraftServer server) {
        MapTeleport.onServerTick(server);
        WorldInfoSync.onServerTick(server);
    }

    public static void onPlayerLeave(ServerPlayer player) {
        MapTeleport.onPlayerLeave(player);
        WorldInfoSync.onPlayerLeave(player);
    }
}
