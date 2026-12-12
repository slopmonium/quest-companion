package net.slopmonium.questcompanion.client.session;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Hands out short opaque string handles for game objects (stacks, recipes ...) so the web page can
 * refer back to them. Equal values (per {@code equals}) share one handle.
 */
public final class HandleRegistry<T> implements SessionScoped {

    private final String prefix;
    private final Map<T, String> handles = new HashMap<>();
    private final Map<String, T> values = new HashMap<>();
    private long next;

    /** @param prefix a single character unique among all registries, so handles never collide */
    public HandleRegistry(char prefix) {
        this.prefix = String.valueOf(prefix);
    }

    public synchronized String handleOf(T value) {
        return handles.computeIfAbsent(value, v -> {
            String handle = prefix + Long.toString(next++, 36);
            values.put(handle, v);
            return handle;
        });
    }

    public synchronized Optional<T> resolve(String handle) {
        return Optional.ofNullable(values.get(handle));
    }

    public boolean owns(String handle) {
        return handle.startsWith(prefix);
    }

    @Override
    public synchronized void reset() {
        handles.clear();
        values.clear();
    }
}
