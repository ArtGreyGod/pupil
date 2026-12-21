package dev.cornea.pupil.client.gui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SodiumGameOptionsTest {
    @TempDir Path dir;

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{", "{\"quality\":null}", "{\"advanced\":null}"})
    void recoversAndKeepsOriginal(String input) throws IOException {
        Path file = dir.resolve("options.json");
        byte[] original = input.getBytes(StandardCharsets.UTF_8);
        Files.write(file, original);
        SodiumGameOptions options = SodiumGameOptions.load(file);
        assertTrue(options.advanced.useEntityCulling);
        assertEquals(SodiumGameOptions.LightingQuality.HIGH, options.quality.smoothLighting);
        options.advanced.speedrunF3 = true;
        options.writeChanges();
        assertTrue(SodiumGameOptions.load(file).advanced.speedrunF3);
        try (Stream<Path> files = Files.list(dir)) {
            Path[] backups = files.filter(p -> p.toString().endsWith(".bak")).toArray(Path[]::new);
            assertEquals(1, backups.length);
            assertArrayEquals(original, Files.readAllBytes(backups[0]));
        }
    }

    @Test
    void unknownEnumDoesNotResetOtherPreferences() throws IOException {
        Path file = dir.resolve("options.json");
        Files.write(file, "{\"quality\":{\"smooth_lighting\":\"OLD\",\"enable_clouds\":false}}"
                .getBytes(StandardCharsets.UTF_8));
        SodiumGameOptions options = SodiumGameOptions.load(file);
        assertFalse(options.quality.enableClouds);
        assertEquals(SodiumGameOptions.LightingQuality.HIGH, options.quality.smoothLighting);
    }
}
