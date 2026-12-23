/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.mixin.features.chunk_rendering;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.DataLayerStorageMap;
import net.minecraft.world.level.lighting.LayerLightEngine;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Batches {@code clearQueuedSectionBlocks} inside {@code markNewInconsistencies} into a single O(M) pass over the light
 * queue instead of O(sections * M), eliminating 200+ ms stalls when many chunk sections load or unload at once.
 */
@Mixin(LayerLightSectionStorage.class)
public abstract class MixinLayerLightSectionStorage<M extends DataLayerStorageMap<M>> {
    @Shadow
    @Final
    protected Long2ObjectMap<DataLayer> queuedSections;

    @Shadow
    @Final
    protected LongSet toRemove;

    @Shadow
    protected M updatingSectionData;

    @Shadow
    protected abstract boolean storingLightForSection(long sectionPos);

    @Shadow
    protected abstract boolean hasInconsistencies();

    @Shadow
    @Final
    private LightChunkGetter chunkSource;

    /**
     * Sections whose light from the server is applied in this pass. The light packet marks them for redrawing when it
     * arrives, and vanilla applies the data before that redraw in the same frame. With the per-frame light budget it
     * can be applied frames later, and nothing marks them again, so they stayed dark. Redrawn after the next swap.
     */
    @Unique
    private final LongSet pupil$appliedFromServer = new LongOpenHashSet();

    @Inject(method = "markNewInconsistencies", at = @At("HEAD"))
    private void pupil$rememberServerLight(LayerLightEngine<M, ?> engine, boolean doSkylight, boolean skipEdgeLightPropagation, CallbackInfo ci) {
        if (!(this.chunkSource instanceof ClientChunkCache) || (!this.hasInconsistencies() && this.queuedSections.isEmpty())) {
            return;
        }

        this.pupil$appliedFromServer.addAll(this.toRemove);

        for (LongIterator it = this.queuedSections.keySet().iterator(); it.hasNext(); ) {
            long sectionPos = it.nextLong();

            if (this.storingLightForSection(sectionPos)) {
                this.pupil$appliedFromServer.add(sectionPos);
            }
        }
    }

    @Inject(method = "swapSectionMap", at = @At("RETURN"))
    private void pupil$redrawServerLight(CallbackInfo ci) {
        if (this.pupil$appliedFromServer.isEmpty()) {
            return;
        }

        ClientLevel level = Minecraft.getInstance().level;

        if (level != null) {
            for (LongIterator it = this.pupil$appliedFromServer.iterator(); it.hasNext(); ) {
                long sectionPos = it.nextLong();
                level.setSectionDirtyWithNeighbors(SectionPos.x(sectionPos), SectionPos.y(sectionPos), SectionPos.z(sectionPos));
            }
        }

        this.pupil$appliedFromServer.clear();
    }

    @Unique
    private boolean pupil$skipClear;

    @Inject(method = "markNewInconsistencies", at = @At("HEAD"))
    private void pupil$batchClearToRemove(LayerLightEngine<M, ?> engine, boolean doSkylight, boolean skipEdgeLightPropagation, CallbackInfo ci) {
        this.pupil$skipClear = false;

        int queueSize = engine.getQueueSize();
        if (this.toRemove.size() > 1 && queueSize > 0 && queueSize < 8192) {
            engine.removeIf(pos -> this.toRemove.contains(SectionPos.blockToSection(pos)));
            this.pupil$skipClear = true;
        }
    }

    @Inject(method = "markNewInconsistencies", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/LongSet;clear()V", ordinal = 0, shift = At.Shift.AFTER, remap = false))
    private void pupil$batchClearQueuedSections(LayerLightEngine<M, ?> engine, boolean doSkylight, boolean skipEdgeLightPropagation, CallbackInfo ci) {
        this.pupil$skipClear = false;

        int queueSize = engine.getQueueSize();
        if (this.queuedSections.size() > 1 && queueSize > 0 && queueSize < 8192) {
            engine.removeIf(pos -> {
                long sectionPos = SectionPos.blockToSection(pos);
                DataLayer queued = this.queuedSections.get(sectionPos);
                return queued != null
                        && this.storingLightForSection(sectionPos)
                        && this.updatingSectionData.getLayer(sectionPos) != queued;
            });
            this.pupil$skipClear = true;
        }
    }

    @Inject(method = "markNewInconsistencies", at = @At("RETURN"))
    private void pupil$endBatchClear(LayerLightEngine<M, ?> engine, boolean doSkylight, boolean skipEdgeLightPropagation, CallbackInfo ci) {
        this.pupil$skipClear = false;
    }

    @Inject(method = "clearQueuedSectionBlocks", at = @At("HEAD"), cancellable = true)
    private void pupil$skipAlreadyCleared(LayerLightEngine<?, ?> engine, long sectionPos, CallbackInfo ci) {
        if (this.pupil$skipClear) {
            ci.cancel();
        }
    }
}
