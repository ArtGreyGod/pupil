package dev.cornea.pupil.client.model.vertex;

import dev.cornea.pupil.client.model.vertex.formats.glyph.GlyphVertexSink;
import dev.cornea.pupil.client.model.vertex.formats.glyph.GlyphVertexType;
import dev.cornea.pupil.client.model.vertex.formats.line.LineVertexSink;
import dev.cornea.pupil.client.model.vertex.formats.line.LineVertexType;
import dev.cornea.pupil.client.model.vertex.formats.particle.ParticleVertexSink;
import dev.cornea.pupil.client.model.vertex.formats.particle.ParticleVertexType;
import dev.cornea.pupil.client.model.vertex.formats.quad.QuadVertexSink;
import dev.cornea.pupil.client.model.vertex.formats.quad.QuadVertexType;
import dev.cornea.pupil.client.model.vertex.formats.screen_quad.BasicScreenQuadVertexSink;
import dev.cornea.pupil.client.model.vertex.formats.screen_quad.BasicScreenQuadVertexType;
import dev.cornea.pupil.client.model.vertex.type.VanillaVertexType;

public class VanillaVertexTypes {
    public static final VanillaVertexType<QuadVertexSink> QUADS = new QuadVertexType();
    public static final VanillaVertexType<LineVertexSink> LINES = new LineVertexType();
    public static final VanillaVertexType<GlyphVertexSink> GLYPHS = new GlyphVertexType();
    public static final VanillaVertexType<ParticleVertexSink> PARTICLES = new ParticleVertexType();
    public static final VanillaVertexType<BasicScreenQuadVertexSink> BASIC_SCREEN_QUADS = new BasicScreenQuadVertexType();
}
