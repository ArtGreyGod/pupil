/*
 * Part of Pupil, based on Sodium by CaffeineMC. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.gl.arena;

import dev.cornea.pupil.client.gl.buffer.GlBuffer;
import dev.cornea.pupil.client.gl.buffer.GlBufferTarget;
import dev.cornea.pupil.client.gl.buffer.GlBufferUsage;
import dev.cornea.pupil.client.gl.buffer.GlMutableBuffer;
import dev.cornea.pupil.client.gl.device.CommandList;
import dev.cornea.pupil.client.gl.device.RenderDevice;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntSupplier;

/** One big buffer on the graphics card that many meshes share. Grows when it's full. */
public class GlBufferArena {
    private static final GlBufferUsage BUFFER_USAGE = GlBufferUsage.GL_STATIC_DRAW;
    private static final int DEFER_FREE_FRAMES = 2;

    private final RenderDevice device;
    private final IntSupplier frameSupplier;

    /** The length of each free range, by where it starts. Ranges never touch each other. */
    private final TreeMap<Integer, Integer> free = new TreeMap<>();
    /** Freed segments held for {@link #DEFER_FREE_FRAMES} frames so in-flight GPU reads cannot be overwritten. */
    private final ArrayDeque<GlBufferSegment> pendingFree = new ArrayDeque<>();

    private GlMutableBuffer buffer;

    /** Nothing after this is used. */
    private int end;
    private int capacity;
    private int segments;

    public GlBufferArena(RenderDevice device, int initialSize) {
        this(device, initialSize, () -> 0);
    }

    public GlBufferArena(RenderDevice device, int initialSize, IntSupplier frameSupplier) {
        this.device = device;
        this.capacity = initialSize;
        this.frameSupplier = frameSupplier;

        try (CommandList commands = device.createCommandList()) {
            this.buffer = this.createBuffer(commands, initialSize);
        }
    }

    private GlMutableBuffer createBuffer(CommandList commands, int size) {
        GlMutableBuffer buffer = commands.createMutableBuffer(BUFFER_USAGE);
        commands.allocateBuffer(GlBufferTarget.COPY_WRITE_BUFFER, buffer, size);

        return buffer;
    }

    /** Copies data into this arena. Afterwards, {@link #getBuffer()} might be a different one. */
    public GlBufferSegment upload(CommandList commands, GlBuffer source, int length) {
        int start = this.allocateRange(commands, length);
        this.segments++;
        commands.copyBufferSubData(source, this.buffer, 0, start, length);

        return new GlBufferSegment(this, start, length);
    }

    public void flushDeferred(int frame) {
        while (!this.pendingFree.isEmpty() && frame - this.pendingFree.peekFirst().freeFrame >= DEFER_FREE_FRAMES) {
            this.freeNow(this.pendingFree.pollFirst());
        }
    }

    private int allocateRange(CommandList commands, int length) {
        int start = this.takeFreeRange(length);

        if (start < 0) {
            start = this.end;
            this.end += length;

            if (this.end > this.capacity) {
                this.grow(commands, start);
            }
        }

        return start;
    }

    private void grow(CommandList commands, int used) {
        this.capacity = Math.max(this.end, this.capacity + (this.capacity >> 1));

        GlMutableBuffer old = this.buffer;
        this.buffer = this.createBuffer(commands, this.capacity);

        if (used > 0) {
            commands.copyBufferSubData(old, this.buffer, 0, 0, used);
        }

        commands.deleteBuffer(old);
    }

    /** @return the start of the smallest free range that is big enough, or -1 */
    private int takeFreeRange(int length) {
        Map.Entry<Integer, Integer> best = null;

        for (Map.Entry<Integer, Integer> range : this.free.entrySet()) {
            if (range.getValue() >= length && (best == null || range.getValue() < best.getValue())) {
                best = range;
            }
        }

        if (best == null) {
            return -1;
        }

        int start = best.getKey();
        int rest = best.getValue() - length;

        this.free.remove(start);

        if (rest > 0) {
            this.free.put(start + length, rest);
        }

        return start;
    }

    void free(GlBufferSegment segment) {
        segment.freeFrame = this.frameSupplier.getAsInt();
        this.pendingFree.addLast(segment);
    }

    private void freeNow(GlBufferSegment segment) {
        int start = segment.getStart();
        int length = segment.getLength();

        // Join it with the free ranges around it, so that the arena doesn't fall apart into tiny pieces over time
        Integer next = this.free.remove(start + length);

        if (next != null) {
            length += next;
        }

        Map.Entry<Integer, Integer> previous = this.free.lowerEntry(start);

        if (previous != null && previous.getKey() + previous.getValue() == start) {
            start = previous.getKey();
            length += previous.getValue();
            this.free.remove(start);
        }

        if (start + length == this.end) {
            this.end = start;
        } else {
            this.free.put(start, length);
        }

        this.segments--;
    }

    public void delete() {
        while (!this.pendingFree.isEmpty()) {
            this.freeNow(this.pendingFree.pollFirst());
        }
        try (CommandList commands = this.device.createCommandList()) {
            commands.deleteBuffer(this.buffer);
        }
    }

    public boolean isEmpty() {
        return this.segments == 0;
    }

    public int getCapacity() {
        return this.capacity;
    }

    public GlBuffer getBuffer() {
        return this.buffer;
    }
}
