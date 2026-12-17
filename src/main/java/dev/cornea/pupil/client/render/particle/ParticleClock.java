/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.render.particle;

/** Counts how often particles have moved. Between two ticks, they stay in the same block, so their light stays the same. */
public class ParticleClock {
    private static int ticks;

    public static void tick() {
        ticks++;
    }

    public static int getTicks() {
        return ticks;
    }
}
