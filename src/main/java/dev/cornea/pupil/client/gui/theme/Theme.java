/*
 * Part of Pupil, based on Sodium by CaffeineMC. Licensed under the GNU Lesser General Public License v3.0.
 */
package dev.cornea.pupil.client.gui.theme;

import dev.cornea.glcore.gl.GlCoreContext;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.math.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL11C;

/** The colors and shapes that all settings screens are made of. Colors are ARGB. */
public final class Theme {
    public static final int GENERAL = 0xFF4AA8FF;
    public static final int QUALITY = 0xFFBE6EFF;
    public static final int PERFORMANCE = 0xFF46DC82;
    public static final int SHADERS = 0xFFFF963C;

    public static final int PANEL = 0xC80E0E16;
    public static final int PANEL_LIGHT = 0xAA0E0E16;
    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_DIM = 0xFFA0A0AF;
    private static final int TRACK = 0xFF3C3C4B;

    public static final int SWITCH_WIDTH = 20;
    public static final int SWITCH_HEIGHT = 10;
    /** How long switches and sliders take to move, in milliseconds. */
    public static final int SWITCH_TIME = 160;
    public static final int SLIDER_TIME = 110;

    private Theme() {
    }

    public static int withAlpha(int color, int alpha) {
        return color & 0xFFFFFF | alpha << 24;
    }

    public static int mix(int from, int to, float amount) {
        int result = 0;

        for (int shift = 0; shift < 32; shift += 8) {
            int a = from >>> shift & 0xFF;
            int b = to >>> shift & 0xFF;
            result |= Math.round(a + (b - a) * amount) << shift;
        }

        return result;
    }

    /** A lighter version of an accent color, that is readable as text. */
    public static int textColor(int accent) {
        return mix(accent, 0xFFFFFFFF, 0.35F);
    }

    public static void rect(PoseStack matrices, double x1, double y1, double x2, double y2, int color) {
        gradient(matrices, x1, y1, x2, y2, color, color);
    }

    /** Positions can be fractions, so that animations are smooth even if the GUI scale is high. */
    public static void gradient(PoseStack matrices, double x1, double y1, double x2, double y2, int left, int right) {
        Matrix4f matrix = matrices.last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();

        RenderSystem.enableBlend();
        RenderSystem.disableTexture();
        RenderSystem.disableAlphaTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.shadeModel(GL11.GL_SMOOTH);

        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        vertex(buffer, matrix, x2, y1, right);
        vertex(buffer, matrix, x1, y1, left);
        vertex(buffer, matrix, x1, y2, left);
        vertex(buffer, matrix, x2, y2, right);
        buffer.end();
        BufferUploader.end(buffer);

        RenderSystem.shadeModel(GL11.GL_FLAT);
        RenderSystem.enableAlphaTest();
        RenderSystem.enableTexture();
        RenderSystem.disableBlend();
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix, double x, double y, int color) {
        buffer.vertex(matrix, (float) x, (float) y, 0.0F)
                .color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24).endVertex();
    }

    /** The highlight of the row under the mouse, or of the selected one. */
    public static void highlight(PoseStack matrices, double x1, double y1, double x2, double y2, int accent, boolean strong) {
        gradient(matrices, x1, y1, x2, y2, withAlpha(accent, strong ? 130 : 60), withAlpha(accent, strong ? 45 : 25));
        rect(matrices, x1, y1, x1 + (strong ? 3 : 1), y2, accent);
    }

    /** @param progress 0 is off, 1 is on */
    public static void drawSwitch(PoseStack matrices, double x, double y, float progress, int accent, boolean enabled) {
        rect(matrices, x, y, x + SWITCH_WIDTH, y + SWITCH_HEIGHT, mix(TRACK, accent, enabled ? progress : progress * 0.3F));

        double knob = x + 1 + progress * (SWITCH_WIDTH - SWITCH_HEIGHT);
        rect(matrices, knob, y + 1, knob + SWITCH_HEIGHT - 2, y + SWITCH_HEIGHT - 1, enabled ? 0xFFFFFFFF : 0xFF808090);
    }

    /**
     * @param y the middle of the track
     * @param progress 0 is left, 1 is right
     */
    public static void drawSlider(PoseStack matrices, double x, double y, double width, float progress, int accent, boolean enabled, boolean active) {
        double thumb = x + progress * width;
        double size = active ? 5 : 4;

        rect(matrices, x, y - 1, x + width, y + 1, TRACK);
        rect(matrices, x, y - 1, thumb, y + 1, enabled ? accent : 0xFF606070);
        rect(matrices, thumb - 1.5D, y - size, thumb + 1.5D, y + size, enabled ? 0xFFFFFFFF : 0xFF808090);
    }

    /** @param accent the color of the button, or 0 for a neutral one */
    public static void drawButton(PoseStack matrices, int x, int y, int width, int height, int accent, boolean enabled, boolean hovered) {
        int color = accent == 0 || !enabled ? PANEL : mix(0xF0000000, withAlpha(accent, 0xF0), hovered ? 0.9F : 0.72F);

        rect(matrices, x, y, x + width, y + height, color);

        if (hovered && enabled && accent == 0) {
            rect(matrices, x, y, x + width, y + height, 0x30FFFFFF);
        }
    }

    public static void drawCenteredText(PoseStack matrices, String text, int centerX, int y, int color) {
        Font font = Minecraft.getInstance().font;
        font.drawShadow(matrices, text, centerX - font.width(text) / 2, y, color);
    }

    public static String trim(String text, int width) {
        Font font = Minecraft.getInstance().font;

        return font.width(text) <= width ? text : font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
    }

    /** A world stays visible behind the menu. */
    public static void drawBackdrop(Screen screen, PoseStack matrices) {
        if (Minecraft.getInstance().level == null) {
            gradient(matrices, 0, 0, screen.width, screen.height, 0xFF262C48, 0xFF4A2F58);
        } else {
            rect(matrices, 0, 0, screen.width, screen.height, 0x46000000);
        }
    }

    /** Only draws inside this rectangle until {@link #endScissor()}. */
    public static void beginScissor(int x1, int y1, int x2, int y2) {
        Window window = Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();

        GL11C.glEnable(GL11C.GL_SCISSOR_TEST);
        GlCoreContext.get().state().setCoreCapability(GL11C.GL_SCISSOR_TEST, true);
        GL11C.glScissor((int) (x1 * scale), (int) (window.getHeight() - y2 * scale),
                Math.max(0, (int) ((x2 - x1) * scale)), Math.max(0, (int) ((y2 - y1) * scale)));
    }

    public static void endScissor() {
        GL11C.glDisable(GL11C.GL_SCISSOR_TEST);
        GlCoreContext.get().state().setCoreCapability(GL11C.GL_SCISSOR_TEST, false);
    }

    /** Nothing if everything fits. */
    public static void drawScrollbar(PoseStack matrices, int x, int top, int bottom, double scroll, double maxScroll, int accent) {
        if (maxScroll <= 0) {
            return;
        }

        double height = bottom - top;
        double thumb = Math.max(16, height * height / (height + maxScroll));
        double y = top + (height - thumb) * scroll / maxScroll;

        rect(matrices, x, top, x + 2, bottom, 0x803C3C4B);
        rect(matrices, x, y, x + 2, y + thumb, accent);
    }
}
