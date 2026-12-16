/*
 * Part of Pupil, based on Sodium by CaffeineMC. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.gui.theme;

/** Glides towards a value instead of jumping to it. Independent of the frame rate. */
public class AnimatedValue {
    /** If it wasn't drawn for this long, it was off the screen, and shouldn't move when it comes back. */
    private static final double MAX_PAUSE = 250.0D;

    private final double speed;
    private double value;
    private long lastUpdate;

    /** @param milliseconds about how long it takes to arrive */
    public AnimatedValue(double milliseconds) {
        // After three time constants, 95% of the way is done.
        this.speed = 3.0D / milliseconds;
    }

    /** Call this once per frame. */
    public float follow(double target) {
        return this.follow(target, System.nanoTime());
    }

    float follow(double target, long now) {
        double elapsed = (now - this.lastUpdate) / 1_000_000.0D;

        if (this.lastUpdate == 0 || elapsed > MAX_PAUSE || Math.abs(target - this.value) < 0.002D) {
            this.value = target;
        } else {
            this.value += (target - this.value) * (1.0D - Math.exp(-elapsed * this.speed));
        }

        this.lastUpdate = now;

        return (float) this.value;
    }
}
