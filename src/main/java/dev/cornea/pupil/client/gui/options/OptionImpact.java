package dev.cornea.pupil.client.gui.options;

import net.minecraft.ChatFormatting;

public enum OptionImpact {
    LOW(ChatFormatting.GREEN, "Low"),
    MEDIUM(ChatFormatting.YELLOW, "Medium"),
    HIGH(ChatFormatting.GOLD, "High"),
    EXTREME(ChatFormatting.RED, "Extreme"),
    VARIES(ChatFormatting.WHITE, "Varies");

    private final ChatFormatting color;
    private final String text;

    OptionImpact(ChatFormatting color, String text) {
        this.color = color;
        this.text = text;
    }

    public String toDisplayString() {
        return this.color + this.text;
    }
}
