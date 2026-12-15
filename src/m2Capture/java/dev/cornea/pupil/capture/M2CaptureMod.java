package dev.cornea.pupil.capture;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.blaze3d.platform.NativeImage;
import dev.cornea.glcore.gl.GlCoreContext;
import dev.cornea.pupil.client.gui.SodiumOptionsGUI;
import dev.cornea.pupil.client.render.SodiumWorldRenderer;
import dev.cornea.pupil.client.render.chunk.ChunkRenderBackend;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.Version;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;

/**
 * Development-only automated screenshot and chunk-rebuild soak harness for M2 (Pupil).
 */
public final class M2CaptureMod implements ClientModInitializer {
    private static final Logger LOGGER = LogManager.getLogger("pupil-m2-capture");
    private static final String WORLD_FOLDER_NAME = "pupil_m2_world";
    private static final long WORLD_SEED = 424242L;
    private static final int SOAK_TOTAL_TICKS = 240;

    private enum Phase {
        WAIT_TITLE_SCREEN,
        CREATE_WORLD,
        WAIT_WORLD_JOIN,
        BUILD_STATIONS,
        WAIT_BUILD_SETTLE,
        SCENE_OVERWORLD_DAY,
        SCENE_OVERWORLD_F3,
        SCENE_PUPIL_OPTIONS_GUI,
        SCENE_SUNSET_FOG,
        SCENE_UNDERWATER_FOG,
        SCENE_NETHER,
        SCENE_END,
        SOAK_PREPARE,
        SOAK_FLIGHT,
        SOAK_SETTLE,
        FINISH,
        DONE
    }

    private File outputDir;
    private Phase phase = Phase.WAIT_TITLE_SCREEN;
    private int waitTicks = 0;
    private boolean stepPrepared = false;
    private boolean initializedOptions = false;
    private final List<String> capturedScenes = new ArrayList<>();

    private int baseX = 0;
    private int baseY = 64;
    private int baseZ = 0;
    private int netherX = 0;
    private int netherY = 64;
    private int netherZ = 0;

    private int soakTicks = 0;
    private long soakStartNanos = 0L;
    private double soakDurationSeconds = 0.0;
    private double distanceFlownBlocks = 0.0;
    private long fpsSampleSum = 0L;
    private int fpsSampleCount = 0;
    private int completedChunksAfterSoak = 0;
    private String chunkBackendName = "unknown";
    private final List<String> pupilDebugStrings = new ArrayList<>();

    @Override
    public void onInitializeClient() {
        String prop = System.getProperty("cornea.m2OutputDir");
        if (prop == null || prop.trim().isEmpty()) {
            LOGGER.info("M2 capture harness loaded without cornea.m2OutputDir; staying idle.");
            return;
        }
        outputDir = new File(prop);
        if (!outputDir.exists() && !outputDir.mkdirs()) {
            throw new IllegalStateException("Failed to create M2 output directory: " + outputDir);
        }
        LOGGER.info("M2 capture harness active; outputDir={}", outputDir.getAbsolutePath());
        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
    }

    private void onClientTick(Minecraft mc) {
        if (phase == Phase.DONE) {
            return;
        }
        if (mc.options != null) {
            if (!initializedOptions) {
                mc.options.pauseOnLostFocus = false;
                mc.options.renderDistance = 8;
                mc.options.hideGui = false;
                mc.options.renderDebug = false;
                initializedOptions = true;
            }
            mc.options.tutorialStep = TutorialSteps.NONE;
            mc.getToasts().clear();
        }

        try {
            tickStateMachine(mc);
        } catch (Throwable t) {
            LOGGER.error("M2 capture failed in phase {}", phase, t);
            phase = Phase.DONE;
            mc.stop();
        }
    }

