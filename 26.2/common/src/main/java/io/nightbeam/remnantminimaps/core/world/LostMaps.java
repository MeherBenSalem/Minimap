package io.nightbeam.remnantminimaps.core.world;

import io.nightbeam.remnantminimaps.core.marker.Marker;
import io.nightbeam.remnantminimaps.core.marker.MarkerStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Finds the maps older versions left behind when a friend's world came back at another port, and adds
 * them to the current one. Only ever copies: the old folders stay as they are, and nothing the current
 * map already has is replaced.
 */
public final class LostMaps {
    /** What was added. */
    public record Result(int folders, int markers, int regions, int failed) {}

    private LostMaps() {}

    /**
     * Folders of the same host at any port, newest first, leaving out {@code current} and every folder
     * that belongs to a known world.
     *
     * @param addressFolder folder name made from the current address, for example {@code mp_192.168.1.5_51234}
     */
    public static List<Path> sameHost(Path worlds, WorldLinks links, String addressFolder, String current) throws IOException {
        String host = addressFolder.replaceFirst("_\\d{1,5}$", "");
        if (!host.startsWith(WorldLinks.MULTIPLAYER) || host.length() <= WorldLinks.MULTIPLAYER.length() || !Files.isDirectory(worlds)) {
            return List.of();
        }
        Pattern pattern = Pattern.compile(Pattern.quote(host) + "(_\\d{1,5})?");
        List<Path> out = new ArrayList<>();
        try (Stream<Path> list = Files.list(worlds)) {
            list.filter(Files::isDirectory).filter(dir -> {
                String name = dir.getFileName().toString();
                return pattern.matcher(name).matches() && !name.equals(current) && !links.isLinked(name);
            }).forEach(out::add);
        }
        out.sort(Comparator.comparingLong(LostMaps::lastChanged).reversed());
        return out;
    }

    /** Adds the markers and map regions of {@code sources} (newest first) to the folder {@code target}. */
    public static Result merge(List<Path> sources, Path target) {
        int folders = 0;
        int markers = 0;
        int regions = 0;
        int failed = 0;
        MarkerStore store = new MarkerStore(target.resolve("markers.json"));
        boolean[] unreadable = {false};
        store.onError(e -> unreadable[0] = true);
        store.load();
        if (unreadable[0]) {
            // Saving would replace a file that may still be repaired.
            return new Result(0, 0, 0, sources.size());
        }
        Set<String> seen = new HashSet<>();
        for (Marker m : store.all()) {
            seen.add(key(m));
        }
        for (Path source : sources) {
            boolean[] damaged = {false};
            MarkerStore old = new MarkerStore(source.resolve("markers.json"));
            old.onError(e -> damaged[0] = true);
            old.load();
            int before = markers + regions;
            for (Marker m : old.all()) {
                // One bed and one beacon per dimension: the current ones win over old ones.
                boolean single = m.kind() == Marker.Kind.BED || m.kind() == Marker.Kind.BEACON;
                if (single && hasKind(store, m)) {
                    continue;
                }
                if (seen.add(key(m))) {
                    store.add(m.copy());
                    markers++;
                }
            }
            try {
                regions += copyRegions(source.resolve("dim"), target.resolve("dim"));
            } catch (IOException e) {
                damaged[0] = true;
            }
            if (markers + regions > before) {
                folders++;
            }
            if (damaged[0]) {
                failed++;
            }
        }
        store.saveNow();
        return new Result(folders, markers, regions, failed);
    }

    private static boolean hasKind(MarkerStore store, Marker marker) {
        for (Marker m : store.all()) {
            if (m.kind() == marker.kind() && (marker.kind() == Marker.Kind.BED || m.dimension.equals(marker.dimension))) {
                return true;
            }
        }
        return false;
    }

    private static int copyRegions(Path from, Path to) throws IOException {
        if (!Files.isDirectory(from)) {
            return 0;
        }
        List<Path> files;
        try (Stream<Path> walk = Files.walk(from, 2)) {
            files = walk.filter(Files::isRegularFile).filter(f -> f.getFileName().toString().endsWith(".rmr")).toList();
        }
        int copied = 0;
        for (Path file : files) {
            Path dest = to.resolve(from.relativize(file).toString());
            if (!Files.exists(dest)) {
                Files.createDirectories(dest.getParent());
                Files.copy(file, dest);
                copied++;
            }
        }
        return copied;
    }

    private static long lastChanged(Path dir) {
        long newest = 0;
        for (Path p : new Path[]{dir, dir.resolve("markers.json"), dir.resolve("dim")}) {
            try {
                newest = Math.max(newest, Files.getLastModifiedTime(p).toMillis());
            } catch (IOException e) {
                // Missing: the others decide.
            }
        }
        return newest;
    }

    private static String key(Marker m) {
        return m.dimension + "|" + m.x + "|" + m.z + "|" + (m.name == null ? "" : m.name.strip().toLowerCase(Locale.ROOT));
    }
}
