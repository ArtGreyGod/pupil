package dev.cornea.pupil.client.model.vertex.type;

import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cornea.pupil.client.gl.attribute.BufferVertexFormat;
import dev.cornea.pupil.client.model.vertex.VertexSink;

public interface VanillaVertexType<T extends VertexSink> extends BufferVertexType<T> {
    default BufferVertexFormat getBufferVertexFormat() {
        return BufferVertexFormat.from(this.getVertexFormat());
    }

    VertexFormat getVertexFormat();
}
