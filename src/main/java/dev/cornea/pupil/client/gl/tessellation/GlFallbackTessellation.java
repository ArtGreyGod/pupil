package dev.cornea.pupil.client.gl.tessellation;

import dev.cornea.pupil.client.gl.attribute.GlVertexAttributeBinding;
import dev.cornea.pupil.client.gl.device.CommandList;
import org.lwjgl.opengl.GL20C;

public class GlFallbackTessellation extends GlAbstractTessellation {
    public GlFallbackTessellation(GlPrimitiveType primitiveType, TessellationBinding[] bindings) {
        super(primitiveType, bindings);
    }

    @Override
    public void delete(CommandList commandList) {

    }

    @Override
    public void bind(CommandList commandList) {
        this.bindAttributes(commandList);
    }

    @Override
    public void unbind(CommandList commandList) {
        for (TessellationBinding binding : this.bindings) {
            for (GlVertexAttributeBinding attrib : binding.getAttributeBindings()) {
                GL20C.glDisableVertexAttribArray(attrib.getIndex());
            }
        }
    }
}
