package dev.cornea.pupil.client.render.chunk.data;

import dev.cornea.pupil.client.gl.buffer.VertexData;
import dev.cornea.pupil.client.gl.util.BufferSlice;
import dev.cornea.pupil.client.model.quad.properties.ModelQuadFacing;

import java.util.EnumMap;
import java.util.Map;

public class ChunkMeshData {
    public static final ChunkMeshData EMPTY = new ChunkMeshData();

    private final EnumMap<ModelQuadFacing, BufferSlice> parts = new EnumMap<>(ModelQuadFacing.class);
    private VertexData vertexData;

    public void setVertexData(VertexData vertexData) {
        this.vertexData = vertexData;
    }

    public void setModelSlice(ModelQuadFacing facing, BufferSlice slice) {
        this.parts.put(facing, slice);
    }

    public VertexData takeVertexData() {
        VertexData data = this.vertexData;

        if (data == null) {
            throw new NullPointerException("No pending data to upload");
        }

        this.vertexData = null;

        return data;
    }

    public boolean hasVertexData() {
        return this.vertexData != null;
    }

    public int getVertexDataSize() {
        if (this.vertexData != null) {
            return this.vertexData.buffer.capacity();
        }

        return 0;
    }

    public Iterable<? extends Map.Entry<ModelQuadFacing, BufferSlice>> getSlices() {
        return this.parts.entrySet();
    }
}
