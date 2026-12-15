package dev.cornea.pupil.client.gui.options.control;

import dev.cornea.pupil.client.gui.options.Option;
import dev.cornea.pupil.client.util.Dim2i;

public interface Control<T> {
    Option<T> getOption();

    ControlElement<T> createElement(Dim2i dim);

    int getMaxWidth();
}
