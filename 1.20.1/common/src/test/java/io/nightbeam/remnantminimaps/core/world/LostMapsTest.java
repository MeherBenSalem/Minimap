package io.nightbeam.remnantminimaps.core.world;

import io.nightbeam.remnantminimaps.core.marker.Marker;
import io.nightbeam.remnantminimaps.core.marker.MarkerIcon;
import io.nightbeam.remnantminimaps.core.marker.MarkerStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class LostMapsTest {
    private static final String WORLD = "0f8fad5b-d9cb-469f-a165-70867728950e";

    @TempDir
    Path dir;

    private Path folder(String name, long time, String region, Marker... markers) throws IOException {
        Path world = dir.resolve(name);
        Path dim = world.resolve("dim").resolve("minecraft_overworld");
        Files.createDirectories(dim);
        Files.writeString(dim.resolve(region), name);
        MarkerStore store = new MarkerStore(world.resolve("markers.json"));
        for (Marker m : markers) {
            store.add(m);
        }
        store.saveNow();
        for (Path p : new Path[]{world.resolve("markers.json"), world.resolve("dim"), world}) {
            if (Files.exists(p)) {
                Files.setLastModifiedTime(p, FileTime.fromMillis(time));
            }
        }
        return world;
    }

    private static Marker marker(String name, int x) {
        return new Marker(name, MarkerIcon.HOME, "minecraft:overworld", x, 64, 0, true);
    }

    @Test
    void findsOtherPortsOfTheSameHostOnly() throws IOException {
        folder("mp_192.168.1.5_50001", 1_000, "r.0.0.rmr");
        folder("mp_192.168.1.5_50002", 2_000, "r.0.0.rmr");
        folder("mp_192.168.1.50_50003", 3_000, "r.0.0.rmr");
        folder("mp_192.168.1.5_60000", 4_000, "r.0.0.rmr");
        WorldLinks links = new WorldLinks(dir, e -> fail(e));
        links.folder(WORLD, "mp_192.168.1.5_60000");
        List<Path> found = LostMaps.sameHost(dir, links, "mp_192.168.1.5_61111", "mp_" + WORLD);
        assertEquals(List.of("mp_192.168.1.5_50002", "mp_192.168.1.5_50001"),
                found.stream().map(p -> p.getFileName().toString()).toList());
        assertTrue(LostMaps.sameHost(dir, links, "unknown", "unknown").isEmpty());
    }

    @Test
    void mergeAddsWithoutReplacingAndLeavesTheSourcesAlone() throws IOException {
        Path target = folder("mp_" + WORLD, 9_000, "r.0.0.rmr", marker("Base", 1));
        Marker bed = marker("Bed", 5);
        bed.kind = Marker.Kind.BED;
        Marker olderBed = marker("Bed", 6);
        olderBed.kind = Marker.Kind.BED;
        Path newer = folder("mp_192.168.1.5_50002", 2_000, "r.1.0.rmr", marker("base", 1), marker("Mine", 2), bed);
        Path older = folder("mp_192.168.1.5_50001", 1_000, "r.0.0.rmr", marker("Mine", 2), marker("Farm", 3), olderBed);
        LostMaps.Result result = LostMaps.merge(List.of(newer, older), target);
        assertEquals(new LostMaps.Result(2, 3, 1, 0), result);
        MarkerStore merged = new MarkerStore(target.resolve("markers.json"));
        merged.load();
        assertEquals(List.of("Base", "Mine", "Bed", "Farm"), merged.all().stream().map(m -> m.name).toList());
        Path dim = target.resolve("dim").resolve("minecraft_overworld");
        assertEquals("mp_" + WORLD, Files.readString(dim.resolve("r.0.0.rmr")), "the current map is not replaced");
        assertTrue(Files.exists(dim.resolve("r.1.0.rmr")));
        assertTrue(Files.exists(older.resolve("markers.json")));
        assertEquals(new LostMaps.Result(0, 0, 0, 0), LostMaps.merge(List.of(newer, older), target), "running it twice adds nothing");
    }

    @Test
    void damagedCurrentMarkersAreNotOverwritten() throws IOException {
        Path target = folder("mp_" + WORLD, 9_000, "r.0.0.rmr");
        Files.writeString(target.resolve("markers.json"), "{ damaged");
        Path old = folder("mp_192.168.1.5_50001", 1_000, "r.1.0.rmr", marker("Farm", 3));
        assertEquals(new LostMaps.Result(0, 0, 0, 1), LostMaps.merge(List.of(old), target));
        assertEquals("{ damaged", Files.readString(target.resolve("markers.json")));
    }
}
