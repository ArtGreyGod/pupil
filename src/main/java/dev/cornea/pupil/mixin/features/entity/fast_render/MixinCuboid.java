package dev.cornea.pupil.mixin.features.entity.fast_render;

import com.mojang.math.Vector3f;
import dev.cornea.pupil.client.model.ModelCuboidAccessor;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.Cube.class)
public class MixinCuboid implements ModelCuboidAccessor {
    @Unique
    private static final float PUPIL_NORM = 1.0F / 16.0F;

    @Shadow
    @Final
    private ModelPart.Polygon[] polygons;

    @Unique
    private boolean fastCube;
    @Unique
    private float x0, y0, z0, dx, dy, dz;
    @Unique
    private byte[] cornerIdx;
    @Unique
    private float[] us;
    @Unique
    private float[] vs;
    @Unique
    private byte[] faceNormalIdx;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void pupil$cacheFastCube(int texOffsX, int texOffsY, float x, float y, float z,
                                     float width, float height, float depth,
                                     float growX, float growY, float growZ, boolean mirror,
                                     float texWidth, float texHeight, CallbackInfo ci) {
        if (this.polygons == null || this.polygons.length != 6) {
            return;
        }

        byte[] normals = new byte[6];
        float loX = Float.POSITIVE_INFINITY, loY = Float.POSITIVE_INFINITY, loZ = Float.POSITIVE_INFINITY;
        float hiX = Float.NEGATIVE_INFINITY, hiY = Float.NEGATIVE_INFINITY, hiZ = Float.NEGATIVE_INFINITY;

        for (int f = 0; f < 6; f++) {
            ModelPart.Polygon poly = this.polygons[f];
            if (poly == null || poly.vertices == null || poly.vertices.length != 4 || poly.normal == null) {
                return;
            }
            byte nIdx = classifyAxisNormal(poly.normal);
            if (nIdx < 0) {
                return;
            }
            normals[f] = nIdx;

            for (int v = 0; v < 4; v++) {
                Vector3f pos = poly.vertices[v].pos;
                float px = pos.x();
                float py = pos.y();
                float pz = pos.z();
                if (px < loX) loX = px;
                if (px > hiX) hiX = px;
                if (py < loY) loY = py;
                if (py > hiY) hiY = py;
                if (pz < loZ) loZ = pz;
                if (pz > hiZ) hiZ = pz;
            }
        }

        byte[] corners = new byte[24];
        float[] uArr = new float[24];
        float[] vArr = new float[24];

        for (int f = 0; f < 6; f++) {
            ModelPart.Vertex[] verts = this.polygons[f].vertices;
            int base = f * 4;
            for (int v = 0; v < 4; v++) {
                ModelPart.Vertex vert = verts[v];
                float px = vert.pos.x();
                float py = vert.pos.y();
                float pz = vert.pos.z();
                if ((px != loX && px != hiX) || (py != loY && py != hiY) || (pz != loZ && pz != hiZ)) {
                    return;
                }
                int idx = base + v;
                corners[idx] = (byte) ((px == hiX ? 1 : 0) | (py == hiY ? 2 : 0) | (pz == hiZ ? 4 : 0));
                uArr[idx] = vert.u;
                vArr[idx] = vert.v;
            }
        }

        this.x0 = loX * PUPIL_NORM;
        this.y0 = loY * PUPIL_NORM;
        this.z0 = loZ * PUPIL_NORM;
        this.dx = (hiX - loX) * PUPIL_NORM;
        this.dy = (hiY - loY) * PUPIL_NORM;
        this.dz = (hiZ - loZ) * PUPIL_NORM;
        this.cornerIdx = corners;
        this.us = uArr;
        this.vs = vArr;
        this.faceNormalIdx = normals;
        this.fastCube = true;
    }

    @Unique
    private static byte classifyAxisNormal(Vector3f n) {
        float x = n.x();
        float y = n.y();
        float z = n.z();
        if (x == 0.0F && z == 0.0F) {
            if (y == -1.0F) return 0; // DOWN
            if (y == 1.0F) return 1;  // UP
        } else if (x == 0.0F && y == 0.0F) {
            if (z == -1.0F) return 2; // NORTH
            if (z == 1.0F) return 3;  // SOUTH
        } else if (y == 0.0F && z == 0.0F) {
            if (x == -1.0F) return 4; // WEST
            if (x == 1.0F) return 5;  // EAST
        }
        return -1;
    }

    @Override
    public ModelPart.Polygon[] getQuads() {
        return this.polygons;
    }

    @Override public boolean pupil$isFastCube() { return this.fastCube; }
    @Override public float pupil$x0() { return this.x0; }
    @Override public float pupil$y0() { return this.y0; }
    @Override public float pupil$z0() { return this.z0; }
    @Override public float pupil$dx() { return this.dx; }
    @Override public float pupil$dy() { return this.dy; }
    @Override public float pupil$dz() { return this.dz; }
    @Override public byte[] pupil$cornerIdx() { return this.cornerIdx; }
    @Override public float[] pupil$u() { return this.us; }
    @Override public float[] pupil$v() { return this.vs; }
    @Override public byte[] pupil$faceNormalIdx() { return this.faceNormalIdx; }
}
