package net.slopmonium.questcompanion.core.live;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Frames waiting to be written to one websocket. Keeps at most one frame per key (the newest), so a slow or
 * stalled client can never make it grow: its size is bounded by the number of distinct keys.
 * Our events are "something changed, re-check" signals, so dropping all but the newest of a kind is lossless.
 */
final class CoalescingOutbox {

    record Item(String key, byte[] frame) {
    }

    private final LinkedHashMap<String, byte[]> pending = new LinkedHashMap<>();
    private boolean closed;

    synchronized void offer(String key, byte[] frame) {
        if (closed) return;
        pending.remove(key); // re-insert so the newest frame of this kind goes to the back
        pending.put(key, frame);
        notifyAll();
    }

    /** Blocks until a frame is pending; returns null once closed. */
    synchronized Item take() throws InterruptedException {
        while (pending.isEmpty() && !closed) {
            wait();
        }
        if (closed) return null;
        Iterator<Map.Entry<String, byte[]>> it = pending.entrySet().iterator();
        Map.Entry<String, byte[]> first = it.next();
        it.remove();
        return new Item(first.getKey(), first.getValue());
    }

    synchronized void close() {
        closed = true;
        pending.clear();
        notifyAll();
    }

    synchronized int size() {
        return pending.size();
    }
}
