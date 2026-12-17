/*
 * Part of Pupil, based on Sodium by CaffeineMC. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.render.chunk.region;

import dev.cornea.pupil.client.model.quad.properties.ModelQuadFacing;
import org.lwjgl.system.MemoryUtil;

import java.nio.IntBuffer;

/** The parts of a buffer that will be drawn together. */
public class DrawBatch {
    /** Every section has up to this many separate parts. The ones next to each other are joined, so at most half remain. */
    public static final int CAPACITY = RenderRegion.SECTIONS * (ModelQuadFacing.COUNT + 1) / 2;

    private final IntBuffer indexCounts = MemoryUtil.memAllocInt(CAPACITY);
    private final IntBuffer firstVertices = MemoryUtil.memAllocInt(CAPACITY);

    private int size;
    private int maxQuads;

    /** Adds quads. {@code firstVertex} and {@code vertexCount} are multiples of 4. */
    public void add(int firstVertex, int vertexCount) {
        this.indexCounts.put(this.size, vertexCount / 4 * 6);
        this.firstVertices.put(this.size, firstVertex);
        this.size++;
        this.maxQuads = Math.max(this.maxQuads, vertexCount / 4);
    }

    public void clear() {
        this.size = 0;
        this.maxQuads = 0;
    }

    public boolean isEmpty() {
        return this.size == 0;
    }

    public int size() {
        return this.size;
    }

    public int getMaxQuads() {
        return this.maxQuads;
    }

    public int getIndexCount(int i) {
        return this.indexCounts.get(i);
    }

    public int getFirstVertex(int i) {
        return this.firstVertices.get(i);
    }

    public long getIndexCounts() {
        return MemoryUtil.memAddress(this.indexCounts);
    }

    public long getFirstVertices() {
        return MemoryUtil.memAddress(this.firstVertices);
    }

    public void delete() {
        MemoryUtil.memFree(this.indexCounts);
        MemoryUtil.memFree(this.firstVertices);
    }
}
