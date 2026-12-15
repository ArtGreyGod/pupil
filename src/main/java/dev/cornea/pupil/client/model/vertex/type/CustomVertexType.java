package dev.cornea.pupil.client.model.vertex.type;

import dev.cornea.pupil.client.gl.attribute.BufferVertexFormat;
import dev.cornea.pupil.client.gl.attribute.GlVertexFormat;
import dev.cornea.pupil.client.model.vertex.VertexSink;

public interface CustomVertexType<T extends VertexSink, A extends Enum<A>> extends BufferVertexType<T> {
    /**
     * @return The {@link GlVertexFormat} required for blitting (direct writing into buffers)
     */
    GlVertexFormat<A> getCustomVertexFormat();

    @Override
    default BufferVertexFormat getBufferVertexFormat() {
        return this.getCustomVertexFormat();
    }
}
