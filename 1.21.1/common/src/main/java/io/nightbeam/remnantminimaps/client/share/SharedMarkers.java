package io.nightbeam.remnantminimaps.client.share;

import io.nightbeam.remnantminimaps.client.RemnantClient;
import io.nightbeam.remnantminimaps.client.command.RemnantCommands;
import io.nightbeam.remnantminimaps.core.marker.Marker;
import io.nightbeam.remnantminimaps.core.marker.MarkerStore;
import io.nightbeam.remnantminimaps.core.share.MarkerShare;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Queue;

/**
 * Sharing markers through chat. Sharing opens the chat with the marker written out, so the player sees
 * what goes out and can turn it into a private message first. When such a line arrives, the player gets
 * an offer to add it; nothing is added without a click.
 */
public final class SharedMarkers {
    private static final int MAX_OFFERS = 32;
    private static final long REPEAT_MILLIS = 10_000;

    private record Offer(Marker marker, long time) {}

    private static final Map<Integer, Offer> OFFERS = new LinkedHashMap<>();
    private static final Queue<Marker> INCOMING = new ArrayDeque<>();
    private static int lastId;
    private static boolean announcing;

    private SharedMarkers() {}

    /** Opens the chat with this marker written out. */
    public static void share(Marker marker) {
        Minecraft.getInstance().setScreen(new ChatScreen(MarkerShare.encode(marker)));
    }

    /** Called for every chat line the client receives, before it is shown. Client thread. */
    public static void onChat(Component message) {
        if (announcing || RemnantClient.config() == null || !RemnantClient.config().sharedMarkerOffers) {
            return;
        }
        Marker marker = MarkerShare.decode(message.getString());
        if (marker != null && INCOMING.size() < MAX_OFFERS) {
            // Offered on the next tick, so it appears below the message itself.
            INCOMING.add(marker);
        }
    }

    public static void tick() {
        Marker marker;
        while ((marker = INCOMING.poll()) != null) {
            offer(marker);
        }
    }

    public static void reset() {
        INCOMING.clear();
        OFFERS.clear();
    }

    private static void offer(Marker marker) {
        // The sender sees the line too, and already has the marker.
        if (RemnantClient.session() == null || known(RemnantClient.session().markers, marker)) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Offer old : OFFERS.values()) {
            if (now - old.time() < REPEAT_MILLIS && samePlace(old.marker(), marker)) {
                return;
            }
        }
        int id = ++lastId;
        OFFERS.put(id, new Offer(marker, now));
        if (OFFERS.size() > MAX_OFFERS) {
            Iterator<Integer> oldest = OFFERS.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
        String command = "/" + RemnantCommands.ROOT + " " + RemnantCommands.ACCEPT + " " + id;
        Component button = Component.translatable("remnantminimaps.share.add").withStyle(style -> style
                .withColor(0xF2DFA0)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("remnantminimaps.share.add.desc"))));
        announcing = true;
        try {
            RemnantCommands.reply(Component.translatable("remnantminimaps.share.offer", button, name(marker), where(marker)));
        } finally {
            announcing = false;
        }
    }

    /** Adds an offered marker. Returns what to tell the player. */
    public static Component accept(int id) {
        Offer offer = OFFERS.get(id);
        if (offer == null || RemnantClient.session() == null) {
            return Component.translatable("remnantminimaps.share.expired");
        }
        MarkerStore markers = RemnantClient.session().markers;
        if (known(markers, offer.marker())) {
            return Component.translatable("remnantminimaps.share.known", name(offer.marker()));
        }
        Marker marker = offer.marker().copy();
        marker.name = name(marker).getString();
        markers.add(marker);
        return Component.translatable("remnantminimaps.share.added", name(marker));
    }

    private static boolean known(MarkerStore markers, Marker marker) {
        for (Marker m : markers.all()) {
            if (samePlace(m, marker)) {
                return true;
            }
        }
        return false;
    }

    private static boolean samePlace(Marker a, Marker b) {
        return a.x == b.x && a.z == b.z && a.dimension.equals(b.dimension);
    }

    private static Component name(Marker marker) {
        return marker.name.isEmpty() ? Component.translatable(marker.icon().translationKey()) : Component.literal(marker.name);
    }

    private static String where(Marker marker) {
        String position = marker.hasY ? marker.x + ", " + marker.y + ", " + marker.z : marker.x + ", " + marker.z;
        return marker.dimension.equals(RemnantClient.currentDimension()) ? position : position + ", " + marker.dimension;
    }
}
