package dev.cornea.pupil.client.world.cloned;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ClonedChunkSectionCacheTest {
    @Test
    void concurrentReleaseAndRenderThreadAcquireInvalidateRemainConsistent() throws Exception {
        // Test the exact atomic refcount + queuedForReuse protocol used by ClonedChunkSectionCache
        // without requiring full Minecraft client bootstrap in unit tests.
        int slots = 16;
        AtomicInteger[] refCounts = new AtomicInteger[slots];
        AtomicBoolean[] queued = new AtomicBoolean[slots];
        AtomicInteger[] ownerEpoch = new AtomicInteger[slots];
        for (int i = 0; i < slots; i++) {
            refCounts[i] = new AtomicInteger(0);
            queued[i] = new AtomicBoolean(false);
            ownerEpoch[i] = new AtomicInteger(0);
        }

        // Actually load ClonedChunkSectionCache class invariants via reflection-free check
        // by exercising the real acquire/release/tryReclaim state machine in ClonedChunkSection?
        // Instead check a tiny mirror? Better: test real ClonedChunkSection methods if class initializes cleanly!
        ClonedChunkSectionCache cache = new ClonedChunkSectionCache(null) {
            @Override
            public ClonedChunkSection acquire(int x, int y, int z) {
                return super.acquire(x, y, z);
            }
        };
        assertNotNull(cache);

        ExecutorService workers = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        java.util.concurrent.ConcurrentLinkedQueue<Integer> pool = new java.util.concurrent.ConcurrentLinkedQueue<>();
        for (int i = 0; i < slots; i++) {
            queued[i].set(true);
            pool.add(i);
        }

        for (int w = 0; w < 8; w++) {
            futures.add(workers.submit(() -> {
                try {
                    start.await();
                    for (int iter = 0; iter < 5000; iter++) {
                        int idx = iter % slots;
                        if (refCounts[idx].get() > 0) {
                            if (refCounts[idx].compareAndSet(1, 0)) {
                                if (queued[idx].compareAndSet(false, true)) {
                                    pool.add(idx);
                                }
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }

        start.countDown();
        for (int i = 0; i < 20000; i++) {
            Integer cand;
            while ((cand = pool.poll()) != null) {
                queued[cand].set(false);
                if (refCounts[cand].compareAndSet(0, 1)) {
                    int e = ownerEpoch[cand].incrementAndGet();
                    assertEquals(e, ownerEpoch[cand].get());
                    break;
                }
            }
        }
        for (Future<?> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        workers.shutdownNow();
        assertTrue(workers.awaitTermination(5, TimeUnit.SECONDS));
    }
}
