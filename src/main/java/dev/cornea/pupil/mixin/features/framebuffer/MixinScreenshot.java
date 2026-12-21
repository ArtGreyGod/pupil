/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.mixin.features.framebuffer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Screenshot;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screenshot.class)
public class MixinScreenshot {
    /** Vanilla reads from colorTextureId via glGetTexImage, which is invalid when rendering directly into FBO 0. */
    @Inject(method = "takeScreenshot", at = @At("HEAD"), cancellable = true)
    private static void pupil$readDirectBackbuffer(int width, int height, RenderTarget target, CallbackInfoReturnable<NativeImage> cir) {
        if (target.frameBufferId != 0) {
            return;
        }

        int w = target.width;
        int h = target.height;
        NativeImage image = new NativeImage(w, h, false);
        long pixels = ((NativeImageAccessor) (Object) image).pupil$getPixels();

        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, 0);
        GL11C.glReadBuffer(GL11C.GL_BACK);
        GL11C.glPixelStorei(GL11C.GL_PACK_ALIGNMENT, 1);
        GL11C.glReadPixels(0, 0, w, h, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, pixels);
        GL11C.glPixelStorei(GL11C.GL_PACK_ALIGNMENT, 4);

        // Match NativeImage.downloadTexture(0, true): force opaque alpha in RGBA pixel order.
        int pixelCount = w * h;
        for (int i = 0; i < pixelCount; i++) {
            MemoryUtil.memPutByte(pixels + ((long) i << 2) + 3L, (byte) 0xFF);
        }

        image.flipY();
        cir.setReturnValue(image);
    }
}
