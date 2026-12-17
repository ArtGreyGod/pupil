/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.model.vertex.formats.quad.writer;

import dev.cornea.pupil.client.model.vertex.formats.quad.QuadVertexSink;

/** Writes everything to two places, for example for the shine of enchanted armor. */
public class DoubleQuadVertexWriter implements QuadVertexSink {
    private final QuadVertexSink first, second;

    public DoubleQuadVertexWriter(QuadVertexSink first, QuadVertexSink second) {
        this.first = first;
        this.second = second;
    }

    @Override
    public void ensureCapacity(int count) {
        this.first.ensureCapacity(count);
        this.second.ensureCapacity(count);
    }

    @Override
    public void writeQuad(float x, float y, float z, int color, float u, float v, int light, int overlay, int normal) {
        this.first.writeQuad(x, y, z, color, u, v, light, overlay, normal);
        this.second.writeQuad(x, y, z, color, u, v, light, overlay, normal);
    }

    @Override
    public void flush() {
        this.first.flush();
        this.second.flush();
    }
}
