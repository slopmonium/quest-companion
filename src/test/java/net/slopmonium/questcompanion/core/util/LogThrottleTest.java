package net.slopmonium.questcompanion.core.util;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogThrottleTest {

    @Test
    void burstThenOncePerIntervalWithSuppressedCount() {
        AtomicLong now = new AtomicLong(0);
        LogThrottle t = new LogThrottle(3, 60_000, now::get);
        int logged = 0;
        for (int i = 0; i < 10_000; i++) if (t.check("boom").log()) logged++;
        assertEquals(3, logged);
        now.addAndGet(60_000);
        LogThrottle.Decision d = t.check("boom");
        assertTrue(d.log());
        assertEquals(9_997, d.suppressed());
    }

    @Test
    void remembersABoundedNumberOfKeys() {
        LogThrottle t = new LogThrottle(1, 60_000, () -> 0);
        for (int i = 0; i < 100_000; i++) t.check("key-" + i);
        assertTrue(t.trackedKeys() <= 256);
    }
}
