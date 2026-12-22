package io.nightbeam.remnantminimaps.client;

import io.nightbeam.remnantminimaps.core.world.WorldIds;
import io.nightbeam.remnantminimaps.network.WorldInfo;
import net.minecraft.client.Minecraft;

/** What the server told about the world this client is in. All on the client thread except {@link #reset}. */
public final class WorldInfoClient {
    /**
     * How long opening the map of a multiplayer world waits for the server's word. Servers with the mod
     * answer within a moment; on others the map simply appears this much later.
     */
    private static final int WAIT_TICKS = 40;

    private static volatile WorldInfo info;
    private static volatile boolean changed;
    private static volatile int waited;

    private WorldInfoClient() {}

    public static void onInfo(WorldInfo value) {
        info = value;
        changed = true;
    }

    /** Called when leaving a world. */
    public static void reset() {
        info = null;
        changed = false;
        waited = 0;
    }

    /** The world's id, or null when the server has none (or does not have the mod). */
    public static String worldId() {
        WorldInfo i = info;
        return i != null && WorldIds.isValid(i.worldId()) ? i.worldId() : null;
    }

    public static WorldInfo info() {
        return info;
    }

    /** Called every tick until the map opens: true when it is known which world this is, or time is up. */
    static boolean ready(Minecraft mc) {
        return info != null || mc.getSingleplayerServer() != null || ++waited > WAIT_TICKS;
    }

    /** True once after each message from the server. */
    static boolean takeChanged() {
        boolean c = changed;
        changed = false;
        return c;
    }
}
