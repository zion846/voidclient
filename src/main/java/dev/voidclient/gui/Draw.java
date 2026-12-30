package dev.voidclient.gui;

import net.minecraft.client.gui.DrawContext;

public final class Draw {
    private Draw() {
    }

    /** ARGB from RGB and an opacity 0..1. */
    public static int alpha(int rgb, float opacity) {
        int a = Math.round(Math.max(0.0F, Math.min(1.0F, opacity)) * 255.0F);
        return a << 24 | (rgb & 0xFFFFFF);
    }

    public static int mix(int from, int to, float t) {
        float k = Math.max(0.0F, Math.min(1.0F, t));
        int r = Math.round((from >> 16 & 255) + ((to >> 16 & 255) - (from >> 16 & 255)) * k);
        int g = Math.round((from >> 8 & 255) + ((to >> 8 & 255) - (from >> 8 & 255)) * k);
        int b = Math.round((from & 255) + ((to & 255) - (from & 255)) * k);
        return r << 16 | g << 8 | b;
    }

    /** Corners are built from one-pixel rows, so no custom shader or texture is needed. */
    public static void roundRect(DrawContext context, int x, int y, int width, int height, int radius, int argb) {
        if (width <= 0 || height <= 0 || argb >>> 24 == 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        context.fill(x, y + r, x + width, y + height - r, argb);
        for (int row = 0; row < r; row++) {
            double dy = r - row - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            context.fill(x + inset, y + row, x + width - inset, y + row + 1, argb);
            context.fill(x + inset, y + height - row - 1, x + width - inset, y + height - row, argb);
        }
    }

    public static void outline(DrawContext context, int x, int y, int width, int height, int argb) {
        context.fill(x, y, x + width, y + 1, argb);
        context.fill(x, y + height - 1, x + width, y + height, argb);
        context.fill(x, y + 1, x + 1, y + height - 1, argb);
        context.fill(x + width - 1, y + 1, x + width, y + height - 1, argb);
    }
}
