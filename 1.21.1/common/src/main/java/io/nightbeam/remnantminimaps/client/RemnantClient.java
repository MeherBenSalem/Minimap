package io.nightbeam.remnantminimaps.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.nightbeam.remnantminimaps.RemnantMinimaps;
import io.nightbeam.remnantminimaps.client.claims.ClaimLayer;
import io.nightbeam.remnantminimaps.client.preload.MapPreloader;
import io.nightbeam.remnantminimaps.client.render.MinimapHud;
import io.nightbeam.remnantminimaps.client.render.WorldBeacons;
import io.nightbeam.remnantminimaps.client.render.gfx.Clip;
import io.nightbeam.remnantminimaps.client.scan.ChunkScanner;
import io.nightbeam.remnantminimaps.client.scan.ScanScheduler;
import io.nightbeam.remnantminimaps.client.screen.MarkerEditScreen;
import io.nightbeam.remnantminimaps.client.screen.SettingsScreen;
import io.nightbeam.remnantminimaps.client.screen.WorldMapScreen;
import io.nightbeam.remnantminimaps.client.session.DimensionMap;
import io.nightbeam.remnantminimaps.client.session.MapSession;
import io.nightbeam.remnantminimaps.client.share.SharedMarkers;
import io.nightbeam.remnantminimaps.core.config.RemnantConfig;
import io.nightbeam.remnantminimaps.core.marker.Marker;
import io.nightbeam.remnantminimaps.core.marker.MarkerIcon;
import io.nightbeam.remnantminimaps.core.world.LostMaps;
import io.nightbeam.remnantminimaps.platform.Services;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Client-side entry point shared by both loaders: lifecycle, ticking, input and settings. */
public final class RemnantClient {
    private static RemnantConfig config;
    private static Path configFile;
    private static Path dataRoot;
    private static MapSession session;
    private static final ScanScheduler SCANNER = new ScanScheduler();
    private static boolean minimapHidden;
    private static float zoomTarget = 1.0f;
    private static float zoomCurrent = 1.0f;
    private static long lastFrameNanos;
    private static boolean wasDead;
    private static boolean wasSleeping;
    private static String lastDimension;

    private RemnantClient() {}

    public static void init() {
        configFile = Services.PLATFORM.getConfigDir().resolve(RemnantMinimaps.MOD_ID + ".json");
        dataRoot = Services.PLATFORM.getGameDir().resolve(RemnantMinimaps.MOD_ID);
        config = RemnantConfig.load(configFile);
        zoomTarget = config.minimapZoom;
        zoomCurrent = zoomTarget;
        RemnantMinimaps.LOG.info("{} ready on {}", RemnantMinimaps.MOD_NAME, Services.PLATFORM.getPlatformName());
    }

    public static RemnantConfig config() {
        return config;
    }

    public static void saveConfig() {
        try {
            config.save(configFile);
        } catch (IOException e) {
            RemnantMinimaps.LOG.warn("Could not save settings", e);
        }
        if (session != null && session.current() != null) {
            session.current().setStyle(config.style(), config.maxLoadedRegions);
        }
        zoomTarget = config.minimapZoom;
    }

    public static MapSession session() {
        return session;
    }

    public static DimensionMap currentMap() {
        return session == null ? null : session.current();
    }

