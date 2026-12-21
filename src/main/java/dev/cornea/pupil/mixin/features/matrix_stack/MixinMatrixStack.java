package dev.cornea.pupil.mixin.features.matrix_stack;

import dev.cornea.pupil.client.util.math.Matrix3fExtended;
import dev.cornea.pupil.client.util.math.Matrix4fExtended;
import dev.cornea.pupil.client.util.math.MatrixUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Quaternion;
import java.util.ArrayDeque;
import java.util.Deque;

@Mixin(PoseStack.class)
public class MixinMatrixStack {
    @Unique
    private static final int MAX_SHARED_POOL = 256;
    @Unique
    private static final ArrayDeque<PoseStack.Pose> SHARED_POOL = new ArrayDeque<>();

    @Shadow
    @Final
    private Deque<PoseStack.Pose> poseStack;

    /** Poses that were taken off the stack, to use them again instead of making new ones. */
    @Unique
    private final Deque<PoseStack.Pose> unusedPoses = new ArrayDeque<>();

    /**
     * @reason Use poses again, models need several of them per part and frame
     * @author Cornea Contributors
     */
    @Overwrite
    public void pushPose() {
        PoseStack.Pose last = this.poseStack.getLast();
        boolean onRender = RenderSystem.isOnRenderThread();
        PoseStack.Pose pose = onRender ? SHARED_POOL.pollLast() : this.unusedPoses.pollLast();

        if (pose == null) {
            pose = PoseAccessor.create(last.pose().copy(), last.normal().copy());
        } else {
            MatrixUtil.getExtendedMatrix(pose.pose()).copyFrom(last.pose());
            pose.normal().load(last.normal());
        }

        this.poseStack.addLast(pose);
    }

    /**
     * @reason See above
     * @author Cornea Contributors
     */
    @Overwrite
    public void popPose() {
        PoseStack.Pose pose = this.poseStack.removeLast();
        if (RenderSystem.isOnRenderThread()) {
            if (SHARED_POOL.size() < MAX_SHARED_POOL) {
                SHARED_POOL.addLast(pose);
            }
        } else {
            this.unusedPoses.addLast(pose);
        }
    }

    /**
     * @reason Use our faster specialized function
     * @author JellySquid
     */
    @Overwrite
    public void translate(double x, double y, double z) {
        PoseStack.Pose entry = this.poseStack.getLast();

        Matrix4fExtended mat = MatrixUtil.getExtendedMatrix(entry.pose());
        mat.translate((float) x, (float) y, (float) z);
    }

    /**
     * @reason Use our faster specialized function
     * @author JellySquid
     */
    @Overwrite
    public void mulPose(Quaternion q) {
        PoseStack.Pose entry = this.poseStack.getLast();

        Matrix4fExtended mat4 = MatrixUtil.getExtendedMatrix(entry.pose());
        mat4.rotate(q);

        Matrix3fExtended mat3 = MatrixUtil.getExtendedMatrix(entry.normal());
        mat3.rotate(q);
    }
}
