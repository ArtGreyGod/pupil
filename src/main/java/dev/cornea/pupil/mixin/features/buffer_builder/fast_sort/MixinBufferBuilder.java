package dev.cornea.pupil.mixin.features.buffer_builder.fast_sort;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cornea.pupil.client.util.QuadSorter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.nio.ByteBuffer;

@Mixin(BufferBuilder.class)
public class MixinBufferBuilder {
    @Shadow
    private ByteBuffer buffer;

    @Shadow
    private int vertices;

    @Shadow
    private VertexFormat format;

    @Shadow
    private int totalRenderedBytes;

    @Unique
    private QuadSorter sorter;

    /**
     * @reason Faster, and doesn't allocate
     * @author Cornea Contributors
     */
    @Overwrite
    public void sortQuads(float cameraX, float cameraY, float cameraZ) {
        if (this.sorter == null) {
            this.sorter = new QuadSorter();
        }

        this.buffer.clear();
        this.sorter.sort(this.buffer, this.totalRenderedBytes, this.vertices / 4, this.format.getVertexSize(), cameraX, cameraY, cameraZ);
    }
}
