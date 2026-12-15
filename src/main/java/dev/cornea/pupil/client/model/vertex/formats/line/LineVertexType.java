package dev.cornea.pupil.client.model.vertex.formats.line;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferView;
import dev.cornea.pupil.client.model.vertex.formats.line.writer.LineVertexBufferWriterNio;
import dev.cornea.pupil.client.model.vertex.formats.line.writer.LineVertexBufferWriterUnsafe;
import dev.cornea.pupil.client.model.vertex.formats.line.writer.LineVertexWriterFallback;
import dev.cornea.pupil.client.model.vertex.type.BlittableVertexType;
import dev.cornea.pupil.client.model.vertex.type.VanillaVertexType;

public class LineVertexType implements VanillaVertexType<LineVertexSink>, BlittableVertexType<LineVertexSink> {
    @Override
    public LineVertexSink createBufferWriter(VertexBufferView buffer, boolean direct) {
        return direct ? new LineVertexBufferWriterUnsafe(buffer) : new LineVertexBufferWriterNio(buffer);
    }

    @Override
    public LineVertexSink createFallbackWriter(VertexConsumer consumer) {
        return new LineVertexWriterFallback(consumer);
    }

    @Override
    public VertexFormat getVertexFormat() {
        return LineVertexSink.VERTEX_FORMAT;
    }

    @Override
    public BlittableVertexType<LineVertexSink> asBlittable() {
        return this;
    }
}
