package com.vivet.speedrun.client.ui;

import com.vivet.speedrun.VivetSpeedrun;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

public final class Wordmark {
    private static final Identifier LOGO =
            Identifier.fromNamespaceAndPath(VivetSpeedrun.MOD_ID, "textures/gui/wordmark.png");

    private static final Identifier SHINE =
            Identifier.fromNamespaceAndPath(VivetSpeedrun.MOD_ID, "textures/gui/wordmark_shine.png");

    private static final int W = 74;
    private static final int H = 26;

    private static final long GLOW_MS = 1400L;
    private static final long CYCLE_MS = 7000L;

    private static final float GLOW_PEAK = 0.4F;

    private static final int SHADOW = 0x111214;

    private Wordmark() {
    }

    public static int height() {
        return H;
    }

    public static int draw(GuiGraphicsExtractor graphics, int x, int y, float opacity) {
        graphics.blit(GuiPipeline.TEXTURED, LOGO, x, y, 0.0F, 0.0F, W, H, W, H,
                Theme.fade(0xFFFFFFFF, opacity));
        shine(graphics, x, y, opacity);
        return W;
    }

    public static int drawShadowed(GuiGraphicsExtractor graphics, int x, int y, float opacity) {
        graphics.blit(GuiPipeline.TEXTURED, SHINE, x + 2, y + 2, 0.0F, 0.0F, W, H, W, H,
                SHADOW | (Math.round(0x50 * opacity) << 24));
        graphics.blit(GuiPipeline.TEXTURED, SHINE, x + 1, y + 1, 0.0F, 0.0F, W, H, W, H,
                SHADOW | (Math.round(0xC0 * opacity) << 24));
        return draw(graphics, x, y, opacity);
    }

    private static void shine(GuiGraphicsExtractor graphics, int x, int y, float opacity) {
        glow(graphics, SHINE, x, y, W, H, opacity);
    }

    public static void glow(GuiGraphicsExtractor graphics, Identifier mask, int x, int y,
                            int width, int height, float opacity) {
        long at = System.currentTimeMillis() % CYCLE_MS;
        if (at >= GLOW_MS || opacity <= 0.0F) return;

        float t = at / (float) GLOW_MS;
        float strength = (float) Math.sin(Math.PI * t);
        strength = strength * strength;

        int alpha = Math.round(0xFF * GLOW_PEAK * strength * opacity);
        if (alpha <= 0) return;
        graphics.blit(GuiPipeline.TEXTURED, mask, x, y, 0.0F, 0.0F, width, height,
                width, height, 0x00FFFFFF | (alpha << 24));
    }
}
