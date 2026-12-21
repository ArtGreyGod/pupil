/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.render;

/**
 * How the finished picture gets into the window. Copying it, without clearing the window first, is faster. But when the
 * graphics card is very busy, for example with a shader pack, some frames then take twice as long, so mods that make it
 * busy can turn this off.
 */
public class FramePresentation {
    private static volatile boolean copy = true;
    private static volatile boolean directAllowed = true;

    public static boolean shouldCopy() {
        return copy;
    }

    public static void setCopy(boolean copy) {
        FramePresentation.copy = copy;
    }

    public static boolean isDirectAllowed() {
        return directAllowed;
    }

    public static void setDirectAllowed(boolean allowed) {
        FramePresentation.directAllowed = allowed;
    }
}
