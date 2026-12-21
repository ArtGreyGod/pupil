package dev.cornea.pupil.client.render.chunk.cull.graph;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.Arrays;
import net.minecraft.core.Direction;

public class ChunkGraphIterationQueue {
    private static final Direction[] DIRECTIONS = Direction.values();

    private int[] positions;
    private ChunkGraphNode[] nodes;
    private byte[] directionIndices;

    private int pos;
    private int capacity;

    public ChunkGraphIterationQueue() {
        this(4096);
    }

    public ChunkGraphIterationQueue(int capacity) {
        this.positions = new int[capacity];
        this.nodes = new ChunkGraphNode[capacity];
        this.directionIndices = new byte[capacity];

        this.capacity = capacity;
    }

    public void add(ChunkGraphNode node, Direction direction) {
        this.add(node, direction == null ? -1 : direction.ordinal());
    }

    public void add(ChunkGraphNode node, int directionIndex) {
        int i = this.pos++;

        if (i == this.capacity) {
            this.resize();
        }

        this.positions[i] = node.getId();
        this.nodes[i] = node;
        this.directionIndices[i] = (byte) directionIndex;
    }

    private void resize() {
        this.capacity *= 2;

        this.positions = Arrays.copyOf(this.positions, this.capacity);
        this.nodes = Arrays.copyOf(this.nodes, this.capacity);
        this.directionIndices = Arrays.copyOf(this.directionIndices, this.capacity);
    }

    public ChunkGraphNode getNode(int i) {
        return this.nodes[i];
    }

    public Direction getDirection(int i) {
        int idx = this.directionIndices[i];
        return idx < 0 ? null : DIRECTIONS[idx];
    }

    public int getDirectionIndex(int i) {
        return this.directionIndices[i];
    }

    public void clear() {
        this.pos = 0;
    }

    public int size() {
        return this.pos;
    }

    public IntArrayList getOrderedIdList() {
        return IntArrayList.wrap(this.positions, this.pos);
    }
}
