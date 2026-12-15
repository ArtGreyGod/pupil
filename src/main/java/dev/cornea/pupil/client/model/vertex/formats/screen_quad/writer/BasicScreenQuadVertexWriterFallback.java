package dev.cornea.pupil.client.model.vertex.formats.screen_quad.writer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cornea.pupil.client.model.vertex.fallback.VertexWriterFallback;
import dev.cornea.pupil.client.model.vertex.formats.screen_quad.BasicScreenQuadVertexSink;
import dev.cornea.pupil.client.util.color.ColorABGR;

public class BasicScreenQuadVertexWriterFallback extends VertexWriterFallback implements BasicScreenQuadVertexSink {
    public BasicScreenQuadVertexWriterFallback(VertexConsumer consumer) {
        super(consumer);
    }

    @Override
    public void writeQuad(float x, float y, float z, int color) {
        VertexConsumer consumer = this.consumer;
        consumer.vertex(x, y, z);
        consumer.color(ColorABGR.unpackRed(color), ColorABGR.unpackGreen(color), ColorABGR.unpackBlue(color), ColorABGR.unpackAlpha(color));
        consumer.endVertex();
    }
}
