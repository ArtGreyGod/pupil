/*
 * Part of Pupil, based on Sodium by CaffeineMC. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.render.chunk.region;

import dev.cornea.pupil.client.gl.arena.GlBufferSegment;
import dev.cornea.pupil.client.gl.device.CommandList;
import dev.cornea.pupil.client.gl.util.BufferSlice;
import dev.cornea.pupil.client.model.quad.properties.ModelQuadFacing;
import dev.cornea.pupil.client.render.chunk.ChunkGraphicsState;
import dev.cornea.pupil.client.render.chunk.ChunkRenderContainer;
import dev.cornea.pupil.client.render.chunk.data.ChunkMeshData;

import java.util.Map;

/** Where the mesh of one chunk section and render pass is. */
public class RegionGraphicsState extends ChunkGraphicsState {
    private final RenderRegion region;
    private final GlBufferSegment segment;

    private final int firstVertex;
    /** Where the quads that face in each direction end, relative to the first vertex. They are in the order of ModelQuadFacing. */
    private final int[] ends = new int[ModelQuadFacing.COUNT];

    public RegionGraphicsState(ChunkRenderContainer<?> container, RenderRegion region, GlBufferSegment segment, ChunkMeshData mesh, int stride) {
        super(container);

        this.region = region;
        this.segment = segment;
        this.firstVertex = segment.getStart() / stride;

        for (Map.Entry<ModelQuadFacing, BufferSlice> slice : mesh.getSlices()) {
            this.ends[slice.getKey().ordinal()] = (slice.getValue().start + slice.getValue().len) / stride;
        }

        for (int i = 1; i < this.ends.length; i++) {
            this.ends[i] = Math.max(this.ends[i], this.ends[i - 1]);
        }
    }

    public RenderRegion getRegion() {
        return this.region;
    }

    /** Adds the quads that face the camera to the batch. */
    public void draw(DrawBatch batch, int visibleFaces) {
        int start = 0;
        int end = 0;

        for (int i = 0; i < this.ends.length; i++) {
            if ((visibleFaces & 1 << i) != 0) {
                end = this.ends[i];
            } else {
                if (end > start) {
                    batch.add(this.firstVertex + start, end - start);
                }

                start = end = this.ends[i];
            }
        }

        if (end > start) {
            batch.add(this.firstVertex + start, end - start);
        }
    }

    @Override
    public void delete(CommandList commandList) {
        this.segment.delete();
    }
}
