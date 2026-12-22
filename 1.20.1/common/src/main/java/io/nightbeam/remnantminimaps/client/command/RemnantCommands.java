package io.nightbeam.remnantminimaps.client.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import io.nightbeam.remnantminimaps.client.RemnantClient;
import io.nightbeam.remnantminimaps.client.preload.MapPreloader;
import io.nightbeam.remnantminimaps.client.share.SharedMarkers;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Client-side commands. Each loader registers them on its own client command dispatcher, so the
 * tree is built generically for any command source type.
 *
 * <pre>
 * /remnantmap preload &lt;radius&gt;   fill in the map around you from the save (radius in blocks)
 * /remnantmap preload status     show progress
 * /remnantmap preload cancel     stop
 * /remnantmap recover            add maps older versions lost when a friend's world changed its port
 * /remnantmap accept &lt;number&gt;    add a marker shared in chat (what clicking the offer runs)
 * </pre>
 */
public final class RemnantCommands {
    public static final String ROOT = "remnantmap";
    public static final String ACCEPT = "accept";
    /** The command accepts radii up to this; the configured limit applies on top. */
    public static final int MAX_RADIUS_ARGUMENT = 4096;

    private RemnantCommands() {}

    public static <S> void register(CommandDispatcher<S> dispatcher) {
        dispatcher.register(LiteralArgumentBuilder.<S>literal(ROOT)
                .then(LiteralArgumentBuilder.<S>literal("preload")
                        .executes(context -> reply(MapPreloader.status()))
                        .then(RequiredArgumentBuilder.<S, Integer>argument("radius", IntegerArgumentType.integer(16, MAX_RADIUS_ARGUMENT))
                                .executes(context -> reply(MapPreloader.start(IntegerArgumentType.getInteger(context, "radius")))))
                        .then(LiteralArgumentBuilder.<S>literal("status")
                                .executes(context -> reply(MapPreloader.status())))
                        .then(LiteralArgumentBuilder.<S>literal("cancel")
                                .executes(context -> reply(MapPreloader.cancel()))))
                .then(LiteralArgumentBuilder.<S>literal("recover")
                        .executes(context -> reply(RemnantClient.recoverMaps(false)))
                        .then(LiteralArgumentBuilder.<S>literal("confirm")
                                .executes(context -> reply(RemnantClient.recoverMaps(true)))))
                .then(LiteralArgumentBuilder.<S>literal(ACCEPT)
                        .then(RequiredArgumentBuilder.<S, Integer>argument("number", IntegerArgumentType.integer(1))
                                .executes(context -> reply(SharedMarkers.accept(IntegerArgumentType.getInteger(context, "number")))))));
    }

    /** Shows a line in the player's own chat. */
    public static int reply(Component message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(message, false);
        }
        return 1;
    }
}
