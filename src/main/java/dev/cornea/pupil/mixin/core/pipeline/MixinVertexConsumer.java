package dev.cornea.pupil.mixin.core.pipeline;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cornea.pupil.client.model.vertex.VertexDrain;
import dev.cornea.pupil.client.model.vertex.VertexSink;
import dev.cornea.pupil.client.model.vertex.type.VertexType;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(VertexConsumer.class)
public interface MixinVertexConsumer extends VertexDrain {
    @Override
    default <T extends VertexSink> T createSink(VertexType<T> factory) {
        return factory.createFallbackWriter((VertexConsumer) this);
    }
}
