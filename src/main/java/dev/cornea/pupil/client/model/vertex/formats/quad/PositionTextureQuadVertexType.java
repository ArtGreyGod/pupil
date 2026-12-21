/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.model.vertex.formats.quad;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cornea.pupil.client.gl.attribute.BufferVertexFormat;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferView;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferWriterNio;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferWriterUnsafe;
import dev.cornea.pupil.client.model.vertex.formats.quad.writer.QuadVertexWriterFallback;
import dev.cornea.pupil.client.model.vertex.type.BlittableVertexType;

/** For models that are drawn without colors and light, which is how the shine of enchanted things works. */
public class PositionTextureQuadVertexType implements BlittableVertexType<QuadVertexSink> {
    public static final PositionTextureQuadVertexType INSTANCE = new PositionTextureQuadVertexType();

    @Override
    public QuadVertexSink createFallbackWriter(VertexConsumer consumer) {
        return new QuadVertexWriterFallback(consumer);
    }

    @Override
    public QuadVertexSink createBufferWriter(VertexBufferView buffer, boolean direct) {
        return direct ? new Unsafe(buffer) : new Nio(buffer);
    }

    @Override
    public BufferVertexFormat getBufferVertexFormat() {
        return BufferVertexFormat.from(DefaultVertexFormat.POSITION_TEX);
    }

    @Override
    public BlittableVertexType<QuadVertexSink> asBlittable() {
        return this;
    }

    public static final class Unsafe extends VertexBufferWriterUnsafe implements QuadVertexSink {
        Unsafe(VertexBufferView buffer) {
            super(buffer, INSTANCE);
        }

        @Override
        public void writeQuad(float x, float y, float z, int color, float u, float v, int light, int overlay, int normal) {
            long i = this.writePointer;

            UNSAFE.putFloat(i, x);
            UNSAFE.putFloat(i + 4, y);
            UNSAFE.putFloat(i + 8, z);
            UNSAFE.putFloat(i + 12, u);
            UNSAFE.putFloat(i + 16, v);

            this.advance();
        }
    }

    private static class Nio extends VertexBufferWriterNio implements QuadVertexSink {
        Nio(VertexBufferView buffer) {
            super(buffer, INSTANCE);
        }

        @Override
        public void writeQuad(float x, float y, float z, int color, float u, float v, int light, int overlay, int normal) {
            int i = this.writeOffset;

            this.byteBuffer.putFloat(i, x);
            this.byteBuffer.putFloat(i + 4, y);
            this.byteBuffer.putFloat(i + 8, z);
            this.byteBuffer.putFloat(i + 12, u);
            this.byteBuffer.putFloat(i + 16, v);

            this.advance();
        }
    }
}
