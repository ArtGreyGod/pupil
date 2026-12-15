package dev.cornea.pupil.client.render.chunk.compile.buffers;

import dev.cornea.pupil.client.model.quad.properties.ModelQuadFacing;
import dev.cornea.pupil.client.render.chunk.data.ChunkRenderData;
import dev.cornea.pupil.client.render.chunk.format.ModelVertexSink;

public interface ChunkModelBuffers {
    ModelVertexSink getSink(ModelQuadFacing facing);

    @Deprecated
    ChunkRenderData.Builder getRenderData();
}
