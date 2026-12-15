package dev.cornea.pupil.client.model.vertex.formats.quad;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferView;
import dev.cornea.pupil.client.model.vertex.formats.quad.writer.QuadVertexBufferWriterNio;
import dev.cornea.pupil.client.model.vertex.formats.quad.writer.QuadVertexBufferWriterUnsafe;
import dev.cornea.pupil.client.model.vertex.formats.quad.writer.QuadVertexWriterFallback;
import dev.cornea.pupil.client.model.vertex.type.BlittableVertexType;
import dev.cornea.pupil.client.model.vertex.type.VanillaVertexType;

public class QuadVertexType implements VanillaVertexType<QuadVertexSink>, BlittableVertexType<QuadVertexSink> {
    @Override
    public QuadVertexSink createFallbackWriter(VertexConsumer consumer) {
        return new QuadVertexWriterFallback(consumer);
    }

    @Override
    public QuadVertexSink createBufferWriter(VertexBufferView buffer, boolean direct) {
        return direct ? new QuadVertexBufferWriterUnsafe(buffer) : new QuadVertexBufferWriterNio(buffer);
    }

    @Override
    public VertexFormat getVertexFormat() {
        return QuadVertexSink.VERTEX_FORMAT;
    }

    @Override
    public BlittableVertexType<QuadVertexSink> asBlittable() {
        return this;
    }
}
