package dev.cornea.pupil.client.gui.options.control;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cornea.pupil.client.gui.options.Option;
import dev.cornea.pupil.client.gui.theme.AnimatedValue;
import dev.cornea.pupil.client.gui.theme.Theme;
import dev.cornea.pupil.client.util.Dim2i;

public class TickBoxControl implements Control<Boolean> {
    private final Option<Boolean> option;

    public TickBoxControl(Option<Boolean> option) {
        this.option = option;
    }

    @Override
    public ControlElement<Boolean> createElement(Dim2i dim) {
        return new TickBoxControlElement(this.option, dim);
    }

    @Override
    public Option<Boolean> getOption() {
        return this.option;
    }

    private static class TickBoxControlElement extends ControlElement<Boolean> {
        private final AnimatedValue position = new AnimatedValue(Theme.SWITCH_TIME);

        public TickBoxControlElement(Option<Boolean> option, Dim2i dim) {
            super(option, dim);
        }

        @Override
        protected int getControlWidth() {
            return Theme.SWITCH_WIDTH;
        }

        @Override
        public void render(PoseStack matrixStack, int mouseX, int mouseY, float delta) {
            super.render(matrixStack, mouseX, mouseY, delta);

            Theme.drawSwitch(matrixStack, this.getRight() - Theme.SWITCH_WIDTH, this.dim.getCenterY() - Theme.SWITCH_HEIGHT / 2,
                    this.position.follow(this.option.getValue() ? 1 : 0), this.accent, this.option.isAvailable());
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (this.option.isAvailable() && button == 0 && this.dim.containsCursor(mouseX, mouseY)) {
                this.option.setValue(!this.option.getValue());
                this.playClickSound();

                return true;
            }

            return false;
        }
    }
}
