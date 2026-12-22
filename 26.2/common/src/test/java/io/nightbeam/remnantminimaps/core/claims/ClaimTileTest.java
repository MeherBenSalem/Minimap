package io.nightbeam.remnantminimaps.core.claims;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClaimTileTest {
    private static final int P = ClaimTile.PADDED;

    private static void set(int[] grid, int claim, int x0, int z0, int x1, int z1) {
        for (int z = z0; z < z1; z++) {
            for (int x = x0; x < x1; x++) {
                grid[(z + 1) * P + x + 1] = claim;
            }
        }
    }

    @Test
    void freeLandIsEmpty() {
        ClaimTile tile = ClaimTile.build(new int[P * P]);
        assertTrue(tile.isEmpty());
        assertTrue(tile.borders.isEmpty());
        assertThrows(IllegalArgumentException.class, () -> ClaimTile.build(new int[4]));
    }

    @Test
    void oneClaimIsOneAreaWithFourBorders() {
        int[] grid = new int[P * P];
        set(grid, 7, 2, 3, 5, 4);
        ClaimTile tile = ClaimTile.build(grid);
        assertEquals(List.of(new ClaimTile.Area(7, 2, 3, 5, 4)), tile.areas);
        assertEquals(List.of(
                new ClaimTile.Border(7, 0, 3, 2, 5),
                new ClaimTile.Border(7, 1, 4, 3, 4),
                new ClaimTile.Border(7, 2, 3, 2, 5),
                new ClaimTile.Border(7, 3, 2, 3, 4)), tile.borders);
    }

    @Test
    void noBorderWhereTheClaimGoesOnInTheNextTile() {
        int[] grid = new int[P * P];
        set(grid, 1, -1, -1, 17, 17);
        ClaimTile tile = ClaimTile.build(grid);
        assertEquals(List.of(new ClaimTile.Area(1, 0, 0, 16, 16)), tile.areas);
        assertTrue(tile.borders.isEmpty());
    }

    @Test
    void neighboursEachGetTheirOwnBorder() {
        int[] grid = new int[P * P];
        set(grid, 1, 0, 0, 2, 2);
        set(grid, 2, 2, 0, 4, 2);
        ClaimTile tile = ClaimTile.build(grid);
        assertEquals(2, tile.areas.size());
        assertTrue(tile.borders.contains(new ClaimTile.Border(1, 1, 1, 0, 2)));
        assertTrue(tile.borders.contains(new ClaimTile.Border(2, 3, 2, 0, 2)));
    }

    @Test
    void everyClaimedChunkIsCoveredOnce() {
        int[] grid = new int[P * P];
        java.util.Random random = new java.util.Random(42);
        for (int i = 0; i < grid.length; i++) {
            grid[i] = random.nextInt(3);
        }
        int[] covered = new int[ClaimTile.SIZE * ClaimTile.SIZE];
        for (ClaimTile.Area a : ClaimTile.build(grid).areas) {
            for (int z = a.z0(); z < a.z1(); z++) {
                for (int x = a.x0(); x < a.x1(); x++) {
                    assertEquals(0, covered[z * ClaimTile.SIZE + x]);
                    covered[z * ClaimTile.SIZE + x] = a.claim();
                }
            }
        }
        for (int z = 0; z < ClaimTile.SIZE; z++) {
            for (int x = 0; x < ClaimTile.SIZE; x++) {
                assertEquals(grid[(z + 1) * P + x + 1], covered[z * ClaimTile.SIZE + x]);
            }
        }
    }
}
