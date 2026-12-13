package net.slopmonium.questcompanion.core.session;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Hands out short opaque string handles for game objects (stacks, recipes ...) so the web page can
 * refer back to them. Equal values (per {@code equals}) share one handle.
 *
 * <p>Bounded: once {@code capacity} values are held, the least recently used one is forgotten, so a long
 * session of browsing can never grow it without limit (and old recipe objects are not kept alive).
 * A forgotten handle simply stops resolving; the page then asks the user to reopen the item.
 */
public final class HandleRegistry<T> implements SessionScoped {

    private final String prefix;
    private final int capacity;
    private final Map<T, String> handles = new HashMap<>();
    private final LinkedHashMap<String, T> values;
    private long next;

    /**
     * @param prefix   a single character unique among all registries, so handles never collide
     * @param capacity most values kept at once
     */
    public HandleRegistry(char prefix, int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("capacity must be positive");
        this.prefix = String.valueOf(prefix);
        this.capacity = capacity;
        this.values = new LinkedHashMap<>(Math.min(capacity, 1024), 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, T> eldest) {
                if (size() > HandleRegistry.this.capacity) {
                    handles.remove(eldest.getValue());
                    return true;
                }
                return false;
            }
        };
    }

    public synchronized String handleOf(T value) {
        String handle = handles.get(value);
        if (handle != null) {
            values.get(handle); // touch: most recently used
            return handle;
        }
        handle = prefix + Long.toString(next++, 36);
        handles.put(value, handle);
        values.put(handle, value);
        return handle;
    }

    public synchronized Optional<T> resolve(String handle) {
        return Optional.ofNullable(values.get(handle));
    }

    public boolean owns(String handle) {
        return handle.startsWith(prefix);
    }

    public synchronized int size() {
        return values.size();
    }

    @Override
    public synchronized void reset() {
        handles.clear();
        values.clear();
    }
}
