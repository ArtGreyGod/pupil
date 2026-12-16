package dev.cornea.pupil.client.gui.widgets;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cornea.pupil.client.gui.theme.Theme;
import dev.cornea.pupil.client.util.Dim2i;
import net.minecraft.client.gui.components.Widget;

public class FlatButtonWidget extends AbstractWidget implements Widget {
    private final Dim2i dim;
    private final String label;
    private final int accent;
    private final Runnable action;

    private boolean enabled = true;
    private boolean visible = true;

    /** @param accent the color of the button, or 0 for a neutral one */
    public FlatButtonWidget(Dim2i dim, String label, int accent, Runnable action) {
        this.dim = dim;
        this.label = label;
        this.accent = accent;
        this.action = action;
    }

    @Override
    public void render(PoseStack matrixStack, int mouseX, int mouseY, float delta) {
        if (!this.visible) {
            return;
        }

        Theme.drawButton(matrixStack, this.dim.getOriginX(), this.dim.getOriginY(), this.dim.getWidth(), this.dim.getHeight(), this.accent,
                this.enabled, this.dim.containsCursor(mouseX, mouseY));
        Theme.drawCenteredText(matrixStack, Theme.trim(this.label, this.dim.getWidth() - 4), this.dim.getCenterX(), this.dim.getCenterY() - 4,
                this.enabled ? Theme.TEXT : Theme.TEXT_DIM);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!this.enabled || !this.visible) {
            return false;
        }

        if (button == 0 && this.dim.containsCursor(mouseX, mouseY)) {
            this.playClickSound();
            this.action.run();

            return true;
        }

        return false;
    }

    public String getLabel() {
        return this.label;
    }

    public Dim2i getDimensions() {
        return this.dim;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }
}
