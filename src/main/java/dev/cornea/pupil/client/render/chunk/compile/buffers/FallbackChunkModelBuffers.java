package dev.cornea.pupil.client.render.chunk.compile.buffers;

import dev.cornea.pupil.client.model.quad.properties.ModelQuadFacing;
import dev.cornea.pupil.client.render.chunk.data.ChunkRenderData;
import dev.cornea.pupil.client.render.chunk.format.ModelVertexSink;

public class FallbackChunkModelBuffers implements ChunkModelBuffers {
    public FallbackChunkModelBuffers() {

    }

    @Override
    public ModelVertexSink getSink(ModelQuadFacing facing) {
        return null;
    }

    @Override
    public ChunkRenderData.Builder getRenderData() {
        return null;
    }
}
