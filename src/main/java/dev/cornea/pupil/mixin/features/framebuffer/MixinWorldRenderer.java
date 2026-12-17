package dev.cornea.pupil.mixin.features.framebuffer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The outlines of glowing entities are drawn into a picture of their own, which then covers the screen. Vanilla clears
 * and draws it in every frame, even if nothing glows. Besides the work itself, changing to another picture in the middle
 * of the frame is slow on graphics cards that work in tiles.
 */
@Mixin(LevelRenderer.class)
public class MixinWorldRenderer {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private RenderTarget entityTarget;

    /** Whether something glows in this frame. */
    @Unique
    private boolean hasOutlines;

    @Redirect(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;shouldShowEntityOutlines()Z", ordinal = 0))
    private boolean clearOutlinesLater(LevelRenderer renderer) {
        this.hasOutlines = false;
        return false;
    }

    /** Only called for entities that glow. */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/OutlineBufferSource;setColor(IIII)V"))
    private void clearOutlines(CallbackInfo ci) {
        if (!this.hasOutlines) {
            this.hasOutlines = true;
            this.entityTarget.clear(Minecraft.ON_OSX);
            this.minecraft.getMainRenderTarget().bindWrite(false);
        }
    }

    @Inject(method = "doEntityOutline", at = @At("HEAD"), cancellable = true)
    private void skipEmptyOutlines(CallbackInfo ci) {
        if (!this.hasOutlines) {
            ci.cancel();
        }
    }
}
