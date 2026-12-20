package com.vivet.speedrun.client.hud;

import com.vivet.speedrun.client.ui.BigText;
import com.vivet.speedrun.client.ui.Clip;
import com.vivet.speedrun.client.ui.Theme;
import com.vivet.speedrun.config.ConfigManager;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class HudCard {
    static final int WIDTH = 208;

    static final int MARGIN = 8;

    static final int PAD = Theme.PANEL_PAD;

    static final int GAP = 12;

    static final int ROW = 12;

    static final int ICON = 32;

    static final int CLOCK_SCALE = 3;

    static final int SHRUNK_PAD = 10;

    static final int SHRUNK_HEIGHT = SHRUNK_PAD + ICON + SHRUNK_PAD;

    static int topPad(float shrink) {
        return lerp(PAD, SHRUNK_PAD, settled(shrink));
    }

    static final long SHRINK_MS = 360L;

    private static final float PEAK_AT = 0.72F;

    private static final float OVER = 0.05F;

    static final int RADIUS = 8;

    private HudCard() {
    }

    private static boolean loaded;
    private static boolean shrunk;
    private static float from;
    private static long since;

    public static void toggle() {
        float now = shrink();
        shrunk = !shrunk;
        if (shrunk) {
            com.vivet.speedrun.client.Cues.hudShrink();
        } else {
            com.vivet.speedrun.client.Cues.hudOpen();
        }
        from = now;
        since = System.currentTimeMillis();
        ConfigManager.get().hudCompact = shrunk;
        ConfigManager.save();
    }

    static float shrink() {
        if (!loaded) {
            loaded = true;
            shrunk = ConfigManager.get().hudCompact;
            from = shrunk ? 1.0F : 0.0F;
        }
        float to = shrunk ? 1.0F : 0.0F;
        float t = Math.min(1.0F, (System.currentTimeMillis() - since) / (float) SHRINK_MS);
        if (t >= 1.0F) return to;

        float curve;
        if (t < PEAK_AT) {
            float p = 1.0F - t / PEAK_AT;
            curve = (1.0F - p * p * p) * (1.0F + OVER);
        } else {
            float p = 1.0F - (t - PEAK_AT) / (1.0F - PEAK_AT);
            curve = 1.0F + OVER * p * p;
        }
        return from + (to - from) * curve;
    }

    static boolean open() {
        shrink();
        return !shrunk;
    }

    private static final int[] SHADOW = {0x30, 0x22, 0x16, 0x0C};

    static int lerp(int a, int b, float t) {
        return Math.round(a + (b - a) * t);
    }

    private static final float BOUNCE = 3.0F;

    static int spring(int a, int b, float t) {
        if (t >= 0.0F && t <= 1.0F) return lerp(a, b, t);
        float past = t > 1.0F ? t - 1.0F : t;
        int end = t > 1.0F ? b : a;
        float pixels = past * (b - a);
        return Math.round(end + BOUNCE * (float) Math.tanh(pixels / BOUNCE));
    }

    static float settled(float shrink) {
        return Math.max(0.0F, Math.min(1.0F, shrink));
    }

    static int inner() {
        return WIDTH - PAD * 2;
    }

    static void begin(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                      int radius) {
        for (int i = SHADOW.length; i >= 1; i--) {
            Theme.roundedBox(graphics, x - i, y - i + 2, width + i * 2, height + i * 2, radius + i,
                    SHADOW[i - 1] << 24);
        }
        Theme.roundedBox(graphics, x, y, width, height, radius, Theme.PANEL);
        Theme.roundedBoxOutline(graphics, x, y, width, height, radius, Theme.BORDER);

        Clip.on(graphics, x + 1, y + 1, x + width - 1, y + height - 4);
    }

    static void end(GuiGraphicsExtractor graphics) {
        Clip.off(graphics);
    }

    static int textY(int top) {
        return Theme.textTop(top, ROW);
    }

    static Component bold(String text) {
        return Component.literal(text).withStyle(ChatFormatting.BOLD);
    }

    static Component bold(Component text) {
        return text.copy().withStyle(ChatFormatting.BOLD);
    }

    static int heading(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y) {
        graphics.text(font, bold(text), x, textY(y), Theme.TEXT);
        return y + ROW + 4;
    }

    static int clockWidth(Font font, String text) {
        return BigText.width(font, Component.literal(text.replaceAll("[0-9]", "0")), CLOCK_SCALE);
    }

    static void clock(GuiGraphicsExtractor graphics, Font font, String text, int x, int top, int color) {
        int y = top + (ICON - 7 * CLOCK_SCALE) / 2;
        BigText.draw(graphics, font, Component.literal(text), x, y, color, CLOCK_SCALE, 0);
    }

    static int countdownColor(int centisLeft) {
        for (int i = 1; i < RAMP_AT.length; i++) {
            if (centisLeft >= RAMP_AT[i]) {
                float t = (centisLeft - RAMP_AT[i]) / (float) (RAMP_AT[i - 1] - RAMP_AT[i]);
                return mix(RAMP[i], RAMP[i - 1], Math.min(1.0F, t));
            }
        }
        return RAMP[RAMP.length - 1];
    }

    private static final int[] RAMP_AT = {4500, 3000, 1500, 500};
    private static final int[] RAMP = {0xFF00FF00, 0xFFFFFF00, 0xFFFFA500, 0xFFFF0000};

    private static int mix(int from, int to, float t) {
        int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
        int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static String clockText(Font font, int centis) {
        String precise = com.vivet.speedrun.game.Time.formatPrecise(centis);
        if (clockWidth(font, precise) <= inner() - ICON - 12) return precise;
        return com.vivet.speedrun.game.Time.format(centis / 100);
    }

    static void bar(GuiGraphicsExtractor graphics, int x, int y, int width, float fraction, int color) {
        Theme.progressBar(graphics, x, y, width, BAR, fraction, color);
    }

    static final int BAR = 5;

    static String sentence(String text) {
        if (text == null || text.isEmpty()) return "";
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    static int readable(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int light = (r * 299 + g * 587 + b * 114) / 1000;
        if (light >= 120) return color | 0xFF000000;
        return Theme.withAlpha(Theme.mix(color | 0xFF000000, Theme.TEXT, 0.5F), 0xFF);
    }
}
