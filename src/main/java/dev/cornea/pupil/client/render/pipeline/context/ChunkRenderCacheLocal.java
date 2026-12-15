package dev.cornea.pupil.client.render.pipeline.context;

import dev.cornea.pupil.client.model.light.LightPipelineProvider;
import dev.cornea.pupil.client.model.light.cache.ArrayLightDataCache;
import dev.cornea.pupil.client.model.quad.blender.BiomeColorBlender;
import dev.cornea.pupil.client.render.pipeline.BlockRenderer;
import dev.cornea.pupil.client.render.pipeline.ChunkRenderCache;
import dev.cornea.pupil.client.render.pipeline.FluidRenderer;
import dev.cornea.pupil.client.world.WorldSlice;
import dev.cornea.pupil.client.world.cloned.ChunkRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.world.level.Level;

public class ChunkRenderCacheLocal extends ChunkRenderCache {
    private final ArrayLightDataCache lightDataCache;

    private final BlockRenderer blockRenderer;
    private final FluidRenderer fluidRenderer;

    private final BlockModelShaper blockModels;
    private final WorldSlice worldSlice;

    public ChunkRenderCacheLocal(Minecraft client, Level world) {
        this.worldSlice = new WorldSlice(world);
        this.lightDataCache = new ArrayLightDataCache(this.worldSlice);

        LightPipelineProvider lightPipelineProvider = new LightPipelineProvider(this.lightDataCache);
        BiomeColorBlender biomeColorBlender = this.createBiomeColorBlender();

        this.blockRenderer = new BlockRenderer(client, lightPipelineProvider, biomeColorBlender);
        this.fluidRenderer = new FluidRenderer(client, lightPipelineProvider, biomeColorBlender);

        this.blockModels = client.getModelManager().getBlockModelShaper();
    }

    public BlockModelShaper getBlockModels() {
        return this.blockModels;
    }

    public BlockRenderer getBlockRenderer() {
        return this.blockRenderer;
    }

    public FluidRenderer getFluidRenderer() {
        return this.fluidRenderer;
    }

    public void init(ChunkRenderContext context) {
        this.lightDataCache.reset(context.getOrigin());
        this.worldSlice.copyData(context);
    }

    public WorldSlice getWorldSlice() {
        return this.worldSlice;
    }
}
