package dev.cornea.pupil.mixin.features.framebuffer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.cornea.pupil.client.render.FramePresentation;
import dev.cornea.pupil.client.util.RenderTargetDirectExt;
import dev.cornea.pupil.client.util.WindowResolutionExt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.opengl.GL30C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Minecraft.class)
public class MixinMinecraftClient {
    @Shadow
    @Final
    private Window window;

    @Shadow
    @Final
    private RenderTarget mainRenderTarget;

    @Shadow
    @Final
    public GameRenderer gameRenderer;

    /**
     * Switches mainRenderTarget directly to FBO 0 when shaders, Fabulous transparency, post-effects, and resolution
     * scaling are all inactive, avoiding a full-resolution glBlitFramebuffer copy every frame.
     */
    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(IZ)V", ordinal = 0))
    private void skipClearingWindow(int mask, boolean checkError) {
        WindowResolutionExt ext = (WindowResolutionExt) (Object) this.window;
        boolean direct = FramePresentation.shouldCopy()
                && FramePresentation.isDirectAllowed()
                && !Minecraft.useShaderTransparency()
                && this.gameRenderer.currentEffect() == null
                && this.mainRenderTarget.viewWidth == ext.pupil$getActualFramebufferWidth()
                && this.mainRenderTarget.viewHeight == ext.pupil$getActualFramebufferHeight();

        ((RenderTargetDirectExt) this.mainRenderTarget).pupil$setDirectToScreen(direct);

        if (direct) {
            GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
            RenderSystem.clear(mask, checkError);
        } else if (!FramePresentation.shouldCopy()) {
            RenderSystem.clear(mask, checkError);
        }
    }

    /** Scales the finished frame to the real OS window framebuffer when a custom windowed render resolution is active. */
    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen(II)V"))
    private void blitToActualFramebuffer(RenderTarget target, int width, int height) {
        WindowResolutionExt ext = (WindowResolutionExt) (Object) this.window;
        target.blitToScreen(ext.pupil$getActualFramebufferWidth(), ext.pupil$getActualFramebufferHeight());
    }
}
