package io.nightbeam.remnantminimaps.client.claims;

import io.nightbeam.remnantminimaps.api.MapClaims;
import io.nightbeam.remnantminimaps.client.render.MapPainter;
import io.nightbeam.remnantminimaps.client.render.MapView;
import io.nightbeam.remnantminimaps.client.render.gfx.Mesh;
import io.nightbeam.remnantminimaps.core.claims.ClaimTile;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws claimed land over the map: a light tint and a border in the claim's color. Claims are read a
 * few tiles per frame and kept for about two seconds, so a big map stays cheap and changes show up soon.
 */
public final class ClaimLayer {
    private static final int TILE_BLOCKS = ClaimTile.SIZE * 16;
    private static final int TILES_PER_FRAME = 12;
    private static final long KEEP_MILLIS = 2_000;
    private static final int MAX_TILES = 4096;
    private static final float FILL = 0.24f;
    private static final float BORDER = 0.85f;

    private record Tile(ClaimTile shape, int[] colors, long until) {}

    private static final Long2ObjectOpenHashMap<Tile> TILES = new Long2ObjectOpenHashMap<>();
    private static String tilesDimension;

    private ClaimLayer() {}

    public static void reset() {
        TILES.clear();
        tilesDimension = null;
    }

    /** The claim at a block, or null. For the label on the world map. */
    public static MapClaims.Claim at(String dimension, int blockX, int blockZ) {
        return dimension != null && ClaimSources.any() ? ClaimSources.at(dimension, blockX >> 4, blockZ >> 4) : null;
    }

    /** Draws the claims in view, clipped like the map that {@code painter} just drew. */
    public static void draw(GuiGraphicsExtractor g, MapPainter painter, MapView view, String dimension, float opacity) {
        if (dimension == null || !ClaimSources.any()) {
            return;
        }
        if (!dimension.equals(tilesDimension)) {
            TILES.clear();
            tilesDimension = dimension;
        }
        double[] bounds = painter.worldBounds(view);
        int tx0 = Math.floorDiv((int) Math.floor(bounds[0]), TILE_BLOCKS);
        int tz0 = Math.floorDiv((int) Math.floor(bounds[1]), TILE_BLOCKS);
        int tx1 = Math.floorDiv((int) Math.floor(bounds[2]), TILE_BLOCKS);
        int tz1 = Math.floorDiv((int) Math.floor(bounds[3]), TILE_BLOCKS);
        long count = (long) (tx1 - tx0 + 1) * (tz1 - tz0 + 1);
        if (count <= 0 || count > MAX_TILES) {
            return;
        }
        if (TILES.size() > MAX_TILES * 2) {
            TILES.clear();
        }
        long now = System.currentTimeMillis();
        int budget = TILES_PER_FRAME;
        Mesh mesh = Mesh.colored();
        // A border line of about 1.5 pixels, drawn inside the claim; too small to see when zoomed far out.
        double line = view.scale * 16 >= 5 ? 1.5 / view.scale : 0;
        for (int tz = tz0; tz <= tz1; tz++) {
            for (int tx = tx0; tx <= tx1; tx++) {
                long key = ((long) tx << 32) | (tz & 0xFFFFFFFFL);
                Tile tile = TILES.get(key);
                if ((tile == null || now > tile.until()) && budget > 0) {
                    budget--;
                    tile = read(dimension, tx, tz, now);
                    TILES.put(key, tile);
                }
                if (tile != null && !tile.shape().isEmpty()) {
                    add(mesh, painter, view, tile, tx * TILE_BLOCKS, tz * TILE_BLOCKS, line, opacity);
                }
            }
        }
        mesh.submit(g);
    }

    private static Tile read(String dimension, int tx, int tz, long now) {
        int[] grid = new int[ClaimTile.PADDED * ClaimTile.PADDED];
        Map<Object, Integer> numbers = new HashMap<>();
        List<Integer> colors = new ArrayList<>();
        int i = 0;
        for (int z = -1; z <= ClaimTile.SIZE; z++) {
            for (int x = -1; x <= ClaimTile.SIZE; x++) {
                MapClaims.Claim claim = ClaimSources.at(dimension, tx * ClaimTile.SIZE + x, tz * ClaimTile.SIZE + z);
                if (claim != null) {
                    Integer number = numbers.get(claim.key());
                    if (number == null) {
                        colors.add(claim.color() & 0xFFFFFF);
                        number = colors.size();
                        numbers.put(claim.key(), number);
                    }
                    grid[i] = number;
                }
                i++;
            }
        }
        // Spread the refreshes, so tiles read in the same frame don't all come due together.
        long until = now + KEEP_MILLIS + Math.floorMod(tx * 31 + tz * 17, 500);
        return new Tile(ClaimTile.build(grid), colors.stream().mapToInt(Integer::intValue).toArray(), until);
    }

    private static void add(Mesh mesh, MapPainter painter, MapView view, Tile tile, int ox, int oz, double line, float opacity) {
        int fillAlpha = Math.round(255 * FILL * opacity) << 24;
        for (ClaimTile.Area a : tile.shape().areas) {
            painter.addWorldRect(mesh, view, ox + a.x0() * 16, oz + a.z0() * 16, ox + a.x1() * 16, oz + a.z1() * 16,
                    fillAlpha | tile.colors()[a.claim() - 1]);
        }
        if (line <= 0) {
            return;
        }
        int lineAlpha = Math.round(255 * BORDER * opacity) << 24;
        for (ClaimTile.Border b : tile.shape().borders) {
            int color = lineAlpha | tile.colors()[b.claim() - 1];
            double from = b.from() * 16;
            double to = b.to() * 16;
            double near = b.line() * 16;
            double far = near + 16;
            switch (b.side()) {
                case 0 -> painter.addWorldRect(mesh, view, ox + from, oz + near, ox + to, oz + near + line, color);
                case 1 -> painter.addWorldRect(mesh, view, ox + far - line, oz + from, ox + far, oz + to, color);
                case 2 -> painter.addWorldRect(mesh, view, ox + from, oz + far - line, ox + to, oz + far, color);
                default -> painter.addWorldRect(mesh, view, ox + near, oz + from, ox + near + line, oz + to, color);
            }
        }
    }
}
