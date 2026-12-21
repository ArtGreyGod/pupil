package dev.cornea.pupil.client.gui;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.cornea.pupil.client.SodiumClientMod;
import dev.cornea.pupil.client.gui.options.TextProvider;
import net.minecraft.client.GraphicsStatus;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class SodiumGameOptions {
    public final QualitySettings quality;
    public final AdvancedSettings advanced;

    public SodiumGameOptions() {
        this(new QualitySettings(), new AdvancedSettings());
    }

    private SodiumGameOptions(QualitySettings quality, AdvancedSettings advanced) {
        this.quality = quality;
        this.advanced = advanced;
    }

    private Path configPath;

    public void notifyListeners() {
        SodiumClientMod.onConfigChanged(this);
    }

    public static class AdvancedSettings {
        public boolean useChunkMultidraw = true;

        public boolean animateOnlyVisibleTextures = true;
        public boolean useEntityCulling = true;
        public boolean useParticleCulling = true;
        public boolean useFogOcclusion = true;
        public boolean useBlockFaceCulling = true;
        public boolean allowDirectMemoryAccess = true;
        public boolean speedrunF3 = false;
    }

    public static class QualitySettings {
        public GraphicsQuality cloudQuality = GraphicsQuality.DEFAULT;
        public GraphicsQuality weatherQuality = GraphicsQuality.DEFAULT;

        public boolean enableVignette = true;
        public boolean enableClouds = true;

        public LightingQuality smoothLighting = LightingQuality.HIGH;
    }

    public enum GraphicsQuality implements TextProvider {
        DEFAULT("Default"),
        FANCY("Fancy"),
        FAST("Fast");

        private final String name;

        GraphicsQuality(String name) {
            this.name = name;
        }

        @Override
        public String getLocalizedName() {
            return this.name;
        }

        public boolean isFancy(GraphicsStatus graphicsMode) {
            return (this == FANCY) || (this == DEFAULT && (graphicsMode == GraphicsStatus.FANCY || graphicsMode == GraphicsStatus.FABULOUS));
        }
    }

    public enum LightingQuality implements TextProvider {
        HIGH("High"),
        LOW("Low"),
        OFF("Off");

        private final String name;

        LightingQuality(String name) {
            this.name = name;
        }

        @Override
        public String getLocalizedName() {
            return this.name;
        }
    }

    private static final Gson GSON = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .setPrettyPrinting()
            .excludeFieldsWithModifiers(Modifier.PRIVATE)
            .create();

    public static SodiumGameOptions load(Path path) {
        SodiumGameOptions config = null;
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                config = GSON.fromJson(reader, SodiumGameOptions.class);
            } catch (JsonParseException e) {
                SodiumClientMod.logger().warn("Could not parse {}", path, e);
            } catch (IOException e) {
                throw new RuntimeException("Could not read " + path, e);
            }

            if (config == null || config.quality == null || config.advanced == null
                    || config.quality.cloudQuality == null || config.quality.weatherQuality == null
                    || config.quality.smoothLighting == null) {
                try {
                    Path backup = Files.createTempFile(path.toAbsolutePath().getParent(), path.getFileName() + ".", ".bak");
                    Files.copy(path, backup, StandardCopyOption.REPLACE_EXISTING);
                    SodiumClientMod.logger().warn("Recovering invalid settings. Original saved to {}", backup);
                } catch (IOException e) {
                    throw new RuntimeException("Could not back up " + path, e);
                }
            }
        }

        QualitySettings quality = config == null || config.quality == null ? new QualitySettings() : config.quality;
        AdvancedSettings advanced = config == null || config.advanced == null ? new AdvancedSettings() : config.advanced;
        if (quality.cloudQuality == null) quality.cloudQuality = GraphicsQuality.DEFAULT;
        if (quality.weatherQuality == null) quality.weatherQuality = GraphicsQuality.DEFAULT;
        if (quality.smoothLighting == null) quality.smoothLighting = LightingQuality.HIGH;
        SodiumGameOptions recovered = new SodiumGameOptions(quality, advanced);
        recovered.configPath = path.toAbsolutePath();
        try {
            recovered.writeChanges();
        } catch (IOException e) {
            throw new RuntimeException("Couldn't update config file", e);
        }

        return recovered;
    }

    public void writeChanges() throws IOException {
        Path dir = this.configPath.getParent();
        Files.createDirectories(dir);
        Path temp = Files.createTempFile(dir, "pupil-options-", ".tmp");
        try {
            Files.write(temp, GSON.toJson(this).getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(temp, this.configPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, this.configPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
