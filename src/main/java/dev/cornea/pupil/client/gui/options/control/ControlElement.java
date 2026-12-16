package dev.cornea.pupil.client.gui.options.control;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cornea.pupil.client.gui.options.Option;
import dev.cornea.pupil.client.gui.theme.Theme;
import dev.cornea.pupil.client.gui.widgets.AbstractWidget;
import dev.cornea.pupil.client.util.Dim2i;

public abstract class ControlElement<T> extends AbstractWidget {
    protected static final int PADDING = 6;

    protected final Option<T> option;

    protected final Dim2i dim;

    protected boolean hovered;
    protected int accent = Theme.GENERAL;

    public ControlElement(Option<T> option, Dim2i dim) {
        this.option = option;
        this.dim = dim;
    }

    public boolean isHovered() {
        return this.hovered;
    }

    public void setAccent(int accent) {
        this.accent = accent;
    }

    /** The space on the right side that the name can't use. */
    protected abstract int getControlWidth();

    @Override
    public void render(PoseStack matrixStack, int mouseX, int mouseY, float delta) {
        this.hovered = this.dim.containsCursor(mouseX, mouseY);

        if (this.hovered) {
            Theme.highlight(matrixStack, this.dim.getOriginX(), this.dim.getOriginY(), this.dim.getLimitX(), this.dim.getLimitY(), this.accent, false);
        }

        boolean changed = this.option.isAvailable() && this.option.hasChanged();
        String name = Theme.trim(this.option.getName() + (changed ? " *" : ""), this.dim.getWidth() - 2 * PADDING - 4 - this.getControlWidth());

        this.font.drawShadow(matrixStack, name, this.dim.getOriginX() + PADDING, this.getTextY(),
                !this.option.isAvailable() ? Theme.TEXT_DIM : changed ? 0xFFFFD25A : Theme.TEXT);
    }

    protected int getTextY() {
        return this.dim.getCenterY() - 4;
    }

    protected int getRight() {
        return this.dim.getLimitX() - PADDING;
    }

    protected int getValueColor() {
        return this.option.isAvailable() ? Theme.textColor(this.accent) : Theme.TEXT_DIM;
    }

    public Option<T> getOption() {
        return this.option;
    }

    public Dim2i getDimensions() {
        return this.dim;
    }
}
