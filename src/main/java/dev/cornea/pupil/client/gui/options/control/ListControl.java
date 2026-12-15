package dev.cornea.pupil.client.gui.options.control;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cornea.pupil.client.gui.options.Option;
import dev.cornea.pupil.client.util.Dim2i;
import org.apache.commons.lang3.Validate;

import java.util.List;

/**
 * Steps through a list of values that is only known at runtime. Clicking the left third of the value goes back, clicking
 * anywhere else goes forward. The option's value is the index in the list.
 */
public class ListControl implements Control<Integer> {
    private static final int VALUE_WIDTH = 90;

    private final Option<Integer> option;
    private final List<String> names;

    public ListControl(Option<Integer> option, List<String> names) {
        Validate.notEmpty(names, "The list must contain at least one item");

        this.option = option;
        this.names = names;
    }

    @Override
    public Option<Integer> getOption() {
        return this.option;
    }

    @Override
    public ControlElement<Integer> createElement(Dim2i dim) {
        return new ListControlElement(this.option, dim, this.names);
    }

    @Override
    public int getMaxWidth() {
        return VALUE_WIDTH + 12;
    }

    private static class ListControlElement extends ControlElement<Integer> {
        private final List<String> names;

        private ListControlElement(Option<Integer> option, Dim2i dim, List<String> names) {
            super(option, dim);

            this.names = names;
        }

        @Override
        public void render(PoseStack matrixStack, int mouseX, int mouseY, float delta) {
            super.render(matrixStack, mouseX, mouseY, delta);

            String name = this.names.get(this.option.getValue());
            int right = this.dim.getLimitX() - 6;
            int y = this.dim.getCenterY() - 4;

            if (this.hovered && this.option.isAvailable()) {
                int left = right - VALUE_WIDTH;

                this.drawString(matrixStack, "<", left, y, 0xFFFFFFFF);
                this.drawString(matrixStack, ">", right - this.getStringWidth(">"), y, 0xFFFFFFFF);
                this.drawString(matrixStack, name, left + (VALUE_WIDTH - this.getStringWidth(name)) / 2, y, 0xFFFFFFFF);
            } else {
                this.drawString(matrixStack, name, right - this.getStringWidth(name), y, 0xFFFFFFFF);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (!this.option.isAvailable() || button != 0 || !this.dim.containsCursor(mouseX, mouseY)) {
                return false;
            }

            int left = this.dim.getLimitX() - 6 - VALUE_WIDTH;
            boolean back = mouseX >= left && mouseX < left + VALUE_WIDTH / 3.0D;

            this.option.setValue(Math.floorMod(this.option.getValue() + (back ? -1 : 1), this.names.size()));
            this.playClickSound();

            return true;
        }
    }
}
