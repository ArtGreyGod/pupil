package dev.cornea.pupil.client.gl.tessellation;

import dev.cornea.glcore.gl.GlCoreContext;
import dev.cornea.pupil.client.gl.array.GlVertexArray;
import dev.cornea.pupil.client.gl.device.CommandList;
import org.lwjgl.opengl.GL15C;

public class GlVertexArrayTessellation extends GlAbstractTessellation {
    private final GlVertexArray array;

    public GlVertexArrayTessellation(GlVertexArray array, GlPrimitiveType primitiveType, TessellationBinding[] bindings) {
        super(primitiveType, bindings);

        this.array = array;
    }

    public void init(CommandList commandList) {
        this.bind(commandList);
        this.bindAttributes(commandList);
        if (this.primitiveType == GlPrimitiveType.QUADS) {
            GL15C.glBindBuffer(GL15C.GL_ELEMENT_ARRAY_BUFFER, GlCoreContext.get().quadIndexBuffer().getEboId());
        }
        this.unbind(commandList);
    }

    @Override
    public void delete(CommandList commandList) {
        commandList.deleteVertexArray(this.array);
    }

    @Override
    public void bind(CommandList commandList) {
        commandList.bindVertexArray(this.array);
    }

    @Override
    public void unbind(CommandList commandList) {
        commandList.unbindVertexArray();
    }
}
