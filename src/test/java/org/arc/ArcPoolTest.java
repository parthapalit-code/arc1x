package org.arc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ArcPoolTest {

    @Test
    void testAcquireAndReturn() {
        Arc.ArcPool<Object> pool = new Arc.ArcPool<>(Object::new, 10);
        try (Arc<Object> arc = pool.acquire()) {
            assertNotNull(arc.get());
        }
        assertEquals(1, pool.getPoolSize());
    }

    @Test
    void testNamedPoolSingleton() {
        Arc.ArcPool<String> p1 = Arc.ArcPool.getOrCreateNamedPool("np", () -> "x", 5);
        Arc.ArcPool<String> p2 = Arc.ArcPool.getOrCreateNamedPool("np", () -> "y", 5);
        assertSame(p1, p2);
    }

    @Test
    void testCopyAndRelease() {
        Arc.ArcPool<Object> pool = new Arc.ArcPool<>(Object::new, 10);
        Arc<Object> arc = pool.acquire();
        arc.copy(); // increment refcount
        arc.close(); // decrement to 1
        arc.close(); // return to pool
        assertEquals(1, pool.getPoolSize());
    }
}
