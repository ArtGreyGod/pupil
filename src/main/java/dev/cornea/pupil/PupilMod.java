package dev.cornea.pupil;

import dev.cornea.glcore.CorneaGlCoreMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Client entrypoint for Pupil (Sodium 0.2.0 backport skeleton for 1.16.1).
 */
public final class PupilMod implements ClientModInitializer {
    public static final String MOD_ID = "pupil";
    private static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("Pupil {} initialized (linked against {} {})",
            version(), CorneaGlCoreMod.MOD_ID, CorneaGlCoreMod.version());
    }

    /**
     * Returns the loaded mod version string, or "dev" if queried outside a loader container.
     */
    public static String version() {
        return FabricLoader.getInstance()
            .getModContainer(MOD_ID)
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("dev");
    }
}
