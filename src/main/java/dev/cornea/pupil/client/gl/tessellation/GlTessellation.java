package dev.cornea.pupil.client.gl.tessellation;

import dev.cornea.pupil.client.gl.device.CommandList;
import dev.cornea.pupil.client.gl.device.RenderDevice;

public interface GlTessellation {
    void delete(CommandList commandList);

    void bind(CommandList commandList);

    void unbind(CommandList commandList);

    GlPrimitiveType getPrimitiveType();
}