    public static String currentDimension() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? null : MapSession.dimensionId(mc.level.dimension());
    }

    // ------------------------------------------------------------------ lifecycle

    public static void onClientTick(Minecraft mc) {
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) {
            if (session != null && level == null) {
                closeSession();
            }
            return;
        }
        if (session != null && WorldInfoClient.takeChanged()
                && !session.worldId.equals(MapSession.worldId(mc, dataRoot, WorldInfoClient.worldId()))) {
            // The server's word came late, or a proxy moved the player to another world.
            closeSession();
        }
        if (session == null) {
            if (!WorldInfoClient.ready(mc)) {
                return;
            }
            WorldInfoClient.takeChanged();
            session = MapSession.open(mc, dataRoot, WorldInfoClient.worldId());
            SCANNER.reset();
            RemnantMinimaps.LOG.info("Opened map for {}", session.worldId);
        }
        String dimension = MapSession.dimensionId(level.dimension());
        DimensionMap map = session.dimension(dimension, config);
        if (!dimension.equals(lastDimension)) {
            lastDimension = dimension;
            SCANNER.reset();
        }

        MapItemGate.tick(player);
        SharedMarkers.tick();
        handleKeys(mc);
        trackLifeEvents(player, dimension);

        int sliceY = level.dimensionType().hasCeiling() ? Mth.floor(player.getY()) + 1 : ChunkScanner.SURFACE;
        long budget = (long) (config.scanBudgetMs * 1_000_000L);
        SCANNER.tick(level, map, player.chunkPosition().x, player.chunkPosition().z, sliceY,
                mc.options.getEffectiveRenderDistance(), budget);
        map.tick(budget, player.getX(), player.getZ());
        MapPreloader.tick(mc);
        session.saveMarkers();
    }

    public static void onChunkLoaded(ClientLevel level, LevelChunk chunk) {
        Minecraft mc = Minecraft.getInstance();
        if (session != null && level == mc.level) {
            SCANNER.onChunkLoaded(chunk);
        }
    }

    public static void onDisconnect() {
        MapTeleportClient.reset();
        WorldInfoClient.reset();
        // Some loaders report the disconnect from the network thread; closing frees GPU textures.
        Minecraft mc = Minecraft.getInstance();
        if (mc.isSameThread()) {
            closeSession();
        } else {
            mc.execute(RemnantClient::closeSession);
        }
    }

    private static void closeSession() {
        MapPreloader.stop();
        if (session != null) {
            RemnantMinimaps.LOG.info("Saving map for {}", session.worldId);
            session.close();
            session = null;
        }
        SCANNER.reset();
        SharedMarkers.reset();
        ClaimLayer.reset();
        lastDimension = null;
        wasDead = false;
        wasSleeping = false;
    }

    private static void trackLifeEvents(LocalPlayer player, String dimension) {
        boolean dead = player.isDeadOrDying();
        if (dead && !wasDead && config.deathMarkers) {
            BlockPos pos = player.blockPosition();
            session.markers.addDeath(dimension, pos.getX(), pos.getY(), pos.getZ(),
                    Component.translatable("remnantminimaps.marker.death").getString(), config.deathMarkerLimit);
        }
        wasDead = dead;

        boolean sleeping = player.isSleeping();
        if (sleeping && !wasSleeping && config.bedMarker) {
            player.getSleepingPos().ifPresent(bed -> session.markers.setBed(dimension, bed.getX(), bed.getY(), bed.getZ(),
                    Component.translatable("remnantminimaps.marker.bed").getString()));
        }
        wasSleeping = sleeping;
    }

    // ------------------------------------------------------------------ input

    private static void handleKeys(Minecraft mc) {
        while (Keys.OPEN_MAP.consumeClick()) {
            openWorldMap(mc);
        }
        while (Keys.TOGGLE_MINIMAP.consumeClick()) {
            minimapHidden = !minimapHidden;
        }
        while (Keys.ZOOM_IN.consumeClick()) {
            zoomBy(1.5f);
        }
        while (Keys.ZOOM_OUT.consumeClick()) {
            zoomBy(1.0f / 1.5f);
        }
        while (Keys.ADD_MARKER.consumeClick()) {
            addMarkerAtPlayer(mc);
        }
        while (Keys.TOGGLE_ROTATION.consumeClick()) {
            config.minimapRotate = !config.minimapRotate;
            saveConfig();
        }
        while (Keys.SETTINGS.consumeClick()) {
            mc.setScreen(new SettingsScreen(null));
        }
    }

    public static void openWorldMap(Minecraft mc) {
        if (session != null && mc.player != null && worldMapUsable(mc)) {
            mc.setScreen(new WorldMapScreen());
        }
    }

    /** False, with a word to the player, while the world map needs an item the player doesn't carry. */
    private static boolean worldMapUsable(Minecraft mc) {
        if (MapItemGate.worldMapAllowed()) {
            return true;
        }
        mc.player.displayClientMessage(Component.translatable("remnantminimaps.map_item.needed"), true);
        return false;
    }

    /**
     * Adds the maps older versions left behind when this host's world came back at another port.
     *
     * @param confirmed false only tells what was found
     */
    public static Component recoverMaps(boolean confirmed) {
        Minecraft mc = Minecraft.getInstance();
        if (session == null) {
            return Component.translatable("remnantminimaps.preload.no_world");
        }
        if (mc.getSingleplayerServer() != null) {
            return Component.translatable("remnantminimaps.recover.multiplayer_only");
        }
        try {
            List<Path> found = session.lostMaps(mc, dataRoot);
            if (found.isEmpty()) {
                return Component.translatable("remnantminimaps.recover.none");
            }
            if (!confirmed) {
                return Component.translatable("remnantminimaps.recover.found", found.size());
            }
            Path target = session.worldDir;
            // Saves and lets go of the current map; it opens again on the next tick, with what was added.
            closeSession();
            LostMaps.Result result = LostMaps.merge(found, target);
            RemnantMinimaps.LOG.info("Recovered {} markers and {} map regions from {} older folders ({} with unreadable files)",
                    result.markers(), result.regions(), result.folders(), result.failed());
            return Component.translatable("remnantminimaps.recover.done", result.markers(), result.regions(), result.folders());
        } catch (IOException e) {
            RemnantMinimaps.LOG.warn("Could not look for older maps", e);
            return Component.translatable("remnantminimaps.recover.none");
        }
    }

    public static void addMarkerAtPlayer(Minecraft mc) {
        if (session == null || mc.player == null || !worldMapUsable(mc)) {
            return;
        }
        BlockPos pos = mc.player.blockPosition();
        Marker marker = new Marker(Component.translatable("remnantminimaps.marker.default_name",
                session.markers.all().size() + 1).getString(), MarkerIcon.PIN,
                currentDimension(), pos.getX(), pos.getY(), pos.getZ(), true);
        mc.setScreen(new MarkerEditScreen(mc.screen, marker, true));
    }

    private static void zoomBy(float factor) {
        config.minimapZoom = Mth.clamp(config.minimapZoom * factor, RemnantConfig.MIN_MINIMAP_ZOOM, RemnantConfig.MAX_MINIMAP_ZOOM);
        zoomTarget = config.minimapZoom;
        saveConfig();
    }

    public static boolean isMinimapHidden() {
        return minimapHidden;
    }

    /** Animated minimap zoom, eased toward the configured value every frame. */
    public static float animatedZoom() {
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0 ? 0.016f : Math.min(0.1f, (now - lastFrameNanos) / 1.0e9f);
        lastFrameNanos = now;
        if (!config.animations) {
            zoomCurrent = zoomTarget;
        } else {
            float k = 1.0f - (float) Math.exp(-dt * 12.0f);
            zoomCurrent = (float) Math.exp(Math.log(zoomCurrent) + (Math.log(zoomTarget) - Math.log(zoomCurrent)) * k);
        }
        return zoomCurrent;
    }

    // ------------------------------------------------------------------ rendering hooks

    public static void renderHud(GuiGraphics graphics, float partialTick) {
        Clip.reset();
        MinimapHud.render(graphics, partialTick);
    }

    /**
     * Called while the level renders entities: the pose stack is camera-relative and the buffers
     * are the level's main buffer source, flushed by vanilla afterwards.
     */
    public static void renderWorld(PoseStack poseStack, MultiBufferSource buffers, Camera camera, float partialTick) {
        WorldBeacons.render(poseStack, buffers, camera, partialTick);
    }
}
