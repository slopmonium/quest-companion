package net.slopmonium.questcompanion.client.render;

import net.slopmonium.questcompanion.client.session.SessionScoped;

import java.util.LinkedHashMap;
import java.util.Map;

/** Size-bounded LRU cache of rendered PNGs, keyed by handle and scale. */
public final class PngCache implements SessionScoped {

    private final long maxBytes;
    private long bytes;
    private final LinkedHashMap<String, byte[]> entries = new LinkedHashMap<>(256, 0.75f, true);

    public PngCache(long maxBytes) {
        this.maxBytes = maxBytes;
    }

    public synchronized byte[] get(String handle, int scale) {
        return entries.get(key(handle, scale));
    }

    public synchronized void put(String handle, int scale, byte[] png) {
        byte[] old = entries.put(key(handle, scale), png);
        bytes += png.length - (old == null ? 0 : old.length);
        var it = entries.entrySet().iterator();
        while (bytes > maxBytes && it.hasNext()) {
            Map.Entry<String, byte[]> eldest = it.next();
            bytes -= eldest.getValue().length;
            it.remove();
        }
    }

    @Override
    public synchronized void reset() {
        entries.clear();
        bytes = 0;
    }

    private static String key(String handle, int scale) {
        return handle + '@' + scale;
    }
}
