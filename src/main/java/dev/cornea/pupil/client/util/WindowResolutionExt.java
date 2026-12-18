/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.util;

/**
 * Separates the internal render resolution from the OS window's backing framebuffer size when a custom resolution is
 * chosen in windowed mode (including when filling the screen with the window).
 */
public interface WindowResolutionExt {
    /** The real backing-store width of the OS window, in pixels. */
    int pupil$getActualFramebufferWidth();

    /** The real backing-store height of the OS window, in pixels. */
    int pupil$getActualFramebufferHeight();

    /** Re-applies the active resolution setting and resizes render targets if it changed. */
    void pupil$updateRenderResolution();
}
