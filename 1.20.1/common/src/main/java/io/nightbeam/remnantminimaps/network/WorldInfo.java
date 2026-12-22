package io.nightbeam.remnantminimaps.network;

import io.nightbeam.remnantminimaps.RemnantMinimaps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client, once after joining: the lasting id of this world (empty when it has none) and
 * whether the maps need an item here.
 *
 * @param mapItems item ids, or item tags with a leading #
 */
public record WorldInfo(String worldId, boolean minimapNeedsItem, boolean worldMapNeedsItem, List<String> mapItems) {
    /** Fabric channel; on Forge, the id of a channel of its own, so older versions are told apart. */
    public static final ResourceLocation ID = RemnantMinimaps.id("world_info");
    private static final int MAX_ITEMS = 64;

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(worldId, 64);
        buf.writeBoolean(minimapNeedsItem);
        buf.writeBoolean(worldMapNeedsItem);
        int count = Math.min(MAX_ITEMS, mapItems.size());
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeUtf(mapItems.get(i), 256);
        }
    }

    public static WorldInfo decode(FriendlyByteBuf buf) {
        String worldId = buf.readUtf(64);
        boolean minimap = buf.readBoolean();
        boolean worldMap = buf.readBoolean();
        int count = Math.min(MAX_ITEMS, buf.readVarInt());
        List<String> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            items.add(buf.readUtf(256));
        }
        return new WorldInfo(worldId, minimap, worldMap, List.copyOf(items));
    }
}
