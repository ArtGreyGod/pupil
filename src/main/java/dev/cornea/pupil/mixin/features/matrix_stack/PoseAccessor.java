package dev.cornea.pupil.mixin.features.matrix_stack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PoseStack.Pose.class)
public interface PoseAccessor {
    @Invoker("<init>")
    static PoseStack.Pose create(Matrix4f pose, Matrix3f normal) {
        throw new AssertionError();
    }
}
