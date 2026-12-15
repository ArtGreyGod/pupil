package dev.cornea.pupil.client.gui.options.storage;

public interface OptionStorage<T> {
    T getData();

    void save();
}
