package ru.bix.maniac;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Pixel panels in the style of Minecraft menus, drawn with plain rectangles. */
final class Ui {
    static final int TEXT = 0xFF404040;
    static final int WHITE = 0xFFFFFFFF;
    static final int BLACK = 0xFF000000;

    static void panel(DrawContext context, int x, int y, int w, int h, boolean danger) {
        int base = danger ? 0xFFB83C3C : 0xFFC6C6C6;
        int light = danger ? 0xFFFF9090 : WHITE;
        int shade = danger ? 0xFF5E1616 : 0xFF555555;
        // Black outline with one-pixel rounded corners.
        context.fill(x + 1, y, x + w - 1, y + h, BLACK);
        context.fill(x, y + 1, x + w, y + h - 1, BLACK);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, base);
        // Bevel: light top and left, dark bottom and right.
        context.fill(x + 1, y + 1, x + w - 2, y + 2, light);
        context.fill(x + 1, y + 1, x + 2, y + h - 2, light);
        context.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, shade);
        context.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, shade);
    }

    static void slot(DrawContext context, int x, int y, int color) {
        context.fill(x, y, x + 18, y + 18, 0xFF373737);
        context.fill(x + 1, y + 1, x + 18, y + 18, WHITE);
        context.fill(x + 1, y + 1, x + 17, y + 17, color);
    }

    static void button(DrawContext context, TextRenderer font, int x, int y, String label, boolean enabled, boolean hovered) {
        context.fill(x, y, x + 18, y + 13, hovered && enabled ? WHITE : BLACK);
        context.fill(x + 1, y + 1, x + 17, y + 12, 0xFFAAAAAA);
        context.fill(x + 2, y + 2, x + 17, y + 12, 0xFF565656);
        context.fill(x + 2, y + 2, x + 16, y + 11, 0xFF6F6F6F);
        context.drawText(font, label, x + (18 - font.getWidth(label)) / 2 + 1, y + 3, enabled ? WHITE : 0xFFA0A0A0, true);
    }
}
