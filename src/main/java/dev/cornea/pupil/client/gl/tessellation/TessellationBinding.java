package dev.cornea.pupil.client.gl.tessellation;

import dev.cornea.pupil.client.gl.attribute.GlVertexAttribute;
import dev.cornea.pupil.client.gl.attribute.GlVertexAttributeBinding;
import dev.cornea.pupil.client.gl.attribute.GlVertexFormat;
import dev.cornea.pupil.client.gl.buffer.GlBuffer;

public class TessellationBinding {
    private final GlBuffer buffer;
    private final GlVertexAttributeBinding[] bindings;
    private final boolean instanced;

    public TessellationBinding(GlBuffer buffer, GlVertexAttributeBinding[] bindings, boolean instanced) {
        this.buffer = buffer;
        this.bindings = bindings;
        this.instanced = instanced;
    }

    public GlBuffer getBuffer() {
        return this.buffer;
    }

    public GlVertexAttributeBinding[] getAttributeBindings() {
        return this.bindings;
    }

    public boolean isInstanced() {
        return this.instanced;
    }
}
