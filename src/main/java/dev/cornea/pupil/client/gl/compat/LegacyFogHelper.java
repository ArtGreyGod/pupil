package dev.cornea.pupil.client.gl.compat;

import dev.cornea.glcore.gl.GlCoreContext;
import dev.cornea.glcore.state.GlCoreState;
import dev.cornea.pupil.client.render.chunk.shader.ChunkFogMode;
import net.minecraft.util.Mth;

import java.nio.FloatBuffer;

/**
 * Extracts active fog parameters from Cornea Core GL emulated fixed-function state.
 */
public class LegacyFogHelper {
    private static final float FAR_PLANE_THRESHOLD_EXP = (float) Math.log(1.0f / 0.0019f);
    private static final float FAR_PLANE_THRESHOLD_EXP2 = Mth.sqrt(FAR_PLANE_THRESHOLD_EXP);

    public static float getFogEnd() {
        return GlCoreContext.get().state().fogEnd;
    }

    public static float getFogStart() {
        return GlCoreContext.get().state().fogStart;
    }

    public static float getFogDensity() {
        return GlCoreContext.get().state().fogDensity;
    }

    /**
     * Retrieves the current fog mode from the emulated fixed-function pipeline state.
     */
    public static ChunkFogMode getFogMode() {
        GlCoreState state = GlCoreContext.get().state();

        if (!state.fogEnabled) {
            return ChunkFogMode.NONE;
        }

        switch (state.fogMode) {
            case GlCoreState.GL_EXP2:
            case GlCoreState.GL_EXP:
                return ChunkFogMode.EXP2;
            case GlCoreState.GL_LINEAR:
                return ChunkFogMode.LINEAR;
            default:
                return ChunkFogMode.NONE;
        }
    }

    public static float getFogCutoff() {
        GlCoreState state = GlCoreContext.get().state();

        switch (state.fogMode) {
            case GlCoreState.GL_LINEAR:
                return state.fogEnd;
            case GlCoreState.GL_EXP:
                return FAR_PLANE_THRESHOLD_EXP / state.fogDensity;
            case GlCoreState.GL_EXP2:
                return FAR_PLANE_THRESHOLD_EXP2 / state.fogDensity;
            default:
                return 0.0f;
        }
    }

    public static void getFogColor(FloatBuffer buf) {
        float[] color = GlCoreContext.get().state().fogColor;
        buf.put(0, color[0]);
        buf.put(1, color[1]);
        buf.put(2, color[2]);
        buf.put(3, color[3]);
    }
}
