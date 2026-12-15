package dev.cornea.pupil.client.world.cloned;

import dev.cornea.pupil.client.world.cloned.palette.ClonedPalette;

public interface PackedIntegerArrayExtended {
    <T> void copyUsingPalette(T[] out, ClonedPalette<T> palette);
}
