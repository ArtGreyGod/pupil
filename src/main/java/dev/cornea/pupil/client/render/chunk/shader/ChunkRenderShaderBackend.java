package dev.cornea.pupil.client.render.chunk.shader;

import dev.cornea.pupil.client.gl.attribute.GlVertexFormat;
import dev.cornea.pupil.client.gl.shader.GlProgram;
import dev.cornea.pupil.client.gl.shader.GlShader;
import dev.cornea.pupil.client.gl.device.RenderDevice;
import dev.cornea.pupil.client.gl.shader.ShaderLoader;
import dev.cornea.pupil.client.gl.shader.ShaderType;
import dev.cornea.pupil.client.gl.compat.LegacyFogHelper;
import dev.cornea.pupil.client.model.vertex.type.ChunkVertexType;
import dev.cornea.pupil.client.render.chunk.ChunkGraphicsState;
import dev.cornea.pupil.client.render.chunk.ChunkRenderBackend;
import dev.cornea.pupil.client.render.chunk.format.ChunkMeshAttribute;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.cornea.glcore.gl.GlCoreContext;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

public abstract class ChunkRenderShaderBackend<T extends ChunkGraphicsState>
        implements ChunkRenderBackend<T> {
    private final EnumMap<ChunkFogMode, ChunkProgram> opaquePrograms = new EnumMap<>(ChunkFogMode.class);
    private final EnumMap<ChunkFogMode, ChunkProgram> alphaTestPrograms = new EnumMap<>(ChunkFogMode.class);

    protected final ChunkVertexType vertexType;
    protected final GlVertexFormat<ChunkMeshAttribute> vertexFormat;

    protected ChunkProgram activeProgram;

    public ChunkRenderShaderBackend(ChunkVertexType vertexType) {
        this.vertexType = vertexType;
        this.vertexFormat = vertexType.getCustomVertexFormat();
    }

    private ChunkProgram createShader(RenderDevice device, ChunkFogMode fogMode, boolean alphaTest) {
        List<String> defines = new ArrayList<>(fogMode.getDefines());

        if (alphaTest) {
            defines.add("USE_ALPHA_TEST");
        }

        GlShader vertShader = ShaderLoader.loadShader(device, ShaderType.VERTEX,
                new ResourceLocation("pupil", "chunk.v.glsl"), defines);

        GlShader fragShader = null;
        try {
            fragShader = ShaderLoader.loadShader(device, ShaderType.FRAGMENT,
                    new ResourceLocation("pupil", "chunk.f.glsl"), defines);
            return GlProgram.builder(new ResourceLocation("pupil", "chunk_shader"))
                    .attachShader(vertShader)
                    .attachShader(fragShader)
                    .bindAttribute("a_Pos", ChunkShaderBindingPoints.POSITION)
                    .bindAttribute("a_Color", ChunkShaderBindingPoints.COLOR)
                    .bindAttribute("a_TexCoord", ChunkShaderBindingPoints.TEX_COORD)
                    .bindAttribute("a_LightCoord", ChunkShaderBindingPoints.LIGHT_COORD)
                    .build((program, name) -> new ChunkProgram(device, program, name, fogMode.getFactory()));
        } finally {
            vertShader.delete();
            if (fragShader != null) {
                fragShader.delete();
            }
        }
    }

    @Override
    public final void createShaders(RenderDevice device) {
        for (ChunkFogMode fogMode : ChunkFogMode.values()) {
            // A shader that can discard pixels keeps the graphics card from skipping the ones that are hidden behind
            // others. Most blocks don't need it, and that makes a big difference on tile-based ones, like Apple's.
            this.opaquePrograms.put(fogMode, this.createShader(device, fogMode, false));
            this.alphaTestPrograms.put(fogMode, this.createShader(device, fogMode, true));
        }
    }

    @Override
    public void begin(PoseStack matrixStack) {
        this.activeProgram = (GlCoreContext.get().state().alphaTestEnabled ? this.alphaTestPrograms : this.opaquePrograms).get(LegacyFogHelper.getFogMode());
        this.activeProgram.bind();
        this.activeProgram.setup(matrixStack, this.vertexType.getModelScale(), this.vertexType.getTextureScale());
    }

    @Override
    public void end(PoseStack matrixStack) {
        this.activeProgram.unbind();
        this.activeProgram = null;
    }

    @Override
    public void delete() {
        this.opaquePrograms.values().forEach(ChunkProgram::delete);
        this.alphaTestPrograms.values().forEach(ChunkProgram::delete);
    }

    @Override
    public ChunkVertexType getVertexType() {
        return this.vertexType;
    }
}
