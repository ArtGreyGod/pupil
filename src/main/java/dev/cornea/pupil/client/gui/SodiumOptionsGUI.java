package dev.cornea.pupil.client.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cornea.pupil.client.gui.options.Option;
import dev.cornea.pupil.client.gui.options.OptionFlag;
import dev.cornea.pupil.client.gui.options.OptionGroup;
import dev.cornea.pupil.client.gui.options.OptionImpact;
import dev.cornea.pupil.client.gui.options.OptionPage;
import dev.cornea.pupil.client.gui.options.control.ControlElement;
import dev.cornea.pupil.client.gui.options.storage.OptionStorage;
import dev.cornea.pupil.client.gui.theme.SettingsSidebar;
import dev.cornea.pupil.client.gui.theme.Theme;
import dev.cornea.pupil.client.gui.widgets.FlatButtonWidget;
import dev.cornea.pupil.client.util.Dim2i;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

public class SodiumOptionsGUI extends Screen {
    private static final int MARGIN = 6;
    private static final int TOP = 24;
    private static final int ROW_HEIGHT = 16;
    private static final int GROUP_SPACING = 4;
    private static final int MIN_ROW_WIDTH = 212;
    private static final int MAX_ROW_WIDTH = 300;
    private static final int MIN_TOOLTIP_WIDTH = 90;
    private static final int MAX_TOOLTIP_WIDTH = 200;
    private static final int BUTTON_WIDTH = 44;

    private final List<OptionPage> pages = new ArrayList<>();
    private final List<ControlElement<?>> controls = new ArrayList<>();
    private final List<Dim2i> panels = new ArrayList<>();

    private final Screen prevScreen;

    private OptionPage currentPage;
    private SettingsSidebar sidebar;
    private FlatButtonWidget undoButton, applyButton, doneButton;

    private double scroll;
    private int contentHeight;

    public SodiumOptionsGUI(Screen prevScreen) {
        super(new TranslatableComponent("Pupil Options"));

        this.prevScreen = prevScreen;

        this.pages.add(SodiumGameOptionPages.general());
        this.pages.add(SodiumGameOptionPages.quality());
        this.pages.add(SodiumGameOptionPages.performance());

        this.currentPage = this.pages.get(0);
    }

    /** Pages without any options belong to other screens, which show the same tabs. */
    public List<OptionPage> getPages() {
        return Collections.unmodifiableList(this.pages);
    }

    public List<ControlElement<?>> getControls() {
        return Collections.unmodifiableList(this.controls);
    }

    /** The screen that is shown when the settings are closed. */
    public Screen getPreviousScreen() {
        return this.prevScreen;
    }

    public void setPage(OptionPage page) {
        this.currentPage = page;
        this.scroll = 0.0D;

        // Otherwise it's not on the screen yet
        if (this.minecraft != null) {
            this.rebuildGUI();
        }
    }

    @Override
    protected void init() {
        super.init();

        this.rebuildGUI();
    }

    private int getContentX() {
        return SettingsSidebar.WIDTH + MARGIN;
    }

    private int getContentWidth() {
        return this.width - this.getContentX() - MARGIN;
    }

    private boolean hasTooltipPanel() {
        return this.getContentWidth() >= MIN_ROW_WIDTH + MARGIN + MIN_TOOLTIP_WIDTH;
    }

    private int getRowWidth() {
        return this.hasTooltipPanel()
                ? Mth.clamp(this.getContentWidth() - MARGIN - MAX_TOOLTIP_WIDTH, MIN_ROW_WIDTH, MAX_ROW_WIDTH)
                : this.getContentWidth();
    }

    private int getBottom() {
        return this.height - 32;
    }

    private double getMaxScroll() {
        return Math.max(0, this.contentHeight - (this.getBottom() - TOP));
    }

