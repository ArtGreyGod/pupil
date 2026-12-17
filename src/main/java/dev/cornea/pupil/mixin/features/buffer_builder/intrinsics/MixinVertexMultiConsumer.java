package dev.cornea.pupil.mixin.features.buffer_builder.intrinsics;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cornea.pupil.client.model.vertex.VanillaVertexTypes;
import dev.cornea.pupil.client.model.vertex.VertexDrain;
import dev.cornea.pupil.client.model.vertex.VertexSink;
import dev.cornea.pupil.client.model.vertex.formats.quad.writer.DoubleQuadVertexWriter;
import dev.cornea.pupil.client.model.vertex.type.VertexType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "com.mojang.blaze3d.vertex.VertexMultiConsumer$Double")
public abstract class MixinVertexMultiConsumer implements VertexDrain {
    @Shadow
    @Final
    private VertexConsumer first;

    @Shadow
    @Final
    private VertexConsumer second;

    @SuppressWarnings("unchecked")
    @Override
    public <T extends VertexSink> T createSink(VertexType<T> type) {
        if (type == VanillaVertexTypes.QUADS) {
            return (T) new DoubleQuadVertexWriter(VertexDrain.of(this.first).createSink(VanillaVertexTypes.QUADS),
                    VertexDrain.of(this.second).createSink(VanillaVertexTypes.QUADS));
        }

        return type.createFallbackWriter((VertexConsumer) this);
    }
}
