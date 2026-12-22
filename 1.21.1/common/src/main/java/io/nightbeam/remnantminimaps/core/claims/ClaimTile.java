package io.nightbeam.remnantminimaps.core.claims;

import java.util.ArrayList;
import java.util.List;

/**
 * The claimed land in one square of chunks, as few rectangles and border lines as possible. Coordinates
 * are chunks relative to the tile's corner. Pure logic.
 */
public final class ClaimTile {
    /** Chunks per side: 256 blocks, like a map region. */
    public static final int SIZE = 16;
    /** Input side length: the tile plus one chunk all around, to know where borders run. */
    public static final int PADDED = SIZE + 2;

    /** Land of one claim: chunks x0 to x1 and z0 to z1, ends exclusive. */
    public record Area(int claim, int x0, int z0, int x1, int z1) {}

    /**
     * A stretch of border seen from inside the claim. {@code side} is 0 north, 1 east, 2 south, 3 west;
     * the line runs along that side of the chunks from {@code from} to {@code to} (exclusive) in row or
     * column {@code line}.
     */
    public record Border(int claim, int side, int line, int from, int to) {}

    public final List<Area> areas;
    public final List<Border> borders;

    private ClaimTile(List<Area> areas, List<Border> borders) {
        this.areas = areas;
        this.borders = borders;
    }

    public boolean isEmpty() {
        return areas.isEmpty();
    }

    /**
     * @param claims {@link #PADDED} x {@link #PADDED} values, row by row from the chunk north-west of the
     *               tile: 0 for free land, otherwise a number per claim
     */
    public static ClaimTile build(int[] claims) {
        if (claims.length != PADDED * PADDED) {
            throw new IllegalArgumentException("Expected " + PADDED * PADDED + " chunks, got " + claims.length);
        }
        List<Area> areas = new ArrayList<>();
        boolean[] done = new boolean[SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                int claim = at(claims, x, z);
                if (claim == 0 || done[z * SIZE + x]) {
                    continue;
                }
                int x1 = x + 1;
                while (x1 < SIZE && at(claims, x1, z) == claim && !done[z * SIZE + x1]) {
                    x1++;
                }
                int z1 = z + 1;
                while (z1 < SIZE && rowMatches(claims, done, claim, x, x1, z1)) {
                    z1++;
                }
                for (int dz = z; dz < z1; dz++) {
                    for (int dx = x; dx < x1; dx++) {
                        done[dz * SIZE + dx] = true;
                    }
                }
                areas.add(new Area(claim, x, z, x1, z1));
            }
        }
        List<Border> borders = new ArrayList<>();
        if (!areas.isEmpty()) {
            for (int side = 0; side < 4; side++) {
                for (int line = 0; line < SIZE; line++) {
                    addBorders(claims, side, line, borders);
                }
            }
        }
        return new ClaimTile(List.copyOf(areas), List.copyOf(borders));
    }

    private static boolean rowMatches(int[] claims, boolean[] done, int claim, int x0, int x1, int z) {
        for (int x = x0; x < x1; x++) {
            if (at(claims, x, z) != claim || done[z * SIZE + x]) {
                return false;
            }
        }
        return true;
    }

    private static void addBorders(int[] claims, int side, int line, List<Border> out) {
        boolean horizontal = side == 0 || side == 2;
        int dx = side == 1 ? 1 : side == 3 ? -1 : 0;
        int dz = side == 2 ? 1 : side == 0 ? -1 : 0;
        int start = -1;
        int current = 0;
        for (int i = 0; i <= SIZE; i++) {
            int claim = 0;
            if (i < SIZE) {
                int x = horizontal ? i : line;
                int z = horizontal ? line : i;
                int here = at(claims, x, z);
                if (here != 0 && at(claims, x + dx, z + dz) != here) {
                    claim = here;
                }
            }
            if (claim != current) {
                if (current != 0) {
                    out.add(new Border(current, side, line, start, i));
                }
                current = claim;
                start = i;
            }
        }
    }

    private static int at(int[] claims, int x, int z) {
        return claims[(z + 1) * PADDED + x + 1];
    }
}