    private void rebuildGUI() {
        this.controls.clear();
        this.panels.clear();
        this.children.clear();

        this.sidebar = new SettingsSidebar();

        for (OptionPage page : this.pages) {
            this.sidebar.addTab(page.getName(), page.getAccent(), this.currentPage == page, () -> this.setPage(page));
        }

        this.rebuildGUIOptions();

        int y = this.height - 26;
        int right = this.width - MARGIN;
        this.doneButton = new FlatButtonWidget(new Dim2i(right - BUTTON_WIDTH, y, BUTTON_WIDTH, 20), "Done", this.currentPage.getAccent(), this::onClose);
        this.applyButton = new FlatButtonWidget(new Dim2i(right - 2 * BUTTON_WIDTH - 4, y, BUTTON_WIDTH, 20), "Apply", 0, this::applyChanges);
        this.undoButton = new FlatButtonWidget(new Dim2i(right - 3 * BUTTON_WIDTH - 8, y, BUTTON_WIDTH, 20), "Undo", 0, this::undoChanges);

        this.children.add(this.undoButton);
        this.children.add(this.applyButton);
        this.children.add(this.doneButton);
    }

    private void rebuildGUIOptions() {
        int x = this.getContentX();
        int y = TOP;
        int width = this.getRowWidth();

        for (OptionGroup group : this.currentPage.getGroups()) {
            this.panels.add(new Dim2i(x, y, width, ROW_HEIGHT * group.getOptions().size()));

            for (Option<?> option : group.getOptions()) {
                ControlElement<?> element = option.getControl().createElement(new Dim2i(x, y, width, ROW_HEIGHT));
                element.setAccent(this.currentPage.getAccent());
                this.controls.add(element);

                y += ROW_HEIGHT;
            }

            y += GROUP_SPACING;
        }

        this.contentHeight = y - GROUP_SPACING - TOP;
        this.scroll = Mth.clamp(this.scroll, 0.0D, this.getMaxScroll());
    }

    @Override
    public void render(PoseStack matrixStack, int mouseX, int mouseY, float delta) {
        Theme.drawBackdrop(this, matrixStack);

        int accent = this.currentPage.getAccent();
        int x = this.getContentX();
        int bottom = this.getBottom();

        this.sidebar.render(matrixStack, this.height, mouseX, mouseY);
        this.font.drawShadow(matrixStack, this.currentPage.getName(), x, 10, accent);

        boolean hasChanges = this.hasPendingChanges();
        this.applyButton.setEnabled(hasChanges);
        this.undoButton.setVisible(hasChanges);
        this.undoButton.render(matrixStack, mouseX, mouseY, delta);
        this.applyButton.render(matrixStack, mouseX, mouseY, delta);
        this.doneButton.render(matrixStack, mouseX, mouseY, delta);

        // Outside of the list, nothing is hovered
        int listMouseY = this.isInList(mouseX, mouseY) ? mouseY + (int) this.scroll : -1;

        Theme.beginScissor(x, TOP, x + this.getRowWidth(), bottom);
        matrixStack.pushPose();
        matrixStack.translate(0.0D, -(int) this.scroll, 0.0D);

        for (Dim2i panel : this.panels) {
            Theme.rect(matrixStack, panel.getOriginX(), panel.getOriginY(), panel.getLimitX(), panel.getLimitY(), Theme.PANEL);
        }

        for (ControlElement<?> control : this.controls) {
            control.render(matrixStack, mouseX, listMouseY, delta);
        }

        matrixStack.popPose();
        Theme.endScissor();
        Theme.drawScrollbar(matrixStack, x + this.getRowWidth() + 2, TOP, bottom, this.scroll, this.getMaxScroll(), accent);

        this.controls.stream().filter(ControlElement::isHovered).findFirst()
                .ifPresent(control -> this.renderOptionTooltip(matrixStack, control.getOption(), mouseY));
    }

