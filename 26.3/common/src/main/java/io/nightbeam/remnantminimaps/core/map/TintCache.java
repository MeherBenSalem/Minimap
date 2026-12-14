package io.nightbeam.remnantminimaps.core.map;

/**
 * Remembers the tinted color of each map column (grass, leaves) so a chunk that is scanned again
 * does not ask the game for the same block color over and over. Block colors can be expensive,
 * above all with resource packs or mods that add custom colormaps, and the minimap rescans the
 * area around the player every half second.
 *
 * <p>Direct-mapped: each column has one slot, and a column that lands on a taken slot replaces
 * it. Memory is fixed (16 bytes per slot) and nothing ever needs evicting. An entry only matches
 * when the column's x, z, surface height and block state are all the same, so a changed column is
 * colored again. Not thread-safe; one cache per scanner.
 */
public final class TintCache {
    /** 2^18 slots: 4 MiB, enough for about a thousand chunks of grass. */
    public static final int DEFAULT_BITS = 18;

    private static final long PRESENT = 1L << 31;

    private final int mask;
    private long[] keys;
    private long[] values;
    private int hits;
    private int misses;

    public TintCache() {
        this(DEFAULT_BITS);
    }

    public TintCache(int bits) {
        if (bits < 4 || bits > 24) {
            throw new IllegalArgumentException("bits out of range: " + bits);
        }
        this.mask = (1 << bits) - 1;
    }

    /**
     * Returns the cached RGB (0 to 0xFFFFFF) for this column, or -1 when there is none.
     *
     * @param stateHash anything that tells block states apart, such as their identity hash
     */
    public int get(int x, int y, int z, int stateHash) {
        if (keys == null) {
            misses++;
            return -1;
        }
        long key = key(x, z);
        int slot = slot(key);
        long value = values[slot];
        if ((value & PRESENT) != 0 && keys[slot] == key && (int) (value >>> 32) == check(y, stateHash)) {
            hits++;
            return (int) (value & 0xFFFFFF);
        }
        misses++;
        return -1;
    }

    public void put(int x, int y, int z, int stateHash, int rgb) {
        if (keys == null) {
            keys = new long[mask + 1];
            values = new long[mask + 1];
        }
        long key = key(x, z);
        int slot = slot(key);
        keys[slot] = key;
        values[slot] = ((long) check(y, stateHash) << 32) | PRESENT | (rgb & 0xFFFFFFL);
    }

    /** Drops every entry and gives the memory back. */
    public void clear() {
        keys = null;
        values = null;
        hits = 0;
        misses = 0;
    }

    public int hits() {
        return hits;
    }

    public int misses() {
        return misses;
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    private int slot(long key) {
        long h = key * 0x9E3779B97F4A7C15L;
        return (int) (h ^ (h >>> 29)) & mask;
    }

    private static int check(int y, int stateHash) {
        return stateHash * 0x9E3779B1 ^ y;
    }
}
