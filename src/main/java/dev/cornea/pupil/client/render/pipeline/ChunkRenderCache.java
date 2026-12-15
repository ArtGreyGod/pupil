package dev.cornea.pupil.client.render.pipeline;

import dev.cornea.pupil.client.model.quad.blender.BiomeColorBlender;
import dev.cornea.pupil.client.model.quad.blender.FlatBiomeColorBlender;
import dev.cornea.pupil.client.model.quad.blender.SmoothBiomeColorBlender;
import net.minecraft.client.Minecraft;

public class ChunkRenderCache {
    protected BiomeColorBlender createBiomeColorBlender() {
        return Minecraft.getInstance().options.biomeBlendRadius <= 0 ? new FlatBiomeColorBlender() : new SmoothBiomeColorBlender();
    }
}
