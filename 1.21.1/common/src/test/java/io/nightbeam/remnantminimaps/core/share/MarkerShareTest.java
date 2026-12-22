package io.nightbeam.remnantminimaps.core.share;

import io.nightbeam.remnantminimaps.core.marker.Marker;
import io.nightbeam.remnantminimaps.core.marker.MarkerIcon;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkerShareTest {
    private static Marker marker(String name) {
        return new Marker(name, MarkerIcon.HOME, "minecraft:overworld", 120, 64, -340, true);
    }

    @Test
    void readableAndRoundTrips() {
        Marker m = marker("Home base");
        m.color = 0xE0705A;
        String line = MarkerShare.encode(m);
        assertEquals("Map marker: Home base [120, 64, -340] in minecraft:overworld (home, #e0705a)", line);
        Marker read = MarkerShare.decode("<FIDA> " + line);
        assertNotNull(read);
        assertEquals("Home base", read.name);
        assertEquals(MarkerIcon.HOME, read.icon);
        assertEquals(0xE0705A, read.color);
        assertEquals("minecraft:overworld", read.dimension);
        assertEquals(120, read.x);
        assertEquals(64, read.y);
        assertEquals(-340, read.z);
        assertTrue(read.hasY);
        assertFalse(m.id.equals(read.id), "a marker of the player's own");
    }

    @Test
    void beaconsAndBloodstainsBecomePlainMarkers() {
        Marker beacon = new Marker("Beacon", MarkerIcon.BEACON, "minecraft:the_nether", -8, 0, 9, false);
        beacon.kind = Marker.Kind.BEACON;
        Marker read = MarkerShare.decode(MarkerShare.encode(beacon));
        assertNotNull(read);
        assertEquals(MarkerIcon.PIN, read.icon);
        assertEquals(Marker.Kind.USER, read.kind());
        assertFalse(read.hasY);
        assertEquals(-8, read.x);
        assertEquals(9, read.z);
    }

    @Test
    void namesThatChatWouldRefuseAreCleaned() {
        String line = MarkerShare.encode(marker(" \u00a7cRed\n\u0007 base "));
        assertTrue(line.startsWith("Map marker: cRed base ["), line);
        assertFalse(line.contains("\u00a7"));
    }

    @Test
    void bracketsAndEmptyNamesSurvive() {
        Marker read = MarkerShare.decode(MarkerShare.encode(marker("Base [2, 3] (old)")));
        assertNotNull(read);
        assertEquals("Base [2, 3] (old)", read.name);
        assertEquals(120, read.x);
        Marker empty = MarkerShare.decode(MarkerShare.encode(marker("")));
        assertNotNull(empty);
        assertEquals("", empty.name);
    }

    @Test
    void neverLongerThanChatAllows() {
        Marker m = marker("n".repeat(48));
        m.dimension = "some_long_mod_name:" + "d".repeat(120);
        m.x = -29_999_999;
        m.z = -29_999_999;
        m.color = 0x123456;
        String line = MarkerShare.encode(m);
        assertTrue(line.length() <= MarkerShare.MAX_CHAT, line);
        assertNotNull(MarkerShare.decode(line));
    }

    @Test
    void otherChatIsIgnored() {
        assertNull(MarkerShare.decode(null));
        assertNull(MarkerShare.decode("<Steve> hello [1, 2, 3]"));
        assertNull(MarkerShare.decode("<Steve> Map marker: come to my base"));
        assertNull(MarkerShare.decode("Map marker: far [99999999, 64, 0] in minecraft:overworld (home)"));
    }
}
