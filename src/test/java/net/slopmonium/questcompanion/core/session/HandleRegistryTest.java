package net.slopmonium.questcompanion.core.session;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandleRegistryTest {

    @Test
    void sameValueSameHandle() {
        HandleRegistry<String> r = new HandleRegistry<>('s', 10);
        assertEquals(r.handleOf("iron"), r.handleOf("iron"));
        assertEquals(Optional.of("iron"), r.resolve(r.handleOf("iron")));
    }

    @Test
    void staysBoundedAndForgetsLeastRecentlyUsed() {
        HandleRegistry<Integer> r = new HandleRegistry<>('r', 100);
        String first = r.handleOf(0);
        for (int i = 1; i < 100_000; i++) {
            r.handleOf(i);
            if (i % 10 == 0) r.handleOf(0); // keep value 0 hot
        }
        assertEquals(100, r.size());
        assertEquals(Optional.of(0), r.resolve(first));                // recently used survives
        assertTrue(r.resolve(r.handleOf(99_999)).isPresent());
        assertEquals(Optional.empty(), r.resolve("r" + Long.toString(5, 36))); // long gone
        // Re-asking for an evicted value gives it a fresh handle rather than failing.
        assertTrue(r.resolve(r.handleOf(5)).isPresent());
        assertEquals(100, r.size());
    }

    @Test
    void resetClearsEverything() {
        HandleRegistry<String> r = new HandleRegistry<>('c', 10);
        String h = r.handleOf("x");
        r.reset();
        assertEquals(0, r.size());
        assertEquals(Optional.empty(), r.resolve(h));
    }
}
