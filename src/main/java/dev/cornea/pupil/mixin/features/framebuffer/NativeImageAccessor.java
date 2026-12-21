/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.mixin.features.framebuffer;

import com.mojang.blaze3d.platform.NativeImage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(NativeImage.class)
public interface NativeImageAccessor {
    @Accessor("pixels")
    long pupil$getPixels();
}
