/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.util;

import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * Sorts the quads in a buffer from the farthest to the nearest. Quads with the same distance stay in their order.
 * <p>
 * Each quad is one number, the distance in the upper half and the index in the lower half, so that sorting doesn't have
 * to look anything up.
 */
public class QuadSorter {
    /** Where counting the digits starts to be faster than comparing. */
    private static final int MIN_RADIX_SORT = 400;
    private static final int DIGIT_BITS = 11, DIGITS = 1 << DIGIT_BITS;

    private long[] keys = new long[64];
    private long[] scratch = new long[0];
    private int[] counts;

    /**
     * @param buffer in native byte order. The position and limit are ignored and don't change, but the limit has to be after the last quad.
     * @param start of the first quad, in bytes
     * @param stride the size of a vertex, in bytes. Starts with the position, as three floats.
     */
    public void sort(ByteBuffer buffer, int start, int quads, int stride, float cameraX, float cameraY, float cameraZ) {
        if (quads < 2) {
            return;
        }

        if (this.keys.length < quads) {
            this.keys = new long[Math.max(quads, this.keys.length * 2)];
        }

        long[] keys = this.keys;
        boolean sorted = true;

        for (int i = 0, quad = start; i < quads; i++, quad += stride * 4) {
            // Distances are never negative, so their bits have the same order as the numbers
            int distance = Float.floatToRawIntBits(getSquaredDistance(buffer, quad, stride, cameraX, cameraY, cameraZ));
            keys[i] = (long) (Integer.MAX_VALUE - distance) << 32 | i;
            sorted &= i == 0 || keys[i - 1] <= keys[i];
        }

        if (sorted) {
            return;
        }

        if (quads < MIN_RADIX_SORT) {
            Arrays.sort(keys, 0, quads);
        } else {
            this.radixSort(quads);
        }

        reorder(buffer, start, quads, stride * 4, this.keys);
    }

    /** By the upper half of the keys. The lower half is already in order. */
    private void radixSort(int size) {
        if (this.scratch.length < this.keys.length) {
            this.scratch = new long[this.keys.length];
        }

        if (this.counts == null) {
            this.counts = new int[DIGITS * 3];
        }

        long[] from = this.keys, to = this.scratch;
        int[] counts = this.counts;
        Arrays.fill(counts, 0);

        for (int i = 0; i < size; i++) {
            int key = (int) (from[i] >>> 32);
            counts[key & DIGITS - 1]++;
            counts[DIGITS + (key >>> DIGIT_BITS & DIGITS - 1)]++;
            counts[DIGITS * 2 + (key >>> DIGIT_BITS * 2)]++;
        }

        for (int digit = 0; digit < 3; digit++) {
            int offset = digit * DIGITS, shift = 32 + digit * DIGIT_BITS;

            for (int i = 0, sum = 0; i < DIGITS; i++) {
                int count = counts[offset + i];
                counts[offset + i] = sum;
                sum += count;
            }

            for (int i = 0; i < size; i++) {
                long key = from[i];
                to[counts[offset + ((int) (key >>> shift) & DIGITS - 1)]++] = key;
            }

            long[] swap = from;
            from = to;
            to = swap;
        }

        this.keys = from;
        this.scratch = to;
    }

    /** @param order the lower half is the index of the quad that has to go there. Will be overwritten. */
    private static void reorder(ByteBuffer buffer, int start, int quads, int size, long[] order) {
        // The size of a vertex is a multiple of four
        int longs = size / 8;
        long[] first = new long[longs];

        for (int i = 0; i < quads; i++) {
            int source = (int) order[i];

            if (source == i) {
                continue;
            }

            for (int j = 0; j < longs; j++) {
                first[j] = buffer.getLong(start + i * size + j * 8);
            }

            int target = i;

            // Every quad moves into the gap that the last one left, until the gap is where the first one belongs
            while (source != i) {
                int a = start + target * size, b = start + source * size;

                for (int j = 0; j < size; j += 8) {
                    buffer.putLong(a + j, buffer.getLong(b + j));
                }

                order[target] = target;
                target = source;
                source = (int) order[target];
            }

            for (int j = 0; j < longs; j++) {
                buffer.putLong(start + target * size + j * 8, first[j]);
            }

            order[target] = target;
        }
    }

    private static float getSquaredDistance(ByteBuffer buffer, int quad, int stride, float cameraX, float cameraY, float cameraZ) {
        int b = quad + stride, c = b + stride, d = c + stride;

        float x = (buffer.getFloat(quad) + buffer.getFloat(b) + buffer.getFloat(c) + buffer.getFloat(d)) * 0.25F - cameraX;
        float y = (buffer.getFloat(quad + 4) + buffer.getFloat(b + 4) + buffer.getFloat(c + 4) + buffer.getFloat(d + 4)) * 0.25F - cameraY;
        float z = (buffer.getFloat(quad + 8) + buffer.getFloat(b + 8) + buffer.getFloat(c + 8) + buffer.getFloat(d + 8)) * 0.25F - cameraZ;

        return x * x + y * y + z * z;
    }
}
