/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.mixin.features.chunk_rendering;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import net.minecraft.world.level.lighting.DynamicGraphMinFixedPoint;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.LongPredicate;

/**
 * Avoids scanning the entire hash table backing array (and allocating a temporary list) in {@code removeIf} when no
 * lighting nodes are queued.
 */
@Mixin(DynamicGraphMinFixedPoint.class)
public class MixinDynamicGraphMinFixedPoint {
    @Shadow
    @Final
    private Long2ByteMap computedLevels;

    @Inject(method = "removeIf", at = @At("HEAD"), cancellable = true)
    private void pupil$skipEmptyRemoveIf(LongPredicate predicate, CallbackInfo ci) {
        if (this.computedLevels.isEmpty()) {
            ci.cancel();
        }
    }
}
