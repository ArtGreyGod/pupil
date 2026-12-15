package dev.cornea.pupil.client.render.chunk.region;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import dev.cornea.pupil.client.gl.arena.GlBufferArena;
import dev.cornea.pupil.client.gl.device.CommandList;
import dev.cornea.pupil.client.gl.device.RenderDevice;
import dev.cornea.pupil.client.gl.tessellation.GlTessellation;
import dev.cornea.pupil.client.model.quad.properties.ModelQuadFacing;
import dev.cornea.pupil.client.render.chunk.ChunkGraphicsState;
import dev.cornea.pupil.client.render.chunk.compile.ChunkBuildResult;
import dev.cornea.pupil.client.render.chunk.backends.multidraw.ChunkDrawCallBatcher;

public class ChunkRegion<T extends ChunkGraphicsState> {
    private static final int EXPECTED_CHUNK_SIZE = 4 * 1024;

    private final GlBufferArena arena;
    private final ChunkDrawCallBatcher batch;
    private final RenderDevice device;

    private final ObjectArrayList<ChunkBuildResult<T>> uploadQueue;

    private GlTessellation tessellation;

    public ChunkRegion(RenderDevice device, int size) {
        int arenaSize = EXPECTED_CHUNK_SIZE * size;

        this.device = device;
        this.arena = new GlBufferArena(device, arenaSize, arenaSize);
        this.uploadQueue = new ObjectArrayList<>();

        this.batch = ChunkDrawCallBatcher.create(size * ModelQuadFacing.COUNT);
    }

    public GlBufferArena getBufferArena() {
        return this.arena;
    }

    public boolean isArenaEmpty() {
        return this.arena.isEmpty();
    }

    public void deleteResources() {
        if (this.tessellation != null) {
            try (CommandList commands = this.device.createCommandList()) {
                commands.deleteTessellation(this.tessellation);
            }

            this.tessellation = null;
        }

        this.arena.delete();
        this.batch.delete();
    }

    public ObjectArrayList<ChunkBuildResult<T>> getUploadQueue() {
        return this.uploadQueue;
    }

    public ChunkDrawCallBatcher getDrawBatcher() {
        return this.batch;
    }

    public GlTessellation getTessellation() {
        return this.tessellation;
    }

    public void setTessellation(GlTessellation tessellation) {
        this.tessellation = tessellation;
    }
}
