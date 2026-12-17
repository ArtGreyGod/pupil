package dev.cornea.pupil.mixin.features.particle.fast_render;

import dev.cornea.pupil.client.render.particle.ParticleClock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Particle.class)
public class MixinParticle {
    @Shadow
    @Final
    protected ClientLevel level;

    @Shadow
    protected double x, y, z;

    @Unique
    private int light;

    /** When the light was looked up. */
    @Unique
    private int lightTick = -1;

    /**
     * @reason Look up the light once per tick, not once per frame
     * @author Cornea Contributors
     */
    @Overwrite
    protected int getLightColor(float tickDelta) {
        if (this.lightTick != ParticleClock.getTicks()) {
            BlockPos pos = new BlockPos(this.x, this.y, this.z);
            this.light = this.level.hasChunkAt(pos) ? LevelRenderer.getLightColor(this.level, pos) : 0;
            this.lightTick = ParticleClock.getTicks();
        }

        return this.light;
    }
}
