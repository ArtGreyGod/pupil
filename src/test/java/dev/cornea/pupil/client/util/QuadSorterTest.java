package dev.cornea.pupil.client.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuadSorterTest {
    /** Sorts boxes of quads the slow way and compares. Many have the same distance, as in models. */
    @ParameterizedTest
    @CsvSource({"1, 36", "2, 36", "7, 24", "60, 28", "399, 36", "400, 36", "3000, 24", "20000, 56"})
    void sortsFromFarToNear(int quads, int stride) {
        Random random = new Random(quads);
        int start = stride * 4 * 3;
        ByteBuffer buffer = ByteBuffer.allocateDirect(start + quads * stride * 4 + 64).order(ByteOrder.nativeOrder());

        while (buffer.hasRemaining()) {
            buffer.put((byte) random.nextInt());
        }

        List<byte[]> expected = new ArrayList<>();
        List<Float> distances = new ArrayList<>();

        for (int quad = 0; quad < quads; quad++) {
            float x = random.nextInt(20) - 10, y = random.nextInt(8) - 4, z = random.nextInt(100) - 50;

            for (int vertex = 0; vertex < 4; vertex++) {
                int position = start + (quad * 4 + vertex) * stride;
                buffer.putFloat(position, x + vertex % 2);
                buffer.putFloat(position + 4, y + vertex / 2);
                buffer.putFloat(position + 8, z);
            }

            distances.add((x - 0.5F) * (x - 0.5F) + (y - 1.5F) * (y - 1.5F) + (z - 3) * (z - 3));
            expected.add(read(buffer, start + quad * stride * 4, stride * 4));
        }

        byte[] before = read(buffer, 0, start);
        byte[] after = read(buffer, start + quads * stride * 4, 64);
        List<Integer> order = new ArrayList<>();

        for (int i = 0; i < quads; i++) {
            order.add(i);
        }

        // Stable
        order.sort(Comparator.comparing(distances::get, Comparator.reverseOrder()));

        new QuadSorter().sort(buffer, start, quads, stride, 1, 2, 3);

        for (int i = 0; i < quads; i++) {
            assertEquals(hash(expected.get(order.get(i))), hash(read(buffer, start + i * stride * 4, stride * 4)), "quad " + i);
        }

        assertEquals(hash(before), hash(read(buffer, 0, start)));
        assertEquals(hash(after), hash(read(buffer, start + quads * stride * 4, 64)));
    }

    private static byte[] read(ByteBuffer buffer, int start, int length) {
        byte[] bytes = new byte[length];

        for (int i = 0; i < length; i++) {
            bytes[i] = buffer.get(start + i);
        }

        return bytes;
    }

    private static int hash(byte[] bytes) {
        return java.util.Arrays.hashCode(bytes);
    }
}