    private void renderOptionTooltip(PoseStack matrixStack, Option<?> option, int mouseY) {
        int padding = 6;
        int x = this.getContentX();
        int width = this.getContentWidth();

        if (this.hasTooltipPanel()) {
            x += this.getRowWidth() + MARGIN;
            width -= this.getRowWidth() + MARGIN;
        }

        List<FormattedText> lines = new ArrayList<>(this.font.split(new TextComponent(option.getName()), width - 2 * padding));
        int titleLines = lines.size();
        lines.addAll(this.font.split(option.getTooltip(), width - 2 * padding));

        OptionImpact impact = option.getImpact();

        if (impact != null) {
            lines.addAll(this.font.split(new TextComponent(ChatFormatting.GRAY + "Impact: " + impact.toDisplayString()), width - 2 * padding));
        }

        int height = lines.size() * 9 + 2 * padding + 4;
        int y = TOP;

        if (!this.hasTooltipPanel()) {
            // There's no room next to the options, so cover the half that the mouse isn't in.
            y = mouseY > (TOP + this.getBottom()) / 2 ? TOP : this.getBottom() - height;
            Theme.rect(matrixStack, x, y, x + width, y + height, 0xF00E0E16);
        } else {
            Theme.rect(matrixStack, x, y, x + width, y + height, Theme.PANEL);
        }

        Theme.rect(matrixStack, x, y, x + width, y + 2, this.currentPage.getAccent());

        for (int i = 0; i < lines.size(); i++) {
            boolean title = i < titleLines;
            this.font.drawShadow(matrixStack, lines.get(i), x + padding, y + padding + 1 + i * 9 + (title ? 0 : 3), title ? Theme.TEXT : 0xFFC8C8D4);
        }
    }

    private boolean isInList(double mouseX, double mouseY) {
        return mouseX >= this.getContentX() && mouseX < this.getContentX() + this.getRowWidth() && mouseY >= TOP && mouseY < this.getBottom();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.sidebar.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        if (this.isInList(mouseX, mouseY)) {
            for (ControlElement<?> control : this.controls) {
                if (control.mouseClicked(mouseX, mouseY + (int) this.scroll, button)) {
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.controls.forEach(control -> control.mouseReleased(mouseX, mouseY, button));

        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        for (ControlElement<?> control : this.controls) {
            if (control.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)) {
                return true;
            }
        }

        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        this.scroll = Mth.clamp(this.scroll - amount * ROW_HEIGHT, 0.0D, this.getMaxScroll());

        return true;
    }

    private Stream<Option<?>> getAllOptions() {
        return this.pages.stream()
                .flatMap(s -> s.getOptions().stream());
    }

    public boolean hasPendingChanges() {
        return this.getAllOptions().anyMatch(Option::hasChanged);
    }

    public void applyChanges() {
        final HashSet<OptionStorage<?>> dirtyStorages = new HashSet<>();
        final EnumSet<OptionFlag> flags = EnumSet.noneOf(OptionFlag.class);

        this.getAllOptions().forEach((option -> {
            if (!option.hasChanged()) {
                return;
            }

            option.applyChanges();

            flags.addAll(option.getFlags());
            dirtyStorages.add(option.getStorage());
        }));

        Minecraft client = Minecraft.getInstance();

        if (flags.contains(OptionFlag.REQUIRES_RENDERER_RELOAD)) {
            client.levelRenderer.allChanged();
        }

        if (flags.contains(OptionFlag.REQUIRES_ASSET_RELOAD)) {
            client.updateMaxMipLevel(client.options.mipmapLevels);
            client.delayTextureReload();
        }

        for (OptionStorage<?> storage : dirtyStorages) {
            storage.save();
        }
    }

    private void undoChanges() {
        this.getAllOptions()
                .forEach(Option::reset);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_P && (modifiers & GLFW.GLFW_MOD_SHIFT) != 0) {
            Minecraft.getInstance().setScreen(new VideoSettingsScreen(this.prevScreen, Minecraft.getInstance().options));

            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Saves the changes, too. */
    @Override
    public void onClose() {
        this.applyChanges();
        this.minecraft.setScreen(this.prevScreen);
    }
}
