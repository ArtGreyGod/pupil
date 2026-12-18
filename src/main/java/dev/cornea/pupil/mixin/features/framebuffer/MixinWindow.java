/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.mixin.features.framebuffer;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.WindowEventHandler;
import dev.cornea.pupil.client.util.WindowResolutionExt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.lwjgl.glfw.GLFW;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the player's chosen render resolution in windowed mode (for example when filling or maximizing the window on
 * macOS or Windows) instead of locking the framebuffer to the screen's native resolution.
 */
@Mixin(Window.class)
public abstract class MixinWindow implements WindowResolutionExt {
    @Shadow
    @Final
    private WindowEventHandler eventHandler;

    @Shadow
    @Final
    private long window;

    @Shadow
    private boolean fullscreen;

    @Shadow
    private int framebufferWidth;

    @Shadow
    private int framebufferHeight;

    @Unique
    private int pupil$actualFramebufferWidth;

    @Unique
    private int pupil$actualFramebufferHeight;

    @Unique
    private void pupil$applyRenderResolution() {
        if (this.pupil$actualFramebufferWidth <= 0 || this.pupil$actualFramebufferHeight <= 0) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        Options options = client != null ? client.options : null;

        if (!this.fullscreen && options != null && options.overrideWidth > 0 && options.overrideHeight > 0) {
            this.framebufferWidth = options.overrideWidth;
            this.framebufferHeight = options.overrideHeight;
        } else {
            this.framebufferWidth = this.pupil$actualFramebufferWidth;
            this.framebufferHeight = this.pupil$actualFramebufferHeight;
        }
    }

    @Inject(method = "refreshFramebufferSize", at = @At("RETURN"))
    private void pupil$captureRefreshFramebufferSize(CallbackInfo ci) {
        this.pupil$actualFramebufferWidth = this.framebufferWidth;
        this.pupil$actualFramebufferHeight = this.framebufferHeight;
        this.pupil$applyRenderResolution();
    }

    @Inject(method = "onFramebufferResize", at = @At(value = "FIELD", target = "Lcom/mojang/blaze3d/platform/Window;framebufferHeight:I", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void pupil$captureFramebufferResize(long window, int width, int height, CallbackInfo ci) {
        this.pupil$actualFramebufferWidth = this.framebufferWidth;
        this.pupil$actualFramebufferHeight = this.framebufferHeight;
        this.pupil$applyRenderResolution();
    }

    @Inject(method = "setMode", at = @At("RETURN"))
    private void pupil$afterSetMode(CallbackInfo ci) {
        int[] w = new int[1];
        int[] h = new int[1];
        GLFW.glfwGetFramebufferSize(this.window, w, h);

        if (w[0] > 0 && h[0] > 0) {
            this.pupil$actualFramebufferWidth = w[0];
            this.pupil$actualFramebufferHeight = h[0];
        }

        this.pupil$applyRenderResolution();
    }

    @Override
    public int pupil$getActualFramebufferWidth() {
        return this.pupil$actualFramebufferWidth > 0 ? this.pupil$actualFramebufferWidth : this.framebufferWidth;
    }

    @Override
    public int pupil$getActualFramebufferHeight() {
        return this.pupil$actualFramebufferHeight > 0 ? this.pupil$actualFramebufferHeight : this.framebufferHeight;
    }

    @Override
    public void pupil$updateRenderResolution() {
        int oldWidth = this.framebufferWidth;
        int oldHeight = this.framebufferHeight;
        this.pupil$applyRenderResolution();

        if (this.framebufferWidth != oldWidth || this.framebufferHeight != oldHeight) {
            this.eventHandler.resizeDisplay();
        }
    }
}
