package dev.cornea.pupil.client.gl.device;

import dev.cornea.pupil.client.gl.tessellation.GlPrimitiveType;

import java.nio.IntBuffer;

public interface DrawCommandList extends AutoCloseable {
    void multiDrawArrays(IntBuffer first, IntBuffer count);

    void multiDrawArraysIndirect(long pointer, int count, int stride);

    void multiDrawElementsIndirect(long pointer, int count, int stride, int maxQuads);

    void endTessellating();

    void flush();

    @Override
    default void close() {
        this.flush();
    }
}
