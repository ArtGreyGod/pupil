package dev.cornea.pupil.client.gl.array;

import dev.cornea.pupil.client.gl.GlObject;
import dev.cornea.pupil.client.gl.device.RenderDevice;
import org.lwjgl.opengl.GL30C;

public class GlVertexArray extends GlObject {
    public static final int NULL_ARRAY_ID = 0;

    public GlVertexArray(RenderDevice owner) {
        super(owner);

        this.setHandle(GL30C.glGenVertexArrays());
    }
}
