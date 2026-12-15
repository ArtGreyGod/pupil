package dev.cornea.pupil.client.model;

import net.minecraft.client.model.geom.ModelPart;

public interface ModelCuboidAccessor {
    ModelPart.Polygon[] getQuads();
}
