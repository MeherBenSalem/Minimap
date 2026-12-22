package io.nightbeam.remnantminimaps.api;

import io.nightbeam.remnantminimaps.client.claims.ClaimSources;
import net.minecraft.network.chat.Component;

/**
 * Lets a claims mod draw its land on the minimap and the world map. Client side only: register it from
 * client setup, and answer from what the client knows. Open Parties and Claims is supported out of the
 * box.
 *
 * <pre>{@code
 * MapClaims.register((dimension, chunkX, chunkZ) -> {
 *     Land land = ClientLands.at(dimension, chunkX, chunkZ);
 *     return land == null ? null : new MapClaims.Claim(land.id(), land.color(), land.name());
 * });
 * }</pre>
 */
@FunctionalInterface
public interface MapClaims {
    /**
     * @param key   tells claims apart: neighbouring chunks with equal keys are drawn as one piece of land
     * @param color RGB
     * @param name  shown on the world map when the cursor is over the land
     */
    record Claim(Object key, int color, Component name) {}

    /**
     * Called on the client thread, often: a chunk is asked for again about every two seconds while it is in view.
     *
     * @param dimension dimension id, for example {@code minecraft:overworld}
     * @return the claim on this chunk, or null when it is free
     */
    Claim claimAt(String dimension, int chunkX, int chunkZ);

    static void register(MapClaims source) {
        ClaimSources.register(source);
    }
}
