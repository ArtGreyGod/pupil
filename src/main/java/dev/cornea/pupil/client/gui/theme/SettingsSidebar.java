/*
 * Part of Pupil, based on Sodium by CaffeineMC. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.gui.theme;

import dev.cornea.pupil.client.SodiumClientMod;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** The tabs on the left side of all settings screens. */
public class SettingsSidebar {
    public static final int WIDTH = 90;
    private static final int FIRST_TAB_Y = 34;
    private static final int TAB_HEIGHT = 20;
    private static final int TAB_SPACING = 22;

    private static String brand = "Pupil";
    /** Null for the version of Pupil. */
    private static String version;

    private final List<Tab> tabs = new ArrayList<>();

    /** Mods that bundle Pupil can show their own name above the tabs. */
    public static void setBrand(String brand, String version) {
        SettingsSidebar.brand = brand;
        SettingsSidebar.version = version;
    }

    public void addTab(String name, int accent, boolean selected, Runnable action) {
        this.tabs.add(new Tab(name, accent, selected, action));
    }

    public void render(PoseStack matrices, int height, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;

        Theme.rect(matrices, 0, 0, WIDTH, height, Theme.PANEL);
        font.drawShadow(matrices, brand, 8, 10, Theme.TEXT);

        String version = SettingsSidebar.version != null ? SettingsSidebar.version : SodiumClientMod.getVersion().split("\\+")[0];
        font.drawShadow(matrices, version, WIDTH - 8 - font.width(version), 10, 0xFF6E6E7D);

        double segment = (WIDTH - 16) / (double) this.tabs.size();

        for (int i = 0; i < this.tabs.size(); i++) {
            Tab tab = this.tabs.get(i);
            int y = FIRST_TAB_Y + i * TAB_SPACING;
            boolean hovered = this.getTabAt(mouseX, mouseY) == tab;

            Theme.rect(matrices, 8 + i * segment, 22, 8 + (i + 1) * segment, 24, tab.accent);

            if (tab.selected) {
                Theme.highlight(matrices, 0, y, WIDTH, y + TAB_HEIGHT, tab.accent, true);
            } else if (hovered) {
                Theme.rect(matrices, 0, y, WIDTH, y + TAB_HEIGHT, 0x20FFFFFF);
            }

            Theme.rect(matrices, 8, y + 7, 14, y + 13, tab.accent);
            font.drawShadow(matrices, Theme.trim(tab.name, WIDTH - 21), 19, y + 6, tab.selected || hovered ? Theme.TEXT : 0xFFBEBECD);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Tab tab = this.getTabAt(mouseX, mouseY);

        if (button != 0 || tab == null) {
            return false;
        }

        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        tab.action.run();

        return true;
    }

    private Tab getTabAt(double mouseX, double mouseY) {
        for (int i = 0; i < this.tabs.size(); i++) {
            int y = FIRST_TAB_Y + i * TAB_SPACING;

            if (mouseX >= 0 && mouseX < WIDTH && mouseY >= y && mouseY < y + TAB_HEIGHT) {
                return this.tabs.get(i);
            }
        }

        return null;
    }

    private static class Tab {
        private final String name;
        private final int accent;
        private final boolean selected;
        private final Runnable action;

        private Tab(String name, int accent, boolean selected, Runnable action) {
            this.name = name;
            this.accent = accent;
            this.selected = selected;
            this.action = action;
        }
    }
}
