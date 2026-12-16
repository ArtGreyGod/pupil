package dev.cornea.pupil.client.gui.options.control;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cornea.pupil.client.gui.options.Option;
import dev.cornea.pupil.client.gui.theme.AnimatedValue;
import dev.cornea.pupil.client.gui.theme.Theme;
import dev.cornea.pupil.client.util.Dim2i;
import net.minecraft.util.Mth;
import org.apache.commons.lang3.Validate;

public class SliderControl implements Control<Integer> {
    private final Option<Integer> option;

    private final int min, max, interval;

    private final ControlValueFormatter mode;

    public SliderControl(Option<Integer> option, int min, int max, int interval, ControlValueFormatter mode) {
        Validate.isTrue(max > min, "The maximum value must be greater than the minimum value");
        Validate.isTrue(interval > 0, "The slider interval must be greater than zero");
        Validate.isTrue(((max - min) % interval) == 0, "The maximum value must be divisable by the interval");
        Validate.notNull(mode, "The slider mode must not be null");

        this.option = option;
        this.min = min;
        this.max = max;
        this.interval = interval;
        this.mode = mode;
    }

    @Override
    public ControlElement<Integer> createElement(Dim2i dim) {
        return new Button(this.option, dim, this.min, this.max, this.interval, this.mode);
    }

    @Override
    public Option<Integer> getOption() {
        return this.option;
    }

    private static class Button extends ControlElement<Integer> {
        private static final int TRACK_WIDTH = 48;
        /** The thumb sticks out at both ends of the track. */
        private static final int TRACK_MARGIN = 4;

        private final AnimatedValue thumb = new AnimatedValue(Theme.SLIDER_TIME);
        private final ControlValueFormatter formatter;

        private final int min;
        private final int range;
        private final int interval;

        private boolean dragging;

        public Button(Option<Integer> option, Dim2i dim, int min, int max, int interval, ControlValueFormatter formatter) {
            super(option, dim);

            this.min = min;
            this.range = max - min;
            this.interval = interval;
            this.formatter = formatter;
        }

        private int getTrackX() {
            return this.getRight() - TRACK_WIDTH - 1;
        }

        @Override
        protected int getControlWidth() {
            return TRACK_WIDTH + 7 + this.getStringWidth(this.formatter.format(this.option.getValue()));
        }

        @Override
        public void render(PoseStack matrixStack, int mouseX, int mouseY, float delta) {
            super.render(matrixStack, mouseX, mouseY, delta);

            String label = this.formatter.format(this.option.getValue());
            this.font.drawShadow(matrixStack, label, this.getTrackX() - 6 - this.getStringWidth(label), this.getTextY(), this.getValueColor());

            boolean enabled = this.option.isAvailable();
            float progress = this.thumb.follow((double) (this.option.getValue() - this.min) / this.range);
            Theme.drawSlider(matrixStack, this.getTrackX(), this.dim.getCenterY(), TRACK_WIDTH, Mth.clamp(progress, 0.0F, 1.0F),
                    this.accent, enabled, enabled && (this.hovered || this.dragging));
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (this.option.isAvailable() && button == 0 && this.dim.containsCursor(mouseX, mouseY)
                    && mouseX >= this.getTrackX() - TRACK_MARGIN) {
                this.dragging = true;
                this.setValueFromMouse(mouseX);

                return true;
            }

            return false;
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            boolean wasDragging = this.dragging;
            this.dragging = false;

            return wasDragging;
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
            if (this.dragging && this.option.isAvailable()) {
                this.setValueFromMouse(mouseX);

                return true;
            }

            return false;
        }

        private void setValueFromMouse(double mouseX) {
            double position = Mth.clamp((mouseX - this.getTrackX()) / TRACK_WIDTH, 0.0D, 1.0D);
            int value = this.min + this.interval * (int) Math.round(position * this.range / this.interval);

            if (this.option.getValue() != value) {
                this.option.setValue(value);
            }
        }
    }
}
