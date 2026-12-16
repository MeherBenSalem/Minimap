package io.nightbeam.remnantminimaps.core.config;

import io.nightbeam.remnantminimaps.core.marker.Marker;
import io.nightbeam.remnantminimaps.core.marker.MarkerGroup;
import io.nightbeam.remnantminimaps.core.marker.MarkerIcon;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemnantConfigMapIconsTest {
    @TempDir
    Path dir;

    @Test
    void defaultsChangeNothing() {
        RemnantConfig config = new RemnantConfig();
        assertTrue(config.worldMapCoordinates);
        for (MarkerGroup group : MarkerGroup.values()) {
            assertEquals(1.0f, config.groupScale(group));
            assertTrue(config.markerGroupScale.containsKey(RemnantConfig.groupKey(group)));
        }
    }

    @Test
    void olderConfigFilesGetDefaults() throws IOException {
        Path file = dir.resolve("remnantminimaps.json");
        Files.writeString(file, "{\"iconScale\": 1.5}", StandardCharsets.UTF_8);
        RemnantConfig config = RemnantConfig.load(file);
        assertTrue(config.worldMapCoordinates);
        assertEquals(1.0f, config.groupScale(MarkerGroup.GRACES));
        assertEquals(MarkerGroup.values().length, config.markerGroupScale.size());
    }

    @Test
    void groupScalesAreReadClampedAndCleaned() throws IOException {
        Path file = dir.resolve("remnantminimaps.json");
        Files.writeString(file, "{\"worldMapCoordinates\": false, \"markerGroupScale\": "
                + "{\"graces\": 2.0, \"THREATS\": 9, \"deaths\": 0.1, \"nonsense\": 2}}", StandardCharsets.UTF_8);
        RemnantConfig config = RemnantConfig.load(file);
        assertFalse(config.worldMapCoordinates);
        assertEquals(2.0f, config.groupScale(MarkerGroup.GRACES));
        assertEquals(RemnantConfig.MAX_GROUP_SCALE, config.groupScale(MarkerGroup.THREATS));
        assertEquals(RemnantConfig.MIN_GROUP_SCALE, config.groupScale(MarkerGroup.DEATHS));
        assertEquals(1.0f, config.groupScale(MarkerGroup.LANDMARKS));
        assertFalse(config.markerGroupScale.containsKey("nonsense"));
        assertEquals(MarkerGroup.values().length, config.markerGroupScale.size());
    }

    @Test
    void markerScaleFollowsItsGroupAndSurvivesSaving() throws IOException {
        RemnantConfig config = new RemnantConfig();
        config.setGroupScale(MarkerGroup.DUNGEONS, 1.75f);
        Marker cave = new Marker("Cave", MarkerIcon.CAVE, "minecraft:overworld", 0, 64, 0, true);
        Marker pin = new Marker("Pin", MarkerIcon.PIN, "minecraft:overworld", 0, 64, 0, true);
        assertEquals(1.75f, config.markerScale(cave));
        assertEquals(1.0f, config.markerScale(pin));

        Path file = dir.resolve("remnantminimaps.json");
        config.save(file);
        assertEquals(1.75f, RemnantConfig.load(file).groupScale(MarkerGroup.DUNGEONS));
    }
}
