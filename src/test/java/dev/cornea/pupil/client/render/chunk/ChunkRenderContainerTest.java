package dev.cornea.pupil.client.render.chunk;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class ChunkRenderContainerTest {
    @Test
    void cancellingRebuildInvalidatesCompletedResultsAndCancelsPendingWork() {
        ChunkRenderBackend<?> backend = (ChunkRenderBackend<?>) Proxy.newProxyInstance(
                ChunkRenderBackend.class.getClassLoader(), new Class<?>[]{ChunkRenderBackend.class},
                (proxy, method, args) -> method.getName().equals("getGraphicsStateType") ? ChunkGraphicsState.class : null);
        ChunkRenderContainer<?> render = new ChunkRenderContainer<>(backend, null, 0, 0, 0, null);
        long oldGeneration = render.getRebuildGeneration();
        CompletableFuture<Void> pending = new CompletableFuture<>();
        render.setRebuildTask(pending);

        render.cancelRebuildTask();

        assertTrue(pending.isCancelled());
        assertNotEquals(oldGeneration, render.getRebuildGeneration());
        long cancelledGeneration = render.getRebuildGeneration();
        render.cancelRebuildTask();
        assertNotEquals(cancelledGeneration, render.getRebuildGeneration());
    }
}
