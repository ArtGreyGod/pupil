package dev.cornea.pupil.mixin.features.world;

import net.minecraft.util.CubicSampler;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(CubicSampler.class)
public class MixinCubicSampler {
    @Shadow
    @Final
    private static double[] GAUSSIAN_SAMPLE_KERNEL;

    /**
     * @author Cornea Contributors
     * @reason Accumulate weighted samples in primitive doubles to avoid 432 Vec3 allocations per call.
     */
    @Overwrite
    public static Vec3 gaussianSampleVec3(Vec3 vec, CubicSampler.Vec3Fetcher fetcher) {
        int baseX = Mth.floor(vec.x());
        int baseY = Mth.floor(vec.y());
        int baseZ = Mth.floor(vec.z());
        double fracX = vec.x() - baseX;
        double fracY = vec.y() - baseY;
        double fracZ = vec.z() - baseZ;

        double totalWeight = 0.0D;
        double sumX = 0.0D;
        double sumY = 0.0D;
        double sumZ = 0.0D;

        for (int lx = 0; lx < 6; lx++) {
            double wx = Mth.lerp(fracX, GAUSSIAN_SAMPLE_KERNEL[lx + 1], GAUSSIAN_SAMPLE_KERNEL[lx]);
            int sx = baseX - 2 + lx;

            for (int ly = 0; ly < 6; ly++) {
                double wxy = wx * Mth.lerp(fracY, GAUSSIAN_SAMPLE_KERNEL[ly + 1], GAUSSIAN_SAMPLE_KERNEL[ly]);
                int sy = baseY - 2 + ly;

                for (int lz = 0; lz < 6; lz++) {
                    double weight = wxy * Mth.lerp(fracZ, GAUSSIAN_SAMPLE_KERNEL[lz + 1], GAUSSIAN_SAMPLE_KERNEL[lz]);
                    int sz = baseZ - 2 + lz;

                    totalWeight += weight;
                    Vec3 sample = fetcher.fetch(sx, sy, sz);
                    sumX += sample.x * weight;
                    sumY += sample.y * weight;
                    sumZ += sample.z * weight;
                }
            }
        }

        double invWeight = 1.0D / totalWeight;
        return new Vec3(sumX * invWeight, sumY * invWeight, sumZ * invWeight);
    }
}
