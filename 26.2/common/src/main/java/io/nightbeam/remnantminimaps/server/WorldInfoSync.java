package io.nightbeam.remnantminimaps.server;

import io.nightbeam.remnantminimaps.RemnantMinimaps;
import io.nightbeam.remnantminimaps.core.config.ServerConfig;
import io.nightbeam.remnantminimaps.core.world.WorldIds;
import io.nightbeam.remnantminimaps.network.WorldInfo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Tells each modded client which world it is in, by an id saved with the world. Clients keep their map
 * and markers under that id, so a friend's world keeps them although its address changes every time it
 * is opened. Also carries whether maps need an item here.
 */
public final class WorldInfoSync {
    /** What the loader provides. */
    public interface Hooks {
        /** True once the player's client is known to understand {@link WorldInfo}. */
        boolean hasChannel(ServerPlayer player);

        void send(ServerPlayer player, WorldInfo info);
    }

    private static final Set<UUID> SENT = new HashSet<>();
    private static Hooks hooks;
    private static WorldInfo info;

    private WorldInfoSync() {}

    public static void init(Hooks loaderHooks) {
        hooks = loaderHooks;
    }

    static void onServerStarting(MinecraftServer server) {
        SENT.clear();
        String id = "";
        try {
            id = WorldIds.readOrCreate(server.getWorldPath(LevelResource.ROOT));
        } catch (IOException e) {
            RemnantMinimaps.LOG.warn("Could not save the world's map id; players' maps go by the server address", e);
        }
        ServerConfig.MapItem item = MapTeleport.config().mapItem;
        info = new WorldInfo(id, item.required, item.required && item.worldMap, item.required ? List.copyOf(item.items) : List.of());
        if (item.required) {
            RemnantMinimaps.LOG.info("The {} need one of {}", item.worldMap ? "minimap and world map" : "minimap", item.items);
        }
    }

    static void onServerStopped() {
        SENT.clear();
        info = null;
    }

    static void onPlayerLeave(ServerPlayer player) {
        SENT.remove(player.getUUID());
    }

    /** Sent as soon as the client's channels are known, which can be a moment after it joined. */
    static void onServerTick(MinecraftServer server) {
        if (hooks == null || info == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!SENT.contains(player.getUUID()) && hooks.hasChannel(player)) {
                SENT.add(player.getUUID());
                hooks.send(player, info);
            }
        }
    }
}
