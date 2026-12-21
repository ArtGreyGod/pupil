/*
 * Part of Pupil, based on Sodium by CaffeineMC. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.render.chunk.region;

import dev.cornea.pupil.client.gl.arena.GlBufferArena;
import dev.cornea.pupil.client.gl.buffer.GlBuffer;
import dev.cornea.pupil.client.gl.device.CommandList;
import dev.cornea.pupil.client.gl.device.RenderDevice;
import dev.cornea.pupil.client.gl.tessellation.GlTessellation;

import java.util.function.IntSupplier;

/**
 * A block of chunk sections whose meshes are in one buffer, so that all of them can be drawn with one call. Each vertex
 * knows the index of its section, see {@link #getSectionIndex}.
 */
public class RenderRegion {
    /** In chunk sections. The shaders depend on this. */
    private static final int WIDTH_BITS = 3, HEIGHT_BITS = 2, LENGTH_BITS = 3;
    public static final int SECTIONS = 1 << WIDTH_BITS + HEIGHT_BITS + LENGTH_BITS;

    /** The positions in a chunk section are stored as 0 to 32, so that models can stick out by 8 blocks. */
    private static final int VERTEX_OFFSET = 8;

    private static final int INITIAL_SIZE = 512 * 1024;

    private final int x, y, z;
    private final GlBufferArena arena;
    private final DrawBatch batch = new DrawBatch();

    private GlBuffer tessellatedBuffer;
    private GlTessellation tessellation;

    /** @param x the position, in regions */
    public RenderRegion(RenderDevice device, int x, int y, int z) {
        this(device, x, y, z, () -> 0);
    }

    /** @param x the position, in regions */
    public RenderRegion(RenderDevice device, int x, int y, int z, IntSupplier frameSupplier) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.arena = new GlBufferArena(device, INITIAL_SIZE, frameSupplier);
    }

    public static int toRegionX(int sectionX) {
        return sectionX >> WIDTH_BITS;
    }

    public static int toRegionY(int sectionY) {
        return sectionY >> HEIGHT_BITS;
    }

    public static int toRegionZ(int sectionZ) {
        return sectionZ >> LENGTH_BITS;
    }

    /** SYNC: getSectionOffset in chunk.v.glsl, and SodiumTerrainTransformer in Cornea. */
    public static int getSectionIndex(int sectionX, int sectionY, int sectionZ) {
        return sectionX & (1 << WIDTH_BITS) - 1
                | (sectionZ & (1 << LENGTH_BITS) - 1) << WIDTH_BITS
                | (sectionY & (1 << HEIGHT_BITS) - 1) << WIDTH_BITS + LENGTH_BITS;
    }

    /** In blocks. What has to be added to the positions of the vertices. */
    public int getOriginX() {
        return (this.x << WIDTH_BITS + 4) - VERTEX_OFFSET;
    }

    public int getOriginY() {
        return (this.y << HEIGHT_BITS + 4) - VERTEX_OFFSET;
    }

    public int getOriginZ() {
        return (this.z << LENGTH_BITS + 4) - VERTEX_OFFSET;
    }

    /**
     * How many regions lie between this one and the region of the camera, over all three axes. If a region hides another
     * one, its distance is always smaller.
     */
    public int getDistance(int cameraX, int cameraY, int cameraZ) {
        return Math.abs(this.x - toRegionX(cameraX >> 4)) + Math.abs(this.y - toRegionY(cameraY >> 4)) + Math.abs(this.z - toRegionZ(cameraZ >> 4));
    }

    public GlBufferArena getArena() {
        return this.arena;
    }

    public DrawBatch getBatch() {
        return this.batch;
    }

    /** Null if it has to be created, because the buffer was replaced by a bigger one. */
    public GlTessellation getTessellation() {
        return this.tessellatedBuffer == this.arena.getBuffer() ? this.tessellation : null;
    }

    public void setTessellation(CommandList commands, GlTessellation tessellation) {
        if (this.tessellation != null) {
            commands.deleteTessellation(this.tessellation);
        }

        this.tessellation = tessellation;
        this.tessellatedBuffer = this.arena.getBuffer();
    }

    public void delete(CommandList commands) {
        this.setTessellation(commands, null);
        this.arena.delete();
        this.batch.delete();
    }
}
