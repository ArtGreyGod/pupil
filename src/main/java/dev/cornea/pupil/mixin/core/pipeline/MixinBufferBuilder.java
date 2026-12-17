package dev.cornea.pupil.mixin.core.pipeline;

import dev.cornea.pupil.client.gl.attribute.BufferVertexFormat;
import dev.cornea.pupil.client.model.vertex.VanillaVertexTypes;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferWriter;
import dev.cornea.pupil.client.model.vertex.type.VanillaVertexType;
import dev.cornea.pupil.client.model.vertex.VertexDrain;
import dev.cornea.pupil.client.model.vertex.VertexSink;
import dev.cornea.pupil.client.model.vertex.buffer.VertexBufferView;
import dev.cornea.pupil.client.model.vertex.type.BlittableVertexType;
import dev.cornea.pupil.client.model.vertex.formats.quad.PositionTextureQuadVertexType;
import dev.cornea.pupil.client.model.vertex.type.VertexType;
import dev.cornea.pupil.client.util.UnsafeUtil;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import com.mojang.blaze3d.platform.MemoryTracker;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;

@Mixin(BufferBuilder.class)
public abstract class MixinBufferBuilder implements VertexBufferView, VertexDrain {
    @Shadow
    private int nextElementByte;

    @Shadow
    private ByteBuffer buffer;

    @Shadow
    @Final
    private static Logger LOGGER;

    @Shadow
    private static int roundUp(int amount) {
        throw new UnsupportedOperationException();
    }

    @Shadow
    private VertexFormat format;

    @Shadow
    private int vertices;

    @Override
    public boolean ensureBufferCapacity(int bytes) {
        // Ensure that there is always space for 1 more vertex; see BufferBuilder.next()
        bytes += format.getVertexSize();

        if (this.nextElementByte + bytes <= this.buffer.capacity()) {
            return false;
        }

        int newSize = this.buffer.capacity() + roundUp(bytes);

        LOGGER.debug("Needed to grow BufferBuilder buffer: Old size {} bytes, new size {} bytes.", this.buffer.capacity(), newSize);

        this.buffer.position(0);

        ByteBuffer byteBuffer = MemoryTracker.createByteBuffer(newSize);
        byteBuffer.put(this.buffer);
        byteBuffer.rewind();

        this.buffer = byteBuffer;

        return true;
    }

    @Override
    public ByteBuffer getDirectBuffer() {
        return this.buffer;
    }

    @Override
    public int getWriterPosition() {
        return this.nextElementByte;
    }

    @Override
    public BufferVertexFormat getVertexFormat() {
        return BufferVertexFormat.from(this.format);
    }

    @Override
    public void flush(int vertexCount, BufferVertexFormat format) {
        if (BufferVertexFormat.from(this.format) != format) {
            throw new IllegalStateException("Mis-matched vertex format (expected: [" + format + "], currently using: [" + this.format + "])");
        }

        this.vertices += vertexCount;
        this.nextElementByte += vertexCount * format.getStride();
    }

    @Unique
    private VertexType<?> writerType;

    @Unique
    private VertexSink writer;

    @Override
    @SuppressWarnings("unchecked")
    public <T extends VertexSink> T createSink(VertexType<T> factory) {
        if (factory == VanillaVertexTypes.QUADS && this.format == DefaultVertexFormat.POSITION_TEX) {
            factory = (VertexType<T>) PositionTextureQuadVertexType.INSTANCE;
        }

        BlittableVertexType<T> blittable = factory.asBlittable();

        if (blittable != null && blittable.getBufferVertexFormat() == this.getVertexFormat())  {
            // Models ask for one for each of their parts. Only ours, since others might keep something between uses.
            if (!(blittable instanceof VanillaVertexType) && blittable != PositionTextureQuadVertexType.INSTANCE) {
                return blittable.createBufferWriter(this, UnsafeUtil.isAvailable());
            }

            if (this.writerType != blittable) {
                this.writer = blittable.createBufferWriter(this, UnsafeUtil.isAvailable());
                this.writerType = blittable;
            } else {
                ((VertexBufferWriter) this.writer).reset();
            }

            return (T) this.writer;
        }

        return factory.createFallbackWriter((VertexConsumer) this);
    }
}
