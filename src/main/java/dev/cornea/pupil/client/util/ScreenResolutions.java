package dev.cornea.pupil.client.util;

import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The screen sizes that the player can choose from. One choice covers both window modes: it is the video mode in
 * fullscreen and the size of the window otherwise.
 *
 * <p>Vanilla already saves both values in options.txt and applies them at startup, so nothing else needs to be stored.
 */
public final class ScreenResolutions {
    private static final int DEFAULT = 0;

    /** Null stands for the default: the desktop's own video mode, and whatever size the window has. */
    private final List<Size> sizes;

    private ScreenResolutions(List<Size> sizes) {
        this.sizes = sizes;
    }

    public static ScreenResolutions detect() {
        List<Size> available = new ArrayList<>();
        Monitor monitor = Minecraft.getInstance().getWindow().findBestMonitor();

        if (monitor != null) {
            for (int i = 0; i < monitor.getModeCount(); i++) {
                add(available, monitor.getMode(i).getWidth(), monitor.getMode(i).getHeight());
            }
        }

        // The saved size might come from another monitor, or from editing options.txt.
        Options options = Minecraft.getInstance().options;
        if (options.overrideWidth > 0 && options.overrideHeight > 0) {
            add(available, options.overrideWidth, options.overrideHeight);
        }

        available.sort(Comparator.<Size>comparingInt(size -> size.width).thenComparingInt(size -> size.height));

        List<Size> sizes = new ArrayList<>(Collections.singletonList(null));
        sizes.addAll(available);

        return new ScreenResolutions(sizes);
    }

    private static void add(List<Size> sizes, int width, int height) {
        if (sizes.stream().noneMatch(size -> size.matches(width, height))) {
            sizes.add(new Size(width, height));
        }
    }

    public List<String> getNames() {
        return this.sizes.stream()
                .map(size -> size == null ? "Default" : size.width + "x" + size.height)
                .collect(Collectors.toList());
    }

    public int getSelected(Options options) {
        Optional<VideoMode> mode = Minecraft.getInstance().getWindow().getPreferredFullscreenVideoMode();
        int width = options.overrideWidth > 0 ? options.overrideWidth : mode.map(VideoMode::getWidth).orElse(0);
        int height = options.overrideHeight > 0 ? options.overrideHeight : mode.map(VideoMode::getHeight).orElse(0);

        for (int i = DEFAULT + 1; i < this.sizes.size(); i++) {
            if (this.sizes.get(i).matches(width, height)) {
                return i;
            }
        }

        return DEFAULT;
    }

    public void select(Options options, int index) {
        Window window = Minecraft.getInstance().getWindow();
        Size size = this.sizes.get(index);

        options.overrideWidth = size == null ? 0 : size.width;
        options.overrideHeight = size == null ? 0 : size.height;
        window.setPreferredFullscreenVideoMode(size == null ? Optional.empty() : findVideoMode(window, size));

        if (window.isFullscreen()) {
            window.changeFullscreenVideoMode();

            if (size != null) {
                // Used when leaving fullscreen
                window.windowedWidth = size.width;
                window.windowedHeight = size.height;
            }
        } else {
            // Keep a filled or maximized window filling the screen, and don't try to grow a window past the work area.
            if (size != null && !isFillingScreen(window) && fitsInWorkArea(window, size)) {
                GLFW.glfwSetWindowSize(window.getWindow(), size.width, size.height);
                center(window, size);
            }

            if ((Object) window instanceof WindowResolutionExt) {
                ((WindowResolutionExt) (Object) window).pupil$updateRenderResolution();
            }
        }
    }

    private static boolean isFillingScreen(Window window) {
        if (GLFW.glfwGetWindowAttrib(window.getWindow(), GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE) {
            return true;
        }

        Monitor monitor = window.findBestMonitor();
        if (monitor == null) {
            return false;
        }

        int[] wx = new int[1], wy = new int[1], ww = new int[1], wh = new int[1];
        GLFW.glfwGetMonitorWorkarea(monitor.getMonitor(), wx, wy, ww, wh);
        int[] left = new int[1], top = new int[1], right = new int[1], bottom = new int[1];
        GLFW.glfwGetWindowFrameSize(window.getWindow(), left, top, right, bottom);

        int outerWidth = window.getScreenWidth() + left[0] + right[0];
        int outerHeight = window.getScreenHeight() + top[0] + bottom[0];

        // macOS "Window -> Fill" and tiling resize the outer window frame to the work area without setting GLFW_MAXIMIZED.
        return ww[0] > 0 && wh[0] > 0
                && outerWidth >= ww[0] - 16
                && outerHeight >= wh[0] - 16;
    }

    private static boolean fitsInWorkArea(Window window, Size size) {
        Monitor monitor = window.findBestMonitor();
        if (monitor == null) {
            return true;
        }

        int[] wx = new int[1], wy = new int[1], ww = new int[1], wh = new int[1];
        GLFW.glfwGetMonitorWorkarea(monitor.getMonitor(), wx, wy, ww, wh);

        return ww[0] <= 0 || wh[0] <= 0 || (size.width <= ww[0] && size.height <= wh[0]);
    }

    private static Optional<VideoMode> findVideoMode(Window window, Size size) {
        Monitor monitor = window.findBestMonitor();
        VideoMode best = null;

        if (monitor != null) {
            for (int i = 0; i < monitor.getModeCount(); i++) {
                VideoMode mode = monitor.getMode(i);

                if (size.matches(mode.getWidth(), mode.getHeight())
                        && (best == null || mode.getRefreshRate() > best.getRefreshRate())) {
                    best = mode;
                }
            }
        }

        return Optional.ofNullable(best);
    }

    private static void center(Window window, Size size) {
        Monitor monitor = window.findBestMonitor();

        if (monitor != null) {
            VideoMode desktop = monitor.getCurrentMode();

            GLFW.glfwSetWindowPos(window.getWindow(),
                    monitor.getX() + Math.max(0, (desktop.getWidth() - size.width) / 2),
                    monitor.getY() + Math.max(0, (desktop.getHeight() - size.height) / 2));
        }
    }

    private static final class Size {
        private final int width;
        private final int height;

        private Size(int width, int height) {
            this.width = width;
            this.height = height;
        }

        private boolean matches(int width, int height) {
            return this.width == width && this.height == height;
        }
    }
}
