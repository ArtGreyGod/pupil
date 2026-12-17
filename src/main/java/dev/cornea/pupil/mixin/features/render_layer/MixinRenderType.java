package dev.cornea.pupil.mixin.features.render_layer;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

/**
 * Vanilla creates a new object with twenty others inside for every model it draws, only to look up the one that it
 * created the first time. Remember that one directly. These methods always return the same object for the same texture.
 */
@Mixin(RenderType.class)
public class MixinRenderType {
    @Unique
    private static final Map<String, Map<ResourceLocation, RenderType>> TYPES_BY_METHOD = new HashMap<>();

    @Unique
    private static final String ONE_TEXTURE = "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;";

    @Inject(method = {
            "armorCutoutNoCull", "entitySolid", "entityCutout", "entityCutoutNoCull" + ONE_TEXTURE, "entityCutoutNoCullZOffset" + ONE_TEXTURE,
            "itemEntityTranslucentCull", "entityTranslucentCull", "entityTranslucent" + ONE_TEXTURE, "entitySmoothCutout", "entityDecal",
            "entityNoOutline", "entityShadow", "eyes"
    }, at = @At("HEAD"), cancellable = true)
    private static void pupil$getKnownType(ResourceLocation texture, CallbackInfoReturnable<RenderType> cir) {
        Map<ResourceLocation, RenderType> types = TYPES_BY_METHOD.get(cir.getId());
        RenderType type = types == null ? null : types.get(texture);

        if (type != null) {
            cir.setReturnValue(type);
        }
    }

    @Inject(method = {
            "armorCutoutNoCull", "entitySolid", "entityCutout", "entityCutoutNoCull" + ONE_TEXTURE, "entityCutoutNoCullZOffset" + ONE_TEXTURE,
            "itemEntityTranslucentCull", "entityTranslucentCull", "entityTranslucent" + ONE_TEXTURE, "entitySmoothCutout", "entityDecal",
            "entityNoOutline", "entityShadow", "eyes"
    }, at = @At("RETURN"))
    private static void pupil$rememberType(ResourceLocation texture, CallbackInfoReturnable<RenderType> cir) {
        TYPES_BY_METHOD.computeIfAbsent(cir.getId(), method -> new HashMap<>()).put(texture, cir.getReturnValue());
    }
}
