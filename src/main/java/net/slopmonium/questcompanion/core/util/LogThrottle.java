package net.slopmonium.questcompanion.core.util;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Decides whether a repeating problem should be logged again, so something failing on every poll or tick
 * cannot fill the log over a long session. Per key: the first {@code burst} occurrences, then at most one per
 * {@code intervalMillis}, reporting how many were suppressed in between. Remembers a bounded number of keys.
 */
public final class LogThrottle {

    /** @param suppressed how many occurrences were skipped since the last logged one (0 if none) */
    public record Decision(boolean log, long suppressed) {
    }

    private static final int MAX_KEYS = 256;

    private static final class State {
        long count;
        long lastLoggedAt;
        long suppressed;
    }

    private final int burst;
    private final long intervalMillis;
    private final LongSupplier clock;
    private final LinkedHashMap<String, State> states = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, State> eldest) {
            return size() > MAX_KEYS;
        }
    };

    public LogThrottle(int burst, long intervalMillis) {
        this(burst, intervalMillis, System::currentTimeMillis);
    }

    public LogThrottle(int burst, long intervalMillis, LongSupplier clock) {
        this.burst = burst;
        this.intervalMillis = intervalMillis;
        this.clock = clock;
    }

    public synchronized Decision check(String key) {
        State state = states.computeIfAbsent(key, k -> new State());
        long now = clock.getAsLong();
        state.count++;
        if (state.count <= burst || now - state.lastLoggedAt >= intervalMillis) {
            long skipped = state.suppressed;
            state.suppressed = 0;
            state.lastLoggedAt = now;
            return new Decision(true, skipped);
        }
        state.suppressed++;
        return new Decision(false, 0);
    }

    public synchronized int trackedKeys() {
        return states.size();
    }
}
