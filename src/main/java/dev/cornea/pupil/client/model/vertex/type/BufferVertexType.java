package dev.cornea.pupil.client.model.vertex.type;

import dev.cornea.pupil.client.gl.attribute.BufferVertexFormat;
import dev.cornea.pupil.client.model.vertex.VertexSink;

/**
 * A blittable {@link VertexType} which supports direct copying into a {@link com.mojang.blaze3d.vertex.BufferBuilder}
 * provided the buffer's vertex format matches that required by the {@link VertexSink}.
 *
 * @param <T> The {@link VertexSink} type this factory produces
 */
public interface BufferVertexType<T extends VertexSink> extends VertexType<T> {
    BufferVertexFormat getBufferVertexFormat();
}
