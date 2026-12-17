package dev.cornea.pupil.mixin.features.framebuffer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.cornea.pupil.client.render.FramePresentation;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderTarget.class)
public class MixinRenderTarget {
    @Shadow
    public int frameBufferId;

    @Shadow
    public int viewWidth;

    @Shadow
    public int viewHeight;

    /** Windows could have a format that doesn't allow copying. It's always the same one, so try it once. */
    @Unique
    private static Boolean canCopy;

    /** Copies the finished picture to the window. Vanilla draws a rectangle with a texture instead. */
    @Inject(method = "_blitToScreen", at = @At("HEAD"), cancellable = true)
    private void copyToScreen(int width, int height, boolean opaque, CallbackInfo ci) {
        if (!opaque || !FramePresentation.shouldCopy() || canCopy == Boolean.FALSE || GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING) != 0) {
            return;
        }

        if (canCopy == null) {
            while (GL11C.glGetError() != GL11C.GL_NO_ERROR) {
                // Not ours
            }
        }

        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, this.frameBufferId);
        GL30C.glBlitFramebuffer(0, 0, this.viewWidth, this.viewHeight, 0, 0, width, height, GL11C.GL_COLOR_BUFFER_BIT, GL11C.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, 0);

        if (canCopy == null) {
            canCopy = GL11C.glGetError() == GL11C.GL_NO_ERROR;

            if (!canCopy) {
                return;
            }
        }

        // What vanilla leaves behind
        GlStateManager._colorMask(true, true, true, true);
        GlStateManager._depthMask(true);
        GlStateManager._disableDepthTest();
        GlStateManager._disableLighting();
        GlStateManager._disableAlphaTest();
        GlStateManager._disableBlend();
        GlStateManager._enableColorMaterial();
        GlStateManager._enableTexture();
        GlStateManager._viewport(0, 0, width, height);
        ci.cancel();
    }
}
