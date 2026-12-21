package dev.cornea.pupil.client.render.chunk.shader;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cornea.glcore.gl.GlCoreContext;
import dev.cornea.glcore.state.GlCoreState;
import dev.cornea.pupil.client.gl.device.RenderDevice;
import dev.cornea.pupil.client.gl.shader.GlProgram;
import dev.cornea.pupil.client.render.GameRendererContext;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.system.MemoryStack;

import java.util.function.Function;

/**
 * A forward-rendering shader program for chunks.
 */
public class ChunkProgram extends GlProgram {
    // Uniform variable binding indexes
    private final int uModelViewProjectionMatrix;
    private final int uModelScale;
    private final int uTextureScale;
    private final int uBlockTex;
    private final int uLightTex;
    private final int uAlphaCutoff;
    private final int uRegionOffset;

    // The fog shader component used by this program in order to setup the appropriate GL state
    private final ChunkShaderFogComponent fogShader;

    private boolean samplersInitialized;
    private float lastModelScale = Float.NaN;
    private float lastTextureScale = Float.NaN;
    private float lastAlphaCutoff = Float.NaN;

    protected ChunkProgram(RenderDevice owner, ResourceLocation name, int handle, Function<ChunkProgram, ChunkShaderFogComponent> fogShaderFunction) {
        super(owner, name, handle);

        this.uModelViewProjectionMatrix = this.getUniformLocation("u_ModelViewProjectionMatrix");

        this.uBlockTex = this.getUniformLocation("u_BlockTex");
        this.uLightTex = this.getUniformLocation("u_LightTex");
        this.uModelScale = this.getUniformLocation("u_ModelScale");
        this.uTextureScale = this.getUniformLocation("u_TextureScale");
        this.uRegionOffset = this.getUniformLocation("u_RegionOffset");
        this.uAlphaCutoff = GL20C.glGetUniformLocation(handle, "u_AlphaCutoff");

        this.fogShader = fogShaderFunction.apply(this);
    }

    /** Where the region that is drawn next starts, relative to the camera. */
    public void setRegionOffset(float x, float y, float z) {
        GL20C.glUniform3f(this.uRegionOffset, x, y, z);
    }

    public void setup(PoseStack matrixStack, float modelScale, float textureScale) {
        if (!this.samplersInitialized) {
            GL20C.glUniform1i(this.uBlockTex, 0);
            GL20C.glUniform1i(this.uLightTex, 2);
            this.samplersInitialized = true;
        }

        if (this.lastModelScale != modelScale) {
            GL20C.glUniform3f(this.uModelScale, modelScale, modelScale, modelScale);
            this.lastModelScale = modelScale;
        }
        if (this.lastTextureScale != textureScale) {
            GL20C.glUniform2f(this.uTextureScale, textureScale, textureScale);
            this.lastTextureScale = textureScale;
        }

        if (this.uAlphaCutoff >= 0) {
            GlCoreState state = GlCoreContext.get().state();
            float cutoff = state.alphaTestEnabled ? state.alphaTestRef : -1.0f;
            if (this.lastAlphaCutoff != cutoff) {
                GL20C.glUniform1f(this.uAlphaCutoff, cutoff);
                this.lastAlphaCutoff = cutoff;
            }
        }

        this.fogShader.setup();

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            GL20C.glUniformMatrix4fv(this.uModelViewProjectionMatrix, false,
                    GameRendererContext.getModelViewProjectionMatrix(matrixStack.last(), memoryStack));
        }
    }
}
