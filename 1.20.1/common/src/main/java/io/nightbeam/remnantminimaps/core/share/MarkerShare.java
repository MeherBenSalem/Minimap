package io.nightbeam.remnantminimaps.core.share;

import io.nightbeam.remnantminimaps.core.marker.Marker;
import io.nightbeam.remnantminimaps.core.marker.MarkerIcon;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The chat line a marker is shared with, for example
 * {@code Map marker: Home base [120, 64, -340] in minecraft:overworld (home, #e9dfc6)}.
 *
 * <p>It is an ordinary message: players without the mod can still read where to go, and it works on any
 * server and in private messages. The wording is fixed (not translated), because it is what the other
 * side looks for.
 */
public final class MarkerShare {
    /** Longest message vanilla chat sends. */
    public static final int MAX_CHAT = 256;
    /** Longest name the marker editor accepts. */
    private static final int MAX_NAME = 48;
    private static final int MAX_HORIZONTAL = 30_000_000;
    private static final int MAX_VERTICAL = 4096;

    private static final String PREFIX = "Map marker: ";
    private static final Pattern LINE = Pattern.compile("Map marker: (.{0,48}?) ?\\[(-?\\d{1,8}), (?:(-?\\d{1,5}), )?(-?\\d{1,8})] "
            + "in ([a-z0-9_.-]{1,64}:[a-z0-9_./-]{1,128}) \\(([a-z]{1,16})(?:, #([0-9a-f]{6}))?\\)");

    private MarkerShare() {}

    /** The chat line for a marker, never longer than chat allows. */
    public static String encode(Marker marker) {
        StringBuilder tail = new StringBuilder("[").append(marker.x).append(", ");
        if (marker.hasY) {
            tail.append(marker.y).append(", ");
        }
        tail.append(marker.z).append("] in ").append(marker.dimension)
                .append(" (").append(marker.icon().name().toLowerCase(Locale.ROOT));
        if (marker.color >= 0 && marker.icon().tintable()) {
            tail.append(String.format(Locale.ROOT, ", #%06x", marker.color & 0xFFFFFF));
        }
        tail.append(')');
        int room = Math.min(MAX_NAME, MAX_CHAT - PREFIX.length() - tail.length() - 1);
        String name = shorten(clean(marker.name), room);
        return PREFIX + (name.isEmpty() ? "" : name + " ") + tail;
    }

    /** The marker in a chat message, as a new one of the player's own, or null when there is none. */
    public static Marker decode(String message) {
        if (message == null || !message.contains(PREFIX)) {
            return null;
        }
        Matcher m = LINE.matcher(message);
        if (!m.find()) {
            return null;
        }
        MarkerIcon icon = icon(m.group(6));
        int x = Integer.parseInt(m.group(2));
        int z = Integer.parseInt(m.group(4));
        boolean hasY = m.group(3) != null;
        int y = hasY ? Integer.parseInt(m.group(3)) : 0;
        if (Math.abs(x) > MAX_HORIZONTAL || Math.abs(z) > MAX_HORIZONTAL || Math.abs(y) > MAX_VERTICAL) {
            return null;
        }
        Marker marker = new Marker(clean(m.group(1)), icon, m.group(5), x, y, z, hasY);
        if (m.group(7) != null && icon.tintable()) {
            marker.color = Integer.parseInt(m.group(7), 16);
        }
        return marker;
    }

    /** Automatic icons (beacon, bloodstain) become a plain marker; so does one this version doesn't know. */
    private static MarkerIcon icon(String name) {
        for (MarkerIcon icon : MarkerIcon.selectable()) {
            if (icon.name().toLowerCase(Locale.ROOT).equals(name)) {
                return icon;
            }
        }
        return MarkerIcon.PIN;
    }

    /** Chat refuses the section sign and control characters (the server would disconnect the player). */
    private static String clean(String name) {
        if (name == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(name.length());
        name.codePoints().filter(c -> c != '\u00a7' && !Character.isISOControl(c)
                && Character.getType(c) != Character.SURROGATE && Character.getType(c) != Character.FORMAT)
                .forEach(out::appendCodePoint);
        return out.toString().strip().replaceAll("\\s+", " ");
    }

    private static String shorten(String name, int max) {
        if (max <= 0) {
            return "";
        }
        if (name.length() <= max) {
            return name;
        }
        int end = Character.isHighSurrogate(name.charAt(max - 1)) ? max - 1 : max;
        return name.substring(0, end).strip();
    }
}
