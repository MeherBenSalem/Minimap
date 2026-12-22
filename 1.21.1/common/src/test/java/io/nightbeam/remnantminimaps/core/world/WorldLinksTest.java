package io.nightbeam.remnantminimaps.core.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class WorldLinksTest {
    private static final String WORLD = "0f8fad5b-d9cb-469f-a165-70867728950e";
    private static final String OTHER = "7c9e6679-7425-40de-944b-e07fc1f90ae7";

    @TempDir
    Path dir;

    private WorldLinks links() {
        return new WorldLinks(dir, e -> fail(e));
    }

    @Test
    void sameWorldAtAnotherPortKeepsItsFolder() {
        String first = links().folder(WORLD, "mp_192.168.1.5_51234");
        String second = links().folder(WORLD, "mp_192.168.1.5_60001");
        assertEquals("mp_" + WORLD, first);
        assertEquals(first, second);
    }

    @Test
    void mapMadeBeforeTheServerHadAnIdIsKept() throws IOException {
        Files.createDirectories(dir.resolve("mp_play.example.com"));
        assertEquals("mp_play.example.com", links().folder(WORLD, "mp_play.example.com"));
        assertEquals("mp_play.example.com", links().folder(WORLD, "mp_other.example.com"), "still after the address changed");
    }

    @Test
    void anotherWorldAtTheSameAddressGetsItsOwnFolder() throws IOException {
        Files.createDirectories(dir.resolve("mp_play.example.com"));
        links().folder(WORLD, "mp_play.example.com");
        assertEquals("mp_" + OTHER, links().folder(OTHER, "mp_play.example.com"));
    }

    @Test
    void withoutAnIdTheAddressDecides() {
        assertEquals("mp_play.example.com", links().folder(null, "mp_play.example.com"));
        assertEquals("mp_play.example.com", links().folder("", "mp_play.example.com"));
        assertEquals("mp_play.example.com", links().folder("../../saves", "mp_play.example.com"));
        assertFalse(Files.exists(dir.resolve(WorldLinks.FILE)));
    }

    @Test
    void sharedUnknownFolderIsNeverAdopted() throws IOException {
        Files.createDirectories(dir.resolve("unknown"));
        assertEquals("mp_" + WORLD, links().folder(WORLD, "unknown"));
    }

    @Test
    void damagedLinkEntriesAreIgnored() throws IOException {
        Files.writeString(dir.resolve(WorldLinks.FILE), "{\"version\":1,\"links\":{\"" + WORLD + "\":\"../../saves\",\"x\":\"mp_a\"}}");
        assertEquals("mp_" + WORLD, links().folder(WORLD, "mp_a"));
    }

    @Test
    void worldIdIsCreatedOnceAndRepairedWhenDamaged() throws IOException {
        String id = WorldIds.readOrCreate(dir);
        assertTrue(WorldIds.isValid(id));
        assertEquals(id, WorldIds.readOrCreate(dir));
        Files.writeString(dir.resolve(WorldIds.FILE), "not an id");
        String repaired = WorldIds.readOrCreate(dir);
        assertTrue(WorldIds.isValid(repaired));
        assertNotEquals(id, repaired);
        assertFalse(WorldIds.isValid(UUID.randomUUID() + "/.."));
    }
}
