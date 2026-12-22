package io.nightbeam.remnantminimaps.network;

import io.nightbeam.remnantminimaps.RemnantMinimaps;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * Server to client, once after joining: the lasting id of this world (empty when it has none) and
 * whether the maps need an item here.
 *
 * @param mapItems item ids, or item tags with a leading #
 */
public record WorldInfo(String worldId, boolean minimapNeedsItem, boolean worldMapNeedsItem, List<String> mapItems)
        implements CustomPacketPayload {
    public static final Type<WorldInfo> TYPE = new Type<>(RemnantMinimaps.id("world_info"));
    private static final StreamCodec<ByteBuf, List<String>> ITEMS = ByteBufCodecs.stringUtf8(256).apply(ByteBufCodecs.list(64));
    public static final StreamCodec<ByteBuf, WorldInfo> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), WorldInfo::worldId,
            ByteBufCodecs.BOOL, WorldInfo::minimapNeedsItem,
            ByteBufCodecs.BOOL, WorldInfo::worldMapNeedsItem,
            ITEMS, WorldInfo::mapItems,
            WorldInfo::new);

    @Override
    public Type<WorldInfo> type() {
        return TYPE;
    }
}
