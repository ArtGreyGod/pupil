package dev.cornea.pupil.client.model.vertex.formats.glyph;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferView;
import dev.cornea.pupil.client.model.vertex.formats.glyph.writer.GlyphVertexBufferWriterNio;
import dev.cornea.pupil.client.model.vertex.formats.glyph.writer.GlyphVertexBufferWriterUnsafe;
import dev.cornea.pupil.client.model.vertex.formats.glyph.writer.GlyphVertexWriterFallback;
import dev.cornea.pupil.client.model.vertex.type.BlittableVertexType;
import dev.cornea.pupil.client.model.vertex.type.VanillaVertexType;

public class GlyphVertexType implements VanillaVertexType<GlyphVertexSink>, BlittableVertexType<GlyphVertexSink> {
    @Override
    public GlyphVertexSink createBufferWriter(VertexBufferView buffer, boolean direct) {
        return direct ? new GlyphVertexBufferWriterUnsafe(buffer) : new GlyphVertexBufferWriterNio(buffer);
    }

    @Override
    public GlyphVertexSink createFallbackWriter(VertexConsumer consumer) {
        return new GlyphVertexWriterFallback(consumer);
    }

    @Override
    public VertexFormat getVertexFormat() {
        return GlyphVertexSink.VERTEX_FORMAT;
    }

    @Override
    public BlittableVertexType<GlyphVertexSink> asBlittable() {
        return this;
    }
}
