package dev.cornea.pupil.client.render.chunk;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class ChunkRenderContainerTest {
    @Test
    void cancellingRebuildInvalidatesCompletedResultsAndCancelsPendingWork() {
        ChunkRenderContainer.RebuildState state = new ChunkRenderContainer.RebuildState();
        long oldGeneration = state.generation;
        state.task = CompletableFuture.completedFuture("queued");
        state.cancel();

        CompletableFuture<Void> pending = new CompletableFuture<>();
        state.task = pending;
        assertFalse(state.acceptUpload(oldGeneration));
        assertSame(pending, state.task);
        state.cancel();
        assertTrue(pending.isCancelled());
        assertNull(state.task);

        state.task = CompletableFuture.completedFuture("new mesh");
        assertTrue(state.acceptUpload(state.generation));
        assertNull(state.task);
    }
}
