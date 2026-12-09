package io.nightbeam.remnantminimaps.core.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemnantConfigMinimapTest {
    @TempDir
    Path dir;

    @Test
    void defaults() {
        RemnantConfig config = new RemnantConfig();
        assertEquals(112, config.minimapSize);
        assertTrue(config.minimapAvoidEffects);
    }

    @Test
    void sizeAllowsBigMapsAndIsClamped() throws IOException {
        Path file = dir.resolve("remnantminimaps.json");
        Files.writeString(file, "{\"minimapSize\": 480, \"minimapAvoidEffects\": false}", StandardCharsets.UTF_8);
        RemnantConfig config = RemnantConfig.load(file);
        assertEquals(480, config.minimapSize);
        assertEquals(false, config.minimapAvoidEffects);

        Files.writeString(file, "{\"minimapSize\": 5000}", StandardCharsets.UTF_8);
        assertEquals(RemnantConfig.MAX_MINIMAP_SIZE, RemnantConfig.load(file).minimapSize);
        Files.writeString(file, "{\"minimapSize\": 1}", StandardCharsets.UTF_8);
        assertEquals(RemnantConfig.MIN_MINIMAP_SIZE, RemnantConfig.load(file).minimapSize);
    }

    @Test
    void olderConfigFilesKeepAvoidingEffects() throws IOException {
        Path file = dir.resolve("remnantminimaps.json");
        Files.writeString(file, "{\"minimapSize\": 200}", StandardCharsets.UTF_8);
        assertTrue(RemnantConfig.load(file).minimapAvoidEffects);
    }

    @Test
    void fittedSizeShrinksToTheScreen() {
        assertEquals(200, RemnantConfig.fittedMinimapSize(200, 10, 640, 360, 30));
        // 360 high, 2 x 10 margin, 30 reserved: 310 is the most that fits.
        assertEquals(310, RemnantConfig.fittedMinimapSize(512, 10, 640, 360, 30));
        assertEquals(32, RemnantConfig.fittedMinimapSize(512, 10, 40, 40, 30));
    }
}
