package dev.cornea.pupil.client.gl.device;

import dev.cornea.pupil.client.gl.tessellation.GlPrimitiveType;

import dev.cornea.pupil.client.render.chunk.region.DrawBatch;

public interface DrawCommandList extends AutoCloseable {
    /** @param multiDraw with one call for all parts, instead of one for each */
    void drawQuads(DrawBatch batch, boolean multiDraw);

    void endTessellating();

    void flush();

    @Override
    default void close() {
        this.flush();
    }
}
