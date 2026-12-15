package dev.cornea.pupil.client.gl.tessellation;

import dev.cornea.pupil.client.gl.attribute.GlVertexAttributeBinding;
import dev.cornea.pupil.client.gl.buffer.GlBufferTarget;
import dev.cornea.pupil.client.gl.device.CommandList;
import dev.cornea.pupil.client.gl.func.GlFunctions;
import org.lwjgl.opengl.GL20C;

public abstract class GlAbstractTessellation implements GlTessellation {
    protected final GlPrimitiveType primitiveType;
    protected final TessellationBinding[] bindings;

    protected GlAbstractTessellation(GlPrimitiveType primitiveType, TessellationBinding[] bindings) {
        this.primitiveType = primitiveType;
        this.bindings = bindings;
    }

    @Override
    public GlPrimitiveType getPrimitiveType() {
        return this.primitiveType;
    }

    protected void bindAttributes(CommandList commandList) {
        for (TessellationBinding binding : this.bindings) {
            commandList.bindBuffer(GlBufferTarget.ARRAY_BUFFER,  binding.getBuffer());

            for (GlVertexAttributeBinding attrib : binding.getAttributeBindings()) {
                GL20C.glVertexAttribPointer(attrib.getIndex(), attrib.getCount(), attrib.getFormat(), attrib.isNormalized(),
                        attrib.getStride(), attrib.getPointer());
                GL20C.glEnableVertexAttribArray(attrib.getIndex());

                if (binding.isInstanced()) {
                    GlFunctions.INSTANCED_ARRAY.glVertexAttribDivisor(attrib.getIndex(), 1);
                }
            }
        }
    }
}
