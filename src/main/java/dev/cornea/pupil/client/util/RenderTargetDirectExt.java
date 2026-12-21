/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.util;

/** Allows rendering the main framebuffer directly into the default window backbuffer (FBO 0). */
public interface RenderTargetDirectExt {
    void pupil$setDirectToScreen(boolean direct);

    boolean pupil$isDirectToScreen();
}