    private void tickStateMachine(Minecraft mc) throws IOException {
        switch (phase) {
            case WAIT_TITLE_SCREEN: {
                if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                    if (++waitTicks >= 45) {
                        transition(Phase.CREATE_WORLD);
                    }
                }
                break;
            }
            case CREATE_WORLD: {
                File worldDir = new File(new File(mc.gameDirectory, "saves"), WORLD_FOLDER_NAME);
                deleteRecursive(worldDir);
                LevelSettings settings = new LevelSettings(
                        "Pupil M2 Verification",
                        GameType.CREATIVE,
                        false,
                        Difficulty.PEACEFUL,
                        true,
                        new GameRules(),
                        DataPackConfig.DEFAULT
                );
                WorldGenSettings worldGen = WorldGenSettings.makeDefault()
                        .withSeed(false, OptionalLong.of(WORLD_SEED));
                mc.createLevel(WORLD_FOLDER_NAME, settings, RegistryAccess.builtin(), worldGen);
                transition(Phase.WAIT_WORLD_JOIN);
                break;
            }
            case WAIT_WORLD_JOIN: {
                if (mc.level != null && mc.player != null && mc.getSingleplayerServer() != null) {
                    if (++waitTicks >= 40) {
                        transition(Phase.BUILD_STATIONS);
                    }
                }
                break;
            }
            case BUILD_STATIONS: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    IntegratedServer server = mc.getSingleplayerServer();
                    server.execute(() -> prepareWorldStations(server));
                }
                if (++waitTicks >= 25) {
                    transition(Phase.WAIT_BUILD_SETTLE);
                }
                break;
            }
            case WAIT_BUILD_SETTLE: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    teleportPlayer(mc, Level.OVERWORLD, baseX + 0.5, baseY + 1.5, baseZ + 1.5, 180.0f, 8.0f);
                }
                snapClientLook(mc, 180.0f, 8.0f);
                if (waitUntilChunksReady(mc, 50, 120)) {
                    transition(Phase.SCENE_OVERWORLD_DAY);
                }
                break;
            }
            case SCENE_OVERWORLD_DAY: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    mc.options.renderDebug = false;
                    mc.options.renderDistance = 8;
                    runCommand(mc, "time set 6000");
                    runCommand(mc, "weather clear 6000");
                    teleportPlayer(mc, Level.OVERWORLD, baseX + 0.5, baseY + 1.5, baseZ + 1.5, 180.0f, 8.0f);
                }
                snapClientLook(mc, 180.0f, 8.0f);
                if (waitUntilChunksReady(mc, 35, 100)) {
                    recordBackendMetadata();
                    capture(mc, "01_overworld_day.png");
                    transition(Phase.SCENE_OVERWORLD_F3);
                }
                break;
            }
            case SCENE_OVERWORLD_F3: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    mc.options.renderDebug = true;
                }
                snapClientLook(mc, 180.0f, 8.0f);
                if (++waitTicks >= 15) {
                    capture(mc, "02_overworld_f3.png");
                    mc.options.renderDebug = false;
                    transition(Phase.SCENE_PUPIL_OPTIONS_GUI);
                }
                break;
            }
            case SCENE_PUPIL_OPTIONS_GUI: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    mc.setScreen(new SodiumOptionsGUI(null));
                }
                if (++waitTicks >= 15) {
                    capture(mc, "03_pupil_options_gui.png");
                    mc.setScreen(null);
                    transition(Phase.SCENE_SUNSET_FOG);
                }
                break;
            }
            case SCENE_SUNSET_FOG: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    mc.options.renderDistance = 5;
                    mc.levelRenderer.allChanged();
                    runCommand(mc, "time set 12700");
                    teleportPlayer(mc, Level.OVERWORLD, baseX + 0.5, baseY + 1.5, baseZ + 1.5, 180.0f, 3.0f);
                }
                snapClientLook(mc, 180.0f, 3.0f);
                if (waitUntilChunksReady(mc, 50, 110)) {
                    capture(mc, "04_overworld_sunset_fog.png");
                    mc.options.renderDistance = 8;
                    mc.levelRenderer.allChanged();
                    transition(Phase.SCENE_UNDERWATER_FOG);
                }
                break;
            }
            case SCENE_UNDERWATER_FOG: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    runCommand(mc, "time set 6000");
                    teleportPlayer(mc, Level.OVERWORLD, baseX + 24.5, baseY - 3.2, baseZ + 3.5, 180.0f, 6.0f);
                }
                snapClientLook(mc, 180.0f, 6.0f);
                if (waitUntilChunksReady(mc, 45, 100)) {
                    capture(mc, "05_underwater_fog.png");
                    transition(Phase.SCENE_NETHER);
                }
                break;
            }
            case SCENE_NETHER: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    teleportPlayer(mc, Level.NETHER, netherX + 0.5, netherY + 1.0, netherZ + 0.5, 180.0f, 8.0f);
                }
                snapClientLook(mc, 180.0f, 8.0f);
                if (waitUntilChunksReady(mc, 80, 140)) {
                    capture(mc, "06_nether.png");
                    transition(Phase.SCENE_END);
                }
                break;
            }
            case SCENE_END: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    IntegratedServer server = mc.getSingleplayerServer();
                    server.execute(() -> prepareEndPlatform(server));
                    teleportPlayer(mc, Level.END, 34.5, 72.0, 34.5, 135.0f, 8.0f);
                }
                snapClientLook(mc, 135.0f, 8.0f);
                if (waitUntilChunksReady(mc, 80, 150)) {
                    capture(mc, "07_end.png");
                    transition(Phase.SOAK_PREPARE);
                }
                break;
            }
            case SOAK_PREPARE: {
                if (!stepPrepared) {
                    stepPrepared = true;
                    teleportPlayer(mc, Level.OVERWORLD, baseX + 0.5, baseY + 24.0, baseZ + 0.5, 180.0f, 15.0f);
                    enableFlying(mc);
                }
                snapClientLook(mc, 180.0f, 15.0f);
                if (waitUntilChunksReady(mc, 40, 100)) {
                    soakTicks = 0;
                    soakStartNanos = System.nanoTime();
                    fpsSampleSum = 0L;
                    fpsSampleCount = 0;
                    distanceFlownBlocks = 0.0;
                    transition(Phase.SOAK_FLIGHT);
                }
                break;
            }
            case SOAK_FLIGHT: {
                soakTicks++;
                double stepZ = 1.5;
                double targetZ = baseZ + 0.5 - (soakTicks * stepZ);
                double targetX = baseX + 0.5 + Math.sin(soakTicks * 0.08) * 10.0;
                double targetY = baseY + 26.0;
                distanceFlownBlocks += stepZ;

                final int tickSnapshot = soakTicks;
                final int editX = (int) Math.floor(targetX);
                final int editY = baseY + 12;
                final int editZ = (int) Math.floor(targetZ - 24.0);

                IntegratedServer server = mc.getSingleplayerServer();
                String playerName = mc.player.getGameProfile().getName();
                server.execute(() -> {
                    ServerLevel overworld = server.getLevel(Level.OVERWORLD);
                    ServerPlayer sp = server.getPlayerList().getPlayerByName(playerName);
                    if (overworld != null && sp != null) {
                        sp.abilities.mayfly = true;
                        sp.abilities.flying = true;
                        sp.onUpdateAbilities();
                        sp.teleportTo(overworld, targetX, targetY, targetZ, 180.0f, 15.0f);
                        if (tickSnapshot % 10 == 0) {
                            BlockState marker = (tickSnapshot % 20 == 0)
                                    ? Blocks.GLOWSTONE.defaultBlockState()
                                    : Blocks.OAK_LEAVES.defaultBlockState();
                            overworld.setBlockAndUpdate(new BlockPos(editX, editY, editZ), marker);
                            overworld.setBlockAndUpdate(new BlockPos(editX + 1, editY, editZ), Blocks.STONE_BRICKS.defaultBlockState());
                        } else if (tickSnapshot % 10 == 5) {
                            overworld.setBlockAndUpdate(new BlockPos(editX, editY, editZ), Blocks.AIR.defaultBlockState());
                        }
                    }
                });

                enableFlying(mc);
                snapClientLook(mc, 180.0f, 15.0f);

                int sampledFps = parseLeadingFps(mc.fpsString);
                if (sampledFps > 0) {
                    fpsSampleSum += sampledFps;
                    fpsSampleCount++;
                }

                if (soakTicks >= SOAK_TOTAL_TICKS) {
                    soakDurationSeconds = (System.nanoTime() - soakStartNanos) / 1_000_000_000.0;
                    transition(Phase.SOAK_SETTLE);
                }
                break;
            }
            case SOAK_SETTLE: {
                snapClientLook(mc, 180.0f, 15.0f);
                if (waitUntilChunksReady(mc, 40, 120)) {
                    completedChunksAfterSoak = SodiumWorldRenderer.getInstance().getVisibleChunkCount();
                    capture(mc, "08_post_flight_soak.png");
                    transition(Phase.FINISH);
                }
                break;
            }
            case FINISH: {
                writeReport();
                LOGGER.info("Captured {} M2 scenes into {} (glErrorCount={})",
                        capturedScenes.size(), outputDir.getAbsolutePath(), GlCoreContext.get().getGlErrorCount());
                phase = Phase.DONE;
                mc.stop();
                break;
            }
            case DONE:
            default:
                break;
        }
    }

    private void enableFlying(Minecraft mc) {
        if (mc.player != null && mc.player.abilities != null) {
            mc.player.abilities.mayfly = true;
            mc.player.abilities.flying = true;
        }
    }

    private void recordBackendMetadata() {
        SodiumWorldRenderer wr = SodiumWorldRenderer.getInstance();
        ChunkRenderBackend<?> backend = wr.getChunkRenderer();
        if (backend != null) {
            chunkBackendName = backend.getRendererName();
            pupilDebugStrings.clear();
            pupilDebugStrings.add("Chunk Renderer: " + chunkBackendName);
            pupilDebugStrings.addAll(backend.getDebugStrings());
        }
    }

    private void prepareWorldStations(IntegratedServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            throw new IllegalStateException("Overworld level is null");
        }

        runServerCommand(server, "gamerule doDaylightCycle false");
        runServerCommand(server, "gamerule doWeatherCycle false");
        runServerCommand(server, "gamerule doMobSpawning false");
        runServerCommand(server, "gamerule doFireTick false");
        runServerCommand(server, "gamerule randomTickSpeed 0");
        runServerCommand(server, "gamerule sendCommandFeedback false");
        runServerCommand(server, "gamerule announceAdvancements false");
        runServerCommand(server, "time set 6000");
        runServerCommand(server, "weather clear 6000");

        int[] site = findOverworldSite(overworld);
        baseX = site[0];
        baseZ = site[1];
        baseY = Math.max(64, overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, baseX, baseZ));
        LOGGER.info("Selected M2 Overworld site at ({}, {}, {})", baseX, baseY, baseZ);

        // Foreground pad & showcase testing cutout (leaves, flowers, tall grass, glass) + translucency (water)
        fillSolid(overworld, baseX - 5, baseY - 2, baseZ - 11, baseX + 5, baseY, baseZ + 2, Blocks.GRASS_BLOCK.defaultBlockState());
        fillAir(overworld, baseX - 5, baseY + 1, baseZ - 11, baseX + 5, baseY + 7, baseZ + 2);
        fillSolid(overworld, baseX - 2, baseY, baseZ - 1, baseX + 2, baseY, baseZ + 2, Blocks.STONE_BRICKS.defaultBlockState());

        // Cutout foliage arch on left
        overworld.setBlockAndUpdate(new BlockPos(baseX - 4, baseY + 1, baseZ - 6), Blocks.OAK_LOG.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(baseX - 4, baseY + 2, baseZ - 6), Blocks.OAK_LOG.defaultBlockState());
        fillSolid(overworld, baseX - 5, baseY + 3, baseZ - 7, baseX - 3, baseY + 4, baseZ - 5, Blocks.OAK_LEAVES.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(baseX - 2, baseY + 1, baseZ - 5), Blocks.GRASS.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(baseX - 1, baseY + 1, baseZ - 5), Blocks.POPPY.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(baseX, baseY + 1, baseZ - 5), Blocks.DANDELION.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(baseX - 2, baseY + 1, baseZ - 7), Blocks.GLASS.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(baseX - 2, baseY + 2, baseZ - 7), Blocks.GLASS.defaultBlockState());

        // Translucent water showcase basin on right
        fillSolid(overworld, baseX + 1, baseY - 2, baseZ - 9, baseX + 5, baseY - 2, baseZ - 4, Blocks.PRISMARINE_BRICKS.defaultBlockState());
        fillSolid(overworld, baseX + 1, baseY - 1, baseZ - 9, baseX + 5, baseY, baseZ - 4, Blocks.WATER.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(baseX + 3, baseY - 2, baseZ - 6), Blocks.SEA_LANTERN.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(baseX + 2, baseY + 1, baseZ - 4), Blocks.TORCH.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(baseX - 2, baseY + 1, baseZ - 4), Blocks.TORCH.defaultBlockState());

        // Deep underwater kelp/seagrass tank at (baseX + 24, baseY, baseZ)
        int ux = baseX + 24;
        fillSolid(overworld, ux - 5, baseY - 8, baseZ - 10, ux + 5, baseY, baseZ + 6, Blocks.STONE_BRICKS.defaultBlockState());
        fillAir(overworld, ux - 4, baseY + 1, baseZ - 9, ux + 4, baseY + 4, baseZ + 5);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -9; dz <= 5; dz++) {
                overworld.setBlockAndUpdate(new BlockPos(ux + dx, baseY - 7, baseZ + dz),
                        ((dx + dz) & 1) == 0 ? Blocks.SAND.defaultBlockState() : Blocks.PRISMARINE_BRICKS.defaultBlockState());
                for (int dy = -6; dy <= 0; dy++) {
                    overworld.setBlockAndUpdate(new BlockPos(ux + dx, baseY + dy, baseZ + dz), Blocks.WATER.defaultBlockState());
                }
            }
        }
        overworld.setBlockAndUpdate(new BlockPos(ux - 2, baseY - 7, baseZ - 4), Blocks.SEA_LANTERN.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(ux + 2, baseY - 7, baseZ - 6), Blocks.SEA_LANTERN.defaultBlockState());
        for (int yOff = -6; yOff <= -3; yOff++) {
            overworld.setBlockAndUpdate(new BlockPos(ux - 1, baseY + yOff, baseZ - 3), Blocks.KELP_PLANT.defaultBlockState());
            overworld.setBlockAndUpdate(new BlockPos(ux + 2, baseY + yOff, baseZ - 4), Blocks.KELP_PLANT.defaultBlockState());
        }
        overworld.setBlockAndUpdate(new BlockPos(ux, baseY - 6, baseZ - 2), Blocks.SEAGRASS.defaultBlockState());
        overworld.setBlockAndUpdate(new BlockPos(ux + 1, baseY - 6, baseZ - 3), Blocks.SEAGRASS.defaultBlockState());

        // Nether cavern balcony
        ServerLevel nether = server.getLevel(Level.NETHER);
        if (nether != null) {
            int[] nSite = findNetherCavern(nether);
            netherX = nSite[0];
            netherY = nSite[1];
            netherZ = nSite[2];
            fillSolid(nether, netherX - 2, netherY, netherZ - 2, netherX + 2, netherY, netherZ + 2, Blocks.OBSIDIAN.defaultBlockState());
            fillAir(nether, netherX - 3, netherY + 1, netherZ - 8, netherX + 3, netherY + 5, netherZ + 3);
            nether.setBlockAndUpdate(new BlockPos(netherX - 2, netherY + 1, netherZ - 2), Blocks.GLOWSTONE.defaultBlockState());
            nether.setBlockAndUpdate(new BlockPos(netherX + 2, netherY + 1, netherZ - 2), Blocks.GLOWSTONE.defaultBlockState());
            nether.setBlockAndUpdate(new BlockPos(netherX + 3, netherY + 3, netherZ - 9), Blocks.NETHERRACK.defaultBlockState());
            nether.setBlockAndUpdate(new BlockPos(netherX + 2, netherY + 3, netherZ - 9), Blocks.LAVA.defaultBlockState());
        }
    }

    private void prepareEndPlatform(IntegratedServer server) {
        ServerLevel end = server.getLevel(Level.END);
        if (end != null) {
            fillSolid(end, 32, 70, 32, 36, 70, 36, Blocks.OBSIDIAN.defaultBlockState());
            fillAir(end, 32, 71, 32, 36, 75, 36);
            end.setBlockAndUpdate(new BlockPos(33, 71, 33), Blocks.TORCH.defaultBlockState());
            end.setBlockAndUpdate(new BlockPos(35, 71, 35), Blocks.TORCH.defaultBlockState());
        }
    }

    private int[] findOverworldSite(ServerLevel level) {
        int[] fallback = null;
        for (int radius = 0; radius <= 768; radius += 48) {
            for (int dx = -radius; dx <= radius; dx += 48) {
                for (int dz = -radius; dz <= radius; dz += 48) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius && radius != 0) {
                        continue;
                    }
                    Biome biome = level.getBiome(new BlockPos(dx, 70, dz));
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, dx, dz);
                    if (biome.getPrecipitation() == Biome.Precipitation.RAIN && y >= 64 && y <= 90) {
                        if (fallback == null) {
                            fallback = new int[]{dx, dz};
                        }
                        int y16 = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, dx, dz - 16);
                        int y32 = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, dx, dz - 32);
                        if (y16 <= y + 2 && y32 <= y + 4) {
                            return new int[]{dx, dz};
                        }
                    }
                }
            }
        }
        return fallback != null ? fallback : new int[]{0, 0};
    }

    private int[] findNetherCavern(ServerLevel nether) {
        int bestX = 0;
        int bestY = 64;
        int bestZ = 0;
        int bestAir = -1;
        int[] coords = {0, 48, -48, 96, -96};
        int[] ys = {56, 66, 76};
        for (int cx : coords) {
            for (int cz : coords) {
                for (int cy : ys) {
                    int air = 0;
                    for (int dx = -3; dx <= 3; dx++) {
                        for (int dy = 1; dy <= 4; dy++) {
                            for (int dz = -12; dz <= -1; dz++) {
                                if (nether.isEmptyBlock(new BlockPos(cx + dx, cy + dy, cz + dz))) {
                                    air++;
                                }
                            }
                        }
                    }
                    if (air > bestAir) {
                        bestAir = air;
                        bestX = cx;
                        bestY = cy;
                        bestZ = cz;
                    }
                }
            }
        }
        return new int[]{bestX, bestY, bestZ};
    }

    private void transition(Phase next) {
        phase = next;
        waitTicks = 0;
        stepPrepared = false;
    }

    private boolean waitUntilChunksReady(Minecraft mc, int minTicks, int maxTicks) {
        waitTicks++;
        if (waitTicks < minTicks) {
            return false;
        }
        return mc.levelRenderer.hasRenderedAllChunks() || waitTicks >= maxTicks;
    }

    private void capture(Minecraft mc, String fileName) throws IOException {
        mc.options.tutorialStep = TutorialSteps.NONE;
        mc.getToasts().clear();
        RenderTarget target = mc.getMainRenderTarget();
        File outFile = new File(outputDir, fileName);
        try (NativeImage image = Screenshot.takeScreenshot(target.width, target.height, target)) {
            image.writeToFile(outFile);
        }
        capturedScenes.add(fileName);
        LOGGER.info("Captured M2 scene {} ({}x{}, glErrors={})",
                fileName, target.width, target.height, GlCoreContext.get().getGlErrorCount());
    }

    private void fillSolid(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    level.setBlockAndUpdate(new BlockPos(x, y, z), state);
                }
            }
        }
    }

    private void fillAir(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1) {
        fillSolid(level, x0, y0, z0, x1, y1, z1, Blocks.AIR.defaultBlockState());
    }

    private void teleportPlayer(Minecraft mc, net.minecraft.resources.ResourceKey<Level> dimension,
                                double x, double y, double z, float yaw, float pitch) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            return;
        }
        String playerName = mc.player.getGameProfile().getName();
        server.execute(() -> {
            ServerLevel target = server.getLevel(dimension);
            ServerPlayer sp = server.getPlayerList().getPlayerByName(playerName);
            if (target != null && sp != null) {
                sp.teleportTo(target, x, y, z, yaw, pitch);
            }
        });
    }

    private void snapClientLook(Minecraft mc, float yaw, float pitch) {
        if (mc.player == null) {
            return;
        }
        mc.player.yRot = yaw;
        mc.player.yRotO = yaw;
        mc.player.yHeadRot = yaw;
        mc.player.yHeadRotO = yaw;
        mc.player.xRot = pitch;
        mc.player.xRotO = pitch;
    }

    private void runCommand(Minecraft mc, String command) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> runServerCommand(server, command));
        }
    }

    private void runServerCommand(IntegratedServer server, String command) {
        server.getCommands().performCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static int parseLeadingFps(String fpsString) {
        if (fpsString == null || fpsString.isEmpty()) {
            return -1;
        }
        int end = 0;
        while (end < fpsString.length() && Character.isDigit(fpsString.charAt(end))) {
            end++;
        }
        if (end == 0) {
            return -1;
        }
        try {
            return Integer.parseInt(fpsString.substring(0, end));
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private void writeReport() throws IOException {
        String loaderVersion = FabricLoader.getInstance()
                .getModContainer("fabricloader")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        double avgFps = fpsSampleCount > 0 ? (double) fpsSampleSum / fpsSampleCount : 0.0;
        StringBuilder scenesJson = new StringBuilder();
        for (int i = 0; i < capturedScenes.size(); i++) {
            if (i > 0) {
                scenesJson.append(",\n");
            }
            scenesJson.append("    \"").append(escapeJson(capturedScenes.get(i))).append("\"");
        }
        StringBuilder debugJson = new StringBuilder();
        for (int i = 0; i < pupilDebugStrings.size(); i++) {
            if (i > 0) {
                debugJson.append(",\n");
            }
            debugJson.append("    \"").append(escapeJson(pupilDebugStrings.get(i))).append("\"");
        }

        String json = String.format(Locale.ROOT,
                "{\n"
                        + "  \"minecraftVersion\": \"1.16.1\",\n"
                        + "  \"fabricLoaderVersion\": \"%s\",\n"
                        + "  \"lwjglVersion\": \"%s\",\n"
                        + "  \"javaVersion\": \"%s\",\n"
                        + "  \"osArch\": \"%s\",\n"
                        + "  \"glVendor\": \"%s\",\n"
                        + "  \"glRenderer\": \"%s\",\n"
                        + "  \"glVersion\": \"%s\",\n"
                        + "  \"glErrorCount\": %d,\n"
                        + "  \"chunkBackendName\": \"%s\",\n"
                        + "  \"pupilDebugStrings\": [\n%s\n  ],\n"
                        + "  \"soakTicks\": %d,\n"
                        + "  \"soakDurationSeconds\": %.2f,\n"
                        + "  \"soakAvgFps\": %.1f,\n"
                        + "  \"distanceFlownBlocks\": %.1f,\n"
                        + "  \"completedChunksAfterSoak\": %d,\n"
                        + "  \"worldSeed\": %d,\n"
                        + "  \"scenes\": [\n%s\n  ]\n"
                        + "}\n",
                escapeJson(loaderVersion),
                escapeJson(Version.getVersion()),
                escapeJson(System.getProperty("java.version", "unknown")),
                escapeJson(System.getProperty("os.arch", "unknown")),
                escapeJson(GlUtil.getVendor()),
                escapeJson(GlUtil.getRenderer()),
                escapeJson(GlUtil.getOpenGLVersion()),
                GlCoreContext.get().getGlErrorCount(),
                escapeJson(chunkBackendName),
                debugJson.toString(),
                soakTicks,
                soakDurationSeconds,
                avgFps,
                distanceFlownBlocks,
                completedChunksAfterSoak,
                WORLD_SEED,
                scenesJson.toString());
        Files.write(new File(outputDir, "report.json").toPath(), json.getBytes(StandardCharsets.UTF_8));
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private static void deleteRecursive(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursive(child);
            }
        }
        file.delete();
    }
}
