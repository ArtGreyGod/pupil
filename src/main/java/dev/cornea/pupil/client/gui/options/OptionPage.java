package dev.cornea.pupil.client.gui.options;

import com.google.common.collect.ImmutableList;

public class OptionPage {
    private final String name;
    private final int accent;
    private final ImmutableList<OptionGroup> groups;
    private final ImmutableList<Option<?>> options;

    /** @param accent the color of the page */
    public OptionPage(String name, int accent, ImmutableList<OptionGroup> groups) {
        this.name = name;
        this.accent = accent;
        this.groups = groups;

        ImmutableList.Builder<Option<?>> builder = ImmutableList.builder();

        for (OptionGroup group : groups) {
            builder.addAll(group.getOptions());
        }

        this.options = builder.build();
    }

    public ImmutableList<OptionGroup> getGroups() {
        return this.groups;
    }

    public ImmutableList<Option<?>> getOptions() {
        return this.options;
    }

    public String getName() {
        return this.name;
    }

    public int getAccent() {
        return this.accent;
    }

}
