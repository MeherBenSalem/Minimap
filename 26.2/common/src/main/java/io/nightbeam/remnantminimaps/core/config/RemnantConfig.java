package io.nightbeam.remnantminimaps.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.nightbeam.remnantminimaps.core.marker.Marker;
import io.nightbeam.remnantminimaps.core.marker.MarkerGroup;
import io.nightbeam.remnantminimaps.core.style.MapStyle;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** User settings, persisted as JSON. Missing fields keep their defaults. */
public final class RemnantConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public enum Shape { CIRCLE, SQUARE }

    public enum Anchor { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    // Minimap
    public boolean minimapEnabled = true;
    public Shape minimapShape = Shape.CIRCLE;
    public Anchor minimapAnchor = Anchor.TOP_RIGHT;
    public int minimapSize = 112;
    public int minimapMargin = 10;
    /** Move a top-right minimap down below the vanilla status-effect icons. */
    public boolean minimapAvoidEffects = true;
    public boolean minimapRotate = true;
    /** GUI pixels per block. */
    public float minimapZoom = 1.0f;
    public float minimapOpacity = 1.0f;
    public boolean minimapCoordinates = true;
    public boolean minimapBiome = false;
    public boolean minimapTimeOfDay = true;
    public boolean minimapCardinals = true;
    public float iconScale = 1.0f;
    /** Draw claimed land on the minimap (needs a claims mod the map can read). */
    public boolean minimapClaims = true;

    // Radar
    public boolean radarPlayers = true;
    public boolean radarHostiles = false;
    public boolean radarPassives = false;

    // Markers
    public boolean markersOnMinimap = true;
    public boolean markersAtEdge = true;
    public boolean worldBeams = true;
    public boolean worldLabels = true;
    public int worldBeamDistance = 2048;
    public boolean deathMarkers = true;
    public int deathMarkerLimit = 3;
    public boolean bedMarker = true;
    /** Offer to add the markers other players share in chat. */
    public boolean sharedMarkerOffers = true;
    /**
     * Extra size per marker group, on top of {@link #iconScale}: lower-case {@link MarkerGroup} name
     * (graces, beacons, deaths, rest, settlements, dungeons, threats, resources, landmarks) to a
     * multiplier. Missing groups use 1.0.
     */
    public Map<String, Float> markerGroupScale = defaultGroupScales();

    // World map
    public float worldMapZoom = 0.5f;
    public boolean worldMapLabels = true;
    public boolean worldMapClouds = true;
    public boolean worldMapHints = true;
    public boolean worldMapCompass = true;
    public boolean worldMapTimeDial = true;
    public boolean worldMapGrid = false;
    /** Draw claimed land on the world map (needs a claims mod the map can read). */
    public boolean worldMapClaims = true;
    /** Show the block coordinates under the cursor at the bottom of the world map. */
    public boolean worldMapCoordinates = true;
    public boolean pixelatedZoom = true;
    public boolean animations = true;

    // Cartography style
    public MapStyle.Palette palette = MapStyle.Palette.PARCHMENT;
    public boolean contours = true;
    public int contourInterval = 8;
    public float hillshade = 1.0f;
    public boolean waterEngraving = true;
    public boolean paperGrain = true;
    public boolean inkOutlines = true;

    // Performance
    public float scanBudgetMs = 2.0f;
    public int maxLoadedRegions = 128;

    // Pre-loading (single-player): limits for /remnantmap preload
    /** Largest radius, in blocks, a pre-load may cover. */
    public int preloadMaxRadius = 1024;
    /** Saved chunks read per tick while pre-loading. */
    public int preloadChunksPerTick = 8;

    public static final float MIN_MINIMAP_ZOOM = 0.125f;
    public static final float MAX_MINIMAP_ZOOM = 6.0f;
    public static final int MIN_MINIMAP_SIZE = 64;
    public static final int MAX_MINIMAP_SIZE = 512;
    public static final float MIN_GROUP_SCALE = 0.5f;
    public static final float MAX_GROUP_SCALE = 2.5f;

    public MapStyle style() {
        return new MapStyle(palette, contours, contourInterval, hillshade, waterEngraving, paperGrain, inkOutlines);
    }

    /** The size multiplier for markers of this group (1.0 unless the player changed it). */
    public float groupScale(MarkerGroup group) {
        Float v = markerGroupScale == null ? null : markerGroupScale.get(groupKey(group));
        return v == null || v.isNaN() ? 1.0f : clamp(v, MIN_GROUP_SCALE, MAX_GROUP_SCALE);
    }

    /** The size multiplier for this marker, from its group. */
    public float markerScale(Marker marker) {
        return groupScale(marker.group());
    }

    public void setGroupScale(MarkerGroup group, float scale) {
        if (markerGroupScale == null) {
            markerGroupScale = defaultGroupScales();
        }
        markerGroupScale.put(groupKey(group), clamp(scale, MIN_GROUP_SCALE, MAX_GROUP_SCALE));
    }

    public static String groupKey(MarkerGroup group) {
        return group.name().toLowerCase(Locale.ROOT);
    }

    private static Map<String, Float> defaultGroupScales() {
        Map<String, Float> map = new LinkedHashMap<>();
        for (MarkerGroup group : MarkerGroup.values()) {
            map.put(groupKey(group), 1.0f);
        }
        return map;
    }

    public void validate() {
        if (minimapShape == null) minimapShape = Shape.CIRCLE;
        if (minimapAnchor == null) minimapAnchor = Anchor.TOP_RIGHT;
        if (palette == null) palette = MapStyle.Palette.PARCHMENT;
        minimapSize = clamp(minimapSize, MIN_MINIMAP_SIZE, MAX_MINIMAP_SIZE);
        minimapMargin = clamp(minimapMargin, 0, 64);
        minimapZoom = clamp(minimapZoom, MIN_MINIMAP_ZOOM, MAX_MINIMAP_ZOOM);
        minimapOpacity = clamp(minimapOpacity, 0.2f, 1.0f);
        iconScale = clamp(iconScale, 0.5f, 2.0f);
        // Every group in display order, keys lower-cased, values clamped; unknown keys are dropped.
        Map<String, Float> read = new LinkedHashMap<>();
        if (markerGroupScale != null) {
            for (Map.Entry<String, Float> e : markerGroupScale.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    read.put(e.getKey().toLowerCase(Locale.ROOT), e.getValue());
                }
            }
        }
        markerGroupScale = defaultGroupScales();
        for (MarkerGroup group : MarkerGroup.values()) {
            Float v = read.get(groupKey(group));
            if (v != null && !v.isNaN()) {
                markerGroupScale.put(groupKey(group), clamp(v, MIN_GROUP_SCALE, MAX_GROUP_SCALE));
            }
        }
        worldBeamDistance = clamp(worldBeamDistance, 64, 16384);
        deathMarkerLimit = clamp(deathMarkerLimit, 1, 20);
        worldMapZoom = clamp(worldMapZoom, 0.05f, 8.0f);
        contourInterval = clamp(contourInterval, 2, 64);
        hillshade = clamp(hillshade, 0.0f, 2.0f);
        scanBudgetMs = clamp(scanBudgetMs, 0.25f, 10.0f);
        maxLoadedRegions = clamp(maxLoadedRegions, 16, 1024);
        preloadMaxRadius = clamp(preloadMaxRadius, 64, 4096);
        preloadChunksPerTick = clamp(preloadChunksPerTick, 1, 32);
    }

    public static RemnantConfig load(Path file) {
        RemnantConfig config = null;
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                config = GSON.fromJson(reader, RemnantConfig.class);
            } catch (IOException | JsonParseException e) {
                config = null;
            }
        }
        if (config == null) {
            config = new RemnantConfig();
        }
        config.validate();
        return config;
    }

    public void save(Path file) throws IOException {
        validate();
        Files.createDirectories(file.getParent());
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(this, writer);
        }
    }

    /**
     * The minimap size actually drawn: the configured size, shrunk so the map and the space reserved
     * above or below it (info lines, effect icons) still fit on screen. Never below 32 GUI pixels.
     */
    public static int fittedMinimapSize(int size, int margin, int screenW, int screenH, int reservedHeight) {
        int fit = Math.min(screenW - 2 * margin, screenH - 2 * margin - reservedHeight);
        return Math.max(32, Math.min(size, fit));
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float clamp(float v, float min, float max) {
        if (Float.isNaN(v)) {
            return min;
        }
        return Math.max(min, Math.min(max, v));
    }
}
