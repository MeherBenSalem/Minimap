package io.nightbeam.remnantminimaps.client.claims;

import io.nightbeam.remnantminimaps.api.MapClaims;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Claims of Open Parties and Claims, from its public client API (the server decides which claims a
 * client gets to know). Through reflection, so the mod is not needed to build or run this one.
 */
final class OpenPartiesClaims implements MapClaims {
    static final String MOD_ID = "openpartiesandclaims";
    private static final long NAME_MILLIS = 2_000;
    private static final int[] PLACEHOLDERS = {0x6FA8DC, 0xE0705A, 0x9FD68A, 0xC9A7FF, 0xE8C35E, 0x76C7B7, 0xE59AC0, 0xE9A15E};

    private record Key(UUID owner, int part) {}

    private record Named(Claim claim, long until) {}

    private final Method api;
    private final Method claimsManager;
    private final Method claimAt;
    private final Method hasPlayerInfo;
    private final Method playerInfo;
    private final Method owner;
    private final Method part;
    private final Method color;
    private final Method partColor;
    private final Method claimsName;
    private final Method partName;
    private final Method username;
    private final Map<Key, Named> named = new HashMap<>();
    private String dimensionText;
    private ResourceLocation dimension;

    OpenPartiesClaims() throws ReflectiveOperationException {
        Class<?> apiClass = Class.forName("xaero.pac.client.api.OpenPACClientAPI");
        Class<?> manager = Class.forName("xaero.pac.common.claims.api.IClaimsManagerAPI");
        Class<?> claim = Class.forName("xaero.pac.common.claims.player.api.IPlayerChunkClaimAPI");
        Class<?> info = Class.forName("xaero.pac.common.claims.player.api.IPlayerClaimInfoAPI");
        api = apiClass.getMethod("get");
        claimsManager = apiClass.getMethod("getClaimsManager");
        claimAt = manager.getMethod("get", ResourceLocation.class, int.class, int.class);
        hasPlayerInfo = manager.getMethod("hasPlayerInfo", UUID.class);
        playerInfo = manager.getMethod("getPlayerInfo", UUID.class);
        owner = claim.getMethod("getPlayerId");
        part = claim.getMethod("getSubConfigIndex");
        color = info.getMethod("getClaimsColor");
        partColor = info.getMethod("getClaimsColor", int.class);
        claimsName = info.getMethod("getClaimsName");
        partName = info.getMethod("getClaimsName", int.class);
        username = info.getMethod("getPlayerUsername");
    }

    @Override
    public Claim claimAt(String dimensionId, int chunkX, int chunkZ) {
        if (!dimensionId.equals(dimensionText)) {
            dimensionText = dimensionId;
            dimension = ResourceLocation.tryParse(dimensionId);
        }
        if (dimension == null) {
            return null;
        }
        try {
            Object manager = claimsManager.invoke(api.invoke(null));
            Object claim = claimAt.invoke(manager, dimension, chunkX, chunkZ);
            if (claim == null) {
                return null;
            }
            Key key = new Key((UUID) owner.invoke(claim), (Integer) part.invoke(claim));
            long now = System.currentTimeMillis();
            Named known = named.get(key);
            if (known == null || now > known.until()) {
                known = new Named(describe(manager, key), now + NAME_MILLIS);
                named.put(key, known);
            }
            return known.claim();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private Claim describe(Object manager, Key key) throws ReflectiveOperationException {
        int rgb = 0;
        String name = "";
        String player = "";
        if (Boolean.TRUE.equals(hasPlayerInfo.invoke(manager, key.owner()))) {
            Object info = playerInfo.invoke(manager, key.owner());
            Integer ownColor = (Integer) partColor.invoke(info, key.part());
            rgb = (ownColor != null ? ownColor : (Integer) color.invoke(info)) & 0xFFFFFF;
            name = text(partName.invoke(info, key.part()));
            if (name.isEmpty()) {
                name = text(claimsName.invoke(info));
            }
            player = text(username.invoke(info));
        }
        if (rgb == 0) {
            // Not synced yet: a steady color of its own until it is.
            rgb = PLACEHOLDERS[Math.floorMod(key.owner().hashCode(), PLACEHOLDERS.length)];
        }
        Component label;
        if (name.isEmpty()) {
            label = player.isEmpty() ? Component.translatable("remnantminimaps.claims.unknown") : Component.literal(player);
        } else {
            label = Component.literal(player.isEmpty() ? name : name + " (" + player + ")");
        }
        return new Claim(key, rgb, label);
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString().strip();
    }
}
