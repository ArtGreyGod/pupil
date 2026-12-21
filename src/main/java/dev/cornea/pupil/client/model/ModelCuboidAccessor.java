package dev.cornea.pupil.client.model;

import net.minecraft.client.model.geom.ModelPart;

public interface ModelCuboidAccessor {
    ModelPart.Polygon[] getQuads();

    boolean pupil$isFastCube();
    float pupil$x0();
    float pupil$y0();
    float pupil$z0();
    float pupil$dx();
    float pupil$dy();
    float pupil$dz();
    byte[] pupil$cornerIdx();
    float[] pupil$u();
    float[] pupil$v();
    byte[] pupil$faceNormalIdx();
}
