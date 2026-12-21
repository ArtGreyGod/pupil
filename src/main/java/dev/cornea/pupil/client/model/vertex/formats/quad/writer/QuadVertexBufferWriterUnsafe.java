package dev.cornea.pupil.client.model.vertex.formats.quad.writer;

import dev.cornea.pupil.client.model.vertex.VanillaVertexTypes;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferView;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferWriterUnsafe;
import dev.cornea.pupil.client.model.vertex.formats.quad.QuadVertexSink;

public final class QuadVertexBufferWriterUnsafe extends VertexBufferWriterUnsafe implements QuadVertexSink {
    public QuadVertexBufferWriterUnsafe(VertexBufferView backingBuffer) {
        super(backingBuffer, VanillaVertexTypes.QUADS);
    }

    @SuppressWarnings("SuspiciousNameCombination")
    @Override
    public void writeQuad(float x, float y, float z, int color, float u, float v, int light, int overlay, int normal) {
        long i = this.writePointer;

        UNSAFE.putFloat(i, x);
        UNSAFE.putFloat(i + 4, y);
        UNSAFE.putFloat(i + 8, z);
        UNSAFE.putInt(i + 12, color);
        UNSAFE.putFloat(i + 16, u);
        UNSAFE.putFloat(i + 20, v);
        UNSAFE.putInt(i + 24, overlay);
        UNSAFE.putInt(i + 28, light);
        UNSAFE.putInt(i + 32, normal);

        this.advance();
    }
}
