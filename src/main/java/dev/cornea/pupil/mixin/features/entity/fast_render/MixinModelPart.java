package dev.cornea.pupil.mixin.features.entity.fast_render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import it.unimi.dsi.fastutil.objects.ObjectList;
import dev.cornea.pupil.client.model.ModelCuboidAccessor;
import dev.cornea.pupil.client.model.vertex.VanillaVertexTypes;
import dev.cornea.pupil.client.model.vertex.VertexDrain;
import dev.cornea.pupil.client.model.vertex.formats.quad.QuadVertexSink;
import dev.cornea.pupil.client.util.Norm3b;
import dev.cornea.pupil.client.util.color.ColorABGR;
import dev.cornea.pupil.client.util.math.Matrix3fExtended;
import dev.cornea.pupil.client.util.math.Matrix4fExtended;
import dev.cornea.pupil.client.util.math.MatrixUtil;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ModelPart.class)
public class MixinModelPart {
    private static final float NORM = 1.0F / 16.0F;

    @Shadow
    @Final
    private ObjectList<ModelPart.Cube> cubes;

    /**
     * @author JellySquid
     * @reason Use optimized vertex writer, avoid allocations, use quick matrix transformations
     */
    @Overwrite
    private void compile(PoseStack.Pose matrices, VertexConsumer vertexConsumer, int light, int overlay, float red, float green, float blue, float alpha) {
        int cubeCount = this.cubes.size();
        if (cubeCount == 0) {
            return;
        }

        Matrix3fExtended normalExt = MatrixUtil.getExtendedMatrix(matrices.normal());
        Matrix4fExtended modelExt = MatrixUtil.getExtendedMatrix(matrices.pose());

        float m00 = modelExt.m00(), m01 = modelExt.m01(), m02 = modelExt.m02(), m03 = modelExt.m03();
        float m10 = modelExt.m10(), m11 = modelExt.m11(), m12 = modelExt.m12(), m13 = modelExt.m13();
        float m20 = modelExt.m20(), m21 = modelExt.m21(), m22 = modelExt.m22(), m23 = modelExt.m23();

        float n00 = normalExt.m00(), n01 = normalExt.m01(), n02 = normalExt.m02();
        float n10 = normalExt.m10(), n11 = normalExt.m11(), n12 = normalExt.m12();
        float n20 = normalExt.m20(), n21 = normalExt.m21(), n22 = normalExt.m22();

        int normDown = Norm3b.pack(-n01, -n11, -n21);
        int normUp = Norm3b.pack(n01, n11, n21);
        int normNorth = Norm3b.pack(-n02, -n12, -n22);
        int normSouth = Norm3b.pack(n02, n12, n22);
        int normWest = Norm3b.pack(-n00, -n10, -n20);
        int normEast = Norm3b.pack(n00, n10, n20);

        QuadVertexSink drain = VertexDrain.of(vertexConsumer).createSink(VanillaVertexTypes.QUADS);
        drain.ensureCapacity(cubeCount * 6 * 4);

        int color = ColorABGR.pack(red, green, blue, alpha);

        for (int ci = 0; ci < cubeCount; ci++) {
            ModelCuboidAccessor acc = (ModelCuboidAccessor) this.cubes.get(ci);
            if (acc.pupil$isFastCube()) {
                float x0 = acc.pupil$x0(), y0 = acc.pupil$y0(), z0 = acc.pupil$z0();
                float dx = acc.pupil$dx(), dy = acc.pupil$dy(), dz = acc.pupil$dz();

                float p000x = m00 * x0 + m01 * y0 + m02 * z0 + m03;
                float p000y = m10 * x0 + m11 * y0 + m12 * z0 + m13;
                float p000z = m20 * x0 + m21 * y0 + m22 * z0 + m23;

                float axx = m00 * dx, axy = m10 * dx, axz = m20 * dx;
                float ayx = m01 * dy, ayy = m11 * dy, ayz = m21 * dy;
                float azx = m02 * dz, azy = m12 * dz, azz = m22 * dz;

                float p100x = p000x + axx, p100y = p000y + axy, p100z = p000z + axz;
                float p010x = p000x + ayx, p010y = p000y + ayy, p010z = p000z + ayz;
                float p110x = p100x + ayx, p110y = p100y + ayy, p110z = p100z + ayz;
                float p001x = p000x + azx, p001y = p000y + azy, p001z = p000z + azz;
                float p101x = p100x + azx, p101y = p100y + azy, p101z = p100z + azz;
                float p011x = p010x + azx, p011y = p010y + azy, p011z = p010z + azz;
                float p111x = p110x + azx, p111y = p110y + azy, p111z = p110z + azz;

                byte[] corners = acc.pupil$cornerIdx();
                float[] us = acc.pupil$u();
                float[] vs = acc.pupil$v();
                byte[] faceNorms = acc.pupil$faceNormalIdx();

                for (int f = 0; f < 6; f++) {
                    int norm;
                    switch (faceNorms[f]) {
                        case 0: norm = normDown; break;
                        case 1: norm = normUp; break;
                        case 2: norm = normNorth; break;
                        case 3: norm = normSouth; break;
                        case 4: norm = normWest; break;
                        default: norm = normEast; break;
                    }
                    int base = f * 4;
                    for (int v = 0; v < 4; v++) {
                        int idx = base + v;
                        float x2, y2, z2;
                        switch (corners[idx]) {
                            case 0: x2 = p000x; y2 = p000y; z2 = p000z; break;
                            case 1: x2 = p100x; y2 = p100y; z2 = p100z; break;
                            case 2: x2 = p010x; y2 = p010y; z2 = p010z; break;
                            case 3: x2 = p110x; y2 = p110y; z2 = p110z; break;
                            case 4: x2 = p001x; y2 = p001y; z2 = p001z; break;
                            case 5: x2 = p101x; y2 = p101y; z2 = p101z; break;
                            case 6: x2 = p011x; y2 = p011y; z2 = p011z; break;
                            default: x2 = p111x; y2 = p111y; z2 = p111z; break;
                        }
                        drain.writeQuad(x2, y2, z2, color, us[idx], vs[idx], light, overlay, norm);
                    }
                }
            } else {
                for (ModelPart.Polygon quad : acc.getQuads()) {
                    float qnx = quad.normal.x();
                    float qny = quad.normal.y();
                    float qnz = quad.normal.z();
                    int norm = Norm3b.pack(
                            n00 * qnx + n01 * qny + n02 * qnz,
                            n10 * qnx + n11 * qny + n12 * qnz,
                            n20 * qnx + n21 * qny + n22 * qnz);

                    for (ModelPart.Vertex vertex : quad.vertices) {
                        Vector3f pos = vertex.pos;

                        float x1 = pos.x() * NORM;
                        float y1 = pos.y() * NORM;
                        float z1 = pos.z() * NORM;

                        float x2 = m00 * x1 + m01 * y1 + m02 * z1 + m03;
                        float y2 = m10 * x1 + m11 * y1 + m12 * z1 + m13;
                        float z2 = m20 * x1 + m21 * y1 + m22 * z1 + m23;

                        drain.writeQuad(x2, y2, z2, color, vertex.u, vertex.v, light, overlay, norm);
                    }
                }
            }
        }

        drain.flush();
    }
}
