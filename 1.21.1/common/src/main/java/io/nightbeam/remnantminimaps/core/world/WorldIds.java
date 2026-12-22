package io.nightbeam.remnantminimaps.core.world;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The lasting id of a world, kept in the world's own folder. An address can change between two visits
 * (a LAN world gets a new port every time it is opened, tunnels get a new name), this id does not.
 */
public final class WorldIds {
    /** Relative to the world folder. */
    public static final String FILE = "remnantminimaps/world-id.txt";

    private static final Pattern UUID_TEXT = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private WorldIds() {}

    /** True for a plain lower-case UUID. Ids come from the network and end up in file names. */
    public static boolean isValid(String id) {
        return id != null && UUID_TEXT.matcher(id).matches();
    }

    /** Reads the world's id, creating it the first time (or when the file is damaged). */
    public static String readOrCreate(Path worldFolder) throws IOException {
        Path file = worldFolder.resolve(FILE);
        if (Files.isRegularFile(file)) {
            String id = new String(Files.readAllBytes(file), StandardCharsets.UTF_8).trim();
            if (isValid(id)) {
                return id;
            }
        }
        String id = UUID.randomUUID().toString();
        Files.createDirectories(file.getParent());
        Files.writeString(file, id + "\n", StandardCharsets.UTF_8);
        return id;
    }
}
