package dev.cornea.pupil.client.model.vertex.formats.particle.writer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cornea.pupil.client.model.vertex.fallback.VertexWriterFallback;
import dev.cornea.pupil.client.model.vertex.formats.particle.ParticleVertexSink;
import dev.cornea.pupil.client.util.color.ColorABGR;

public class ParticleVertexWriterFallback extends VertexWriterFallback implements ParticleVertexSink {
    public ParticleVertexWriterFallback(VertexConsumer consumer) {
        super(consumer);
    }

    @Override
    public void writeParticle(float x, float y, float z, float u, float v, int color, int light) {
        VertexConsumer consumer = this.consumer;
        consumer.vertex(x, y, z);
        consumer.uv(u, v);
        consumer.color(ColorABGR.unpackRed(color), ColorABGR.unpackGreen(color), ColorABGR.unpackBlue(color), ColorABGR.unpackAlpha(color));
        consumer.uv2(light);
        consumer.endVertex();
    }
}
