package dev.cornea.pupil.mixin.features.framebuffer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.cornea.pupil.client.render.FramePresentation;
import dev.cornea.pupil.client.util.WindowResolutionExt;
import net.minecraft.client.Minecraft;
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

    /** Clears the window at the start of the frame. The finished picture covers all of it, so that's a waste of time if it's copied. */
    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(IZ)V", ordinal = 0))
    private void skipClearingWindow(int mask, boolean checkError) {
        if (!FramePresentation.shouldCopy()) {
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
