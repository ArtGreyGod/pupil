package dev.cornea.pupil.mixin.features.framebuffer;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Minecraft.class)
public class MixinMinecraftClient {
    /** Clears the window at the start of the frame. The finished picture covers all of it, so that's a waste of time. */
    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(IZ)V", ordinal = 0))
    private void skipClearingWindow(int mask, boolean checkError) {
    }
}
