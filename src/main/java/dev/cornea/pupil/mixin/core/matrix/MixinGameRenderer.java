package dev.cornea.pupil.mixin.core.matrix;

import com.mojang.math.Matrix4f;
import dev.cornea.pupil.client.render.GameRendererContext;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class MixinGameRenderer {
    @Inject(method = "resetProjectionMatrix", at = @At("HEAD"))
    public void captureProjectionMatrix(Matrix4f matrix, CallbackInfo ci) {
        GameRendererContext.captureProjectionMatrix(matrix);
    }
}
