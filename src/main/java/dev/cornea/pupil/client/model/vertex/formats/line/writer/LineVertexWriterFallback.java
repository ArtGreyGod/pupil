package dev.cornea.pupil.client.model.vertex.formats.line.writer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cornea.pupil.client.model.vertex.fallback.VertexWriterFallback;
import dev.cornea.pupil.client.model.vertex.formats.line.LineVertexSink;
import dev.cornea.pupil.client.util.color.ColorABGR;

public class LineVertexWriterFallback extends VertexWriterFallback implements LineVertexSink {
    public LineVertexWriterFallback(VertexConsumer consumer) {
        super(consumer);
    }

    @Override
    public void vertexLine(float x, float y, float z, int color) {
        VertexConsumer consumer = this.consumer;
        consumer.vertex(x, y, z);
        consumer.color(ColorABGR.unpackRed(color), ColorABGR.unpackGreen(color), ColorABGR.unpackBlue(color), ColorABGR.unpackAlpha(color));
        consumer.endVertex();
    }
}
