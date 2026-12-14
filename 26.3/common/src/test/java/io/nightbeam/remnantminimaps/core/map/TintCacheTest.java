package io.nightbeam.remnantminimaps.core.map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TintCacheTest {
    @Test
    void missesWhenEmpty() {
        TintCache cache = new TintCache(8);
        assertEquals(-1, cache.get(0, 64, 0, 7));
        assertEquals(1, cache.misses());
    }

    @Test
    void returnsWhatWasStored() {
        TintCache cache = new TintCache(8);
        cache.put(10, 70, -5, 42, 0x79C05A);
        assertEquals(0x79C05A, cache.get(10, 70, -5, 42));
        assertEquals(1, cache.hits());
    }

    @Test
    void blackIsAValidColor() {
        TintCache cache = new TintCache(8);
        cache.put(1, 1, 1, 1, 0);
        assertEquals(0, cache.get(1, 1, 1, 1));
    }

    @Test
    void changedStateOrHeightIsAMiss() {
        TintCache cache = new TintCache(8);
        cache.put(3, 64, 3, 100, 0x123456);
        assertEquals(-1, cache.get(3, 65, 3, 100));
        assertEquals(-1, cache.get(3, 64, 3, 101));
        assertEquals(0x123456, cache.get(3, 64, 3, 100));
    }

    @Test
    void otherColumnIsAMiss() {
        TintCache cache = new TintCache(8);
        cache.put(3, 64, 3, 100, 0x123456);
        assertEquals(-1, cache.get(4, 64, 3, 100));
        assertEquals(-1, cache.get(3, 64, 4, 100));
        assertEquals(-1, cache.get(-3, 64, 3, 100));
    }

    @Test
    void collidingColumnReplacesTheOldOne() {
        TintCache cache = new TintCache(4); // 16 slots, so 17 columns must collide somewhere
        for (int x = 0; x < 64; x++) {
            cache.put(x, 64, 0, 1, x);
        }
        for (int x = 0; x < 64; x++) {
            int got = cache.get(x, 64, 0, 1);
            if (got != -1) {
                assertEquals(x, got, "a replaced slot must never answer for another column");
            }
        }
        assertEquals(0x00FF00, putGet(cache, 63, 0x00FF00));
    }

    @Test
    void keepsOnlyTwentyFourBits() {
        TintCache cache = new TintCache(8);
        cache.put(0, 0, 0, 0, 0xFF79C05A);
        assertEquals(0x79C05A, cache.get(0, 0, 0, 0));
    }

    @Test
    void largeCoordinates() {
        TintCache cache = new TintCache(8);
        cache.put(29_999_999, -64, -29_999_999, 5, 0xABCDEF);
        assertEquals(0xABCDEF, cache.get(29_999_999, -64, -29_999_999, 5));
        assertEquals(-1, cache.get(-29_999_999, -64, 29_999_999, 5));
    }

    @Test
    void clearForgetsEverything() {
        TintCache cache = new TintCache(8);
        cache.put(1, 2, 3, 4, 5);
        cache.clear();
        assertEquals(-1, cache.get(1, 2, 3, 4));
        assertEquals(0, cache.hits());
    }

    @Test
    void rejectsBadSize() {
        assertThrows(IllegalArgumentException.class, () -> new TintCache(2));
        assertThrows(IllegalArgumentException.class, () -> new TintCache(30));
    }

    private static int putGet(TintCache cache, int x, int rgb) {
        cache.put(x, 64, 0, 1, rgb);
        return cache.get(x, 64, 0, 1);
    }
}
