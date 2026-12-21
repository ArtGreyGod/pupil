/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.model.vertex.formats.quad.writer;

import dev.cornea.pupil.client.model.vertex.formats.quad.PositionTextureQuadVertexType;
import dev.cornea.pupil.client.model.vertex.formats.quad.QuadVertexSink;

/** Writes everything to two places, for example for the shine of enchanted armor. */
public final class DoubleQuadVertexWriter implements QuadVertexSink {
    private final QuadVertexSink first, second;
    private final PositionTextureQuadVertexType.Unsafe fastFirst;
    private final QuadVertexBufferWriterUnsafe fastSecond;

    public DoubleQuadVertexWriter(QuadVertexSink first, QuadVertexSink second) {
        this.first = first;
        this.second = second;
        if (first instanceof PositionTextureQuadVertexType.Unsafe && second instanceof QuadVertexBufferWriterUnsafe) {
            this.fastFirst = (PositionTextureQuadVertexType.Unsafe) first;
            this.fastSecond = (QuadVertexBufferWriterUnsafe) second;
        } else {
            this.fastFirst = null;
            this.fastSecond = null;
        }
    }

    @Override
    public void ensureCapacity(int count) {
        if (this.fastFirst != null) {
            this.fastFirst.ensureCapacity(count);
            this.fastSecond.ensureCapacity(count);
        } else {
            this.first.ensureCapacity(count);
            this.second.ensureCapacity(count);
        }
    }

    @Override
    public void writeQuad(float x, float y, float z, int color, float u, float v, int light, int overlay, int normal) {
        if (this.fastFirst != null) {
            this.fastFirst.writeQuad(x, y, z, color, u, v, light, overlay, normal);
            this.fastSecond.writeQuad(x, y, z, color, u, v, light, overlay, normal);
        } else {
            this.first.writeQuad(x, y, z, color, u, v, light, overlay, normal);
            this.second.writeQuad(x, y, z, color, u, v, light, overlay, normal);
        }
    }

    @Override
    public void flush() {
        if (this.fastFirst != null) {
            this.fastFirst.flush();
            this.fastSecond.flush();
        } else {
            this.first.flush();
            this.second.flush();
        }
    }
}
