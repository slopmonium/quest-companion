package net.slopmonium.questcompanion.core.live;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CoalescingOutboxTest {

    @Test
    void keepsOnlyNewestPerKeyAndStaysBounded() throws Exception {
        CoalescingOutbox box = new CoalescingOutbox();
        for (int i = 0; i < 100_000; i++) {
            box.offer("event:crafting", new byte[]{(byte) i});
            if (i % 7 == 0) box.offer("ping", new byte[0]);
        }
        box.offer("event:world", new byte[]{42});
        assertEquals(3, box.size());
        var a = box.take();
        var b = box.take();
        var c = box.take();
        assertEquals("ping", a.key());
        assertEquals("event:crafting", b.key());
        assertEquals((byte) (99_999), b.frame()[0]);
        assertEquals("event:world", c.key());
        box.close();
        assertNull(box.take());
    }
}
