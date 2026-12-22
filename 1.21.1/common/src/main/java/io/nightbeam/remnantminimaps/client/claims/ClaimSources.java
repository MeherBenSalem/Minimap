package io.nightbeam.remnantminimaps.client.claims;

import io.nightbeam.remnantminimaps.RemnantMinimaps;
import io.nightbeam.remnantminimaps.api.MapClaims;
import io.nightbeam.remnantminimaps.platform.Services;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** The claims mods the map can ask. */
public final class ClaimSources {
    private static final List<MapClaims> SOURCES = new CopyOnWriteArrayList<>();
    private static boolean builtInAdded;

    private ClaimSources() {}

    public static void register(MapClaims source) {
        SOURCES.add(source);
    }

    static boolean any() {
        if (!builtInAdded) {
            builtInAdded = true;
            if (Services.PLATFORM.isModLoaded(OpenPartiesClaims.MOD_ID)) {
                try {
                    SOURCES.add(new OpenPartiesClaims());
                } catch (ReflectiveOperationException | LinkageError e) {
                    RemnantMinimaps.LOG.warn("This version of Open Parties and Claims is not supported; its claims are not drawn", e);
                }
            }
        }
        return !SOURCES.isEmpty();
    }

    /** The first answer wins. A source that fails is dropped, so it can't break the map every frame. */
    static MapClaims.Claim at(String dimension, int chunkX, int chunkZ) {
        for (MapClaims source : SOURCES) {
            try {
                MapClaims.Claim claim = source.claimAt(dimension, chunkX, chunkZ);
                if (claim != null) {
                    return claim;
                }
            } catch (RuntimeException | LinkageError e) {
                RemnantMinimaps.LOG.warn("Reading land claims failed; they are no longer drawn ({})", source.getClass().getName(), e);
                SOURCES.remove(source);
            }
        }
        return null;
    }
}
