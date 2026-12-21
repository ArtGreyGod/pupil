package dev.cornea.pupil.mixin.features.framebuffer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.cornea.glcore.gl.GlCoreContext;
import dev.cornea.pupil.client.render.FramePresentation;
import dev.cornea.pupil.client.util.RenderTargetDirectExt;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderTarget.class)
public class MixinRenderTarget implements RenderTargetDirectExt {
    @Shadow
    public int frameBufferId;

    @Shadow
    public int viewWidth;

    @Shadow
    public int viewHeight;

    @Shadow
    public int filterMode;

    /** Windows could have a format that doesn't allow copying. It's always the same one, so try it once. */
    @Unique
    private static Boolean canCopy;

    @Unique
    private static Boolean canCopyDepthFromDefault;

    @Unique
    private boolean pupil$temporarilyLinear;

    @Unique
    private int pupil$offscreenFboId = -1;

    @Unique
    private boolean pupil$directToScreen;

    @Override
    public void pupil$setDirectToScreen(boolean direct) {
        if (direct && !this.pupil$directToScreen && this.frameBufferId > 0) {
            this.pupil$offscreenFboId = this.frameBufferId;
            this.frameBufferId = 0;
            this.pupil$directToScreen = true;
        } else if (!direct && this.pupil$directToScreen) {
            if (this.frameBufferId == 0 && this.pupil$offscreenFboId > 0) {
                this.frameBufferId = this.pupil$offscreenFboId;
            }
            this.pupil$directToScreen = false;
        }
    }

    @Override
    public boolean pupil$isDirectToScreen() {
        return this.pupil$directToScreen;
    }

    @Inject(method = "createBuffers", at = @At("RETURN"))
    private void pupil$captureOffscreenFbo(int width, int height, boolean checkError, CallbackInfo ci) {
        if (this.frameBufferId > 0) {
            this.pupil$offscreenFboId = this.frameBufferId;
            this.pupil$directToScreen = false;
        }
    }

    @Inject(method = "destroyBuffers", at = @At("HEAD"))
    private void pupil$restoreBeforeDestroy(CallbackInfo ci) {
        if (this.pupil$directToScreen && this.pupil$offscreenFboId > 0) {
            this.frameBufferId = this.pupil$offscreenFboId;
            this.pupil$directToScreen = false;
        }
        this.pupil$offscreenFboId = -1;
    }

    @Inject(method = "_resize", at = @At("HEAD"))
    private void pupil$restoreBeforeResize(int width, int height, boolean checkError, CallbackInfo ci) {
        if (this.pupil$directToScreen && this.pupil$offscreenFboId > 0) {
            this.frameBufferId = this.pupil$offscreenFboId;
            this.pupil$directToScreen = false;
        }
    }

    /** Some Windows drivers disallow blitting depth out of FBO 0 (e.g. for glowing entity outlines). */
    @Inject(method = "copyDepthFrom", at = @At("HEAD"))
    private void pupil$drainErrorsBeforeDepthCopy(RenderTarget other, CallbackInfo ci) {
        if (other.frameBufferId == 0 && canCopyDepthFromDefault == null) {
            while (GL11C.glGetError() != GL11C.GL_NO_ERROR) {
                // Not ours
            }
        }
    }

    @Inject(method = "copyDepthFrom", at = @At("RETURN"))
    private void pupil$checkDepthCopyFromDefault(RenderTarget other, CallbackInfo ci) {
        if (other.frameBufferId == 0 && canCopyDepthFromDefault == null) {
            if (GL11C.glGetError() == GL11C.GL_NO_ERROR) {
                canCopyDepthFromDefault = Boolean.TRUE;
            } else {
                canCopyDepthFromDefault = Boolean.FALSE;
                FramePresentation.setDirectAllowed(false);
            }
        }
    }

    /** Copies the finished picture to the window, or finishes immediately when rendered directly to FBO 0. */
    @Inject(method = "_blitToScreen", at = @At("HEAD"), cancellable = true)
    private void copyToScreen(int width, int height, boolean opaque, CallbackInfo ci) {
        if (!opaque) {
            return;
        }

        if (this.frameBufferId == 0) {
            pupil$applyPostBlitState(width, height);
            ci.cancel();
            return;
        }

        if (!FramePresentation.shouldCopy() || canCopy == Boolean.FALSE || GlCoreContext.get().state().boundDrawFramebuffer != 0) {
            return;
        }

        if (canCopy == null) {
            while (GL11C.glGetError() != GL11C.GL_NO_ERROR) {
                // Not ours
            }
        }

        boolean scaled = this.viewWidth != width || this.viewHeight != height;
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, this.frameBufferId);
        GL30C.glBlitFramebuffer(0, 0, this.viewWidth, this.viewHeight, 0, 0, width, height, GL11C.GL_COLOR_BUFFER_BIT, scaled ? GL11C.GL_LINEAR : GL11C.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, 0);

        if (canCopy == null) {
            canCopy = GL11C.glGetError() == GL11C.GL_NO_ERROR;

            if (!canCopy) {
                return;
            }
        }

        pupil$applyPostBlitState(width, height);
        ci.cancel();
    }

    @Unique
    private static void pupil$applyPostBlitState(int width, int height) {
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
    }

    /** Smoothly filters the color texture when vanilla _blitToScreen scales a custom render resolution (e.g. with shaders). */
    @Inject(method = "_blitToScreen", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindRead()V", shift = At.Shift.AFTER))
    private void pupil$useLinearWhenScaled(int width, int height, boolean opaque, CallbackInfo ci) {
        this.pupil$temporarilyLinear = opaque && (this.viewWidth != width || this.viewHeight != height) && this.filterMode != GL11C.GL_LINEAR;

        if (this.pupil$temporarilyLinear) {
            GlStateManager._texParameter(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_LINEAR);
            GlStateManager._texParameter(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_LINEAR);
        }
    }

    @Inject(method = "_blitToScreen", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;unbindRead()V"))
    private void pupil$restoreFilterMode(int width, int height, boolean opaque, CallbackInfo ci) {
        if (this.pupil$temporarilyLinear) {
            GlStateManager._texParameter(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, this.filterMode);
            GlStateManager._texParameter(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, this.filterMode);
            this.pupil$temporarilyLinear = false;
        }
    }
}
