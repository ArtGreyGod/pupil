/*
 * Part of Pupil. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Speedrunners find structures with the numbers and the pie chart of the debug screen. If the setting is on, these are
 * like in unmodified Minecraft. Some optimizations have to pause for that, but only while the player is looking.
 */
public class SpeedrunF3 {
    /** Whether the numbers have to be right: entities behind walls are counted, and chunks behind the fog. */
    public static boolean isDebugScreenOpen() {
        Options options = Minecraft.getInstance().options;

        return SodiumClientMod.options().advanced.speedrunF3 && options != null && options.renderDebug && !options.hideGui;
    }

    /** Whether the pie chart has to be right: everything is drawn at the same time as in Minecraft, and no names are added. */
    public static boolean isPieChartOpen() {
        return isDebugScreenOpen() && Minecraft.getInstance().options.renderDebugCharts;
    }

    /** For parts that Minecraft doesn't have. Use the returned one for push and pop, so that they match. */
    public static ProfilerFiller hideFromPieChart(ProfilerFiller profiler) {
        return isPieChartOpen() ? InactiveProfiler.INSTANCE : profiler;
    }
}
