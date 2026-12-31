package ru.bix.maniac;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import ru.bix.maniac.mixin.HandledScreenAccessor;
import ru.bix.maniac.mixin.RecipeBookScreenAccessor;

/** Soundtrack menu beside the recipe book button of the survival inventory. */
final class MusicPanel {
    private static final int WIDTH = 96;
    private static final int HEIGHT = 34;

    private record Origin(int x, int y) {
        boolean contains(double mouseX, double mouseY) {
            return inside(mouseX, mouseY, x, y, WIDTH, HEIGHT);
        }
    }

    static void attach(Screen screen) {
        if (!(screen instanceof InventoryScreen inventory)) return;
        ScreenEvents.afterRender(screen).register((current, context, mouseX, mouseY, delta) ->
                draw(inventory, context, mouseX, mouseY));
        ScreenMouseEvents.allowMouseClick(screen).register((current, click) ->
                !onClick(inventory, click.x(), click.y(), click.button()));
        // A release over the panel must not count as "dropped outside the inventory".
        ScreenMouseEvents.allowMouseRelease(screen).register((current, click) ->
                !origin(inventory).contains(click.x(), click.y()));
    }

    /** Left of the inventory, level with the recipe book button. Below or above if there is no room. */
    private static Origin origin(InventoryScreen screen) {
        HandledScreenAccessor handled = (HandledScreenAccessor) screen;
        int x = handled.bix$x();
        int y = handled.bix$y();
        int width = handled.bix$backgroundWidth();
        int height = handled.bix$backgroundHeight();
        boolean bookOpen = ((RecipeBookScreenAccessor) screen).bix$recipeBook().isOpen();
        if (!bookOpen && x >= WIDTH + 4) return new Origin(x - WIDTH - 2, y + 53);
        int centered = x + (width - WIDTH) / 2;
        if (y + height + HEIGHT + 1 <= screen.height) return new Origin(centered, y + height + 1);
        return new Origin(centered, Math.max(0, y - HEIGHT - 1));
    }

    private static void draw(InventoryScreen screen, DrawContext context, int mouseX, int mouseY) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        Origin o = origin(screen);
        Ui.panel(context, o.x(), o.y(), WIDTH, HEIGHT, false);

        boolean playing = Music.isPlaying();
        String label = "♪ " + (playing ? Music.title() : "не в бою");
        int overflow = font.getWidth(label) - (WIDTH - 10);
        int shift = 0;
        if (overflow > 0) { // long names scroll back and forth
            int cycle = (int) (System.currentTimeMillis() / 40 % (2 * overflow + 60));
            shift = Math.clamp(Math.abs(cycle - overflow - 30) - 15, 0, overflow);
        }
        context.enableScissor(o.x() + 5, o.y() + 3, o.x() + WIDTH - 5, o.y() + 15);
        context.drawText(font, label, o.x() + 5 - shift, o.y() + 5, Ui.TEXT, false);
        context.disableScissor();

        int buttonY = o.y() + 17;
        int previousX = o.x() + 4;
        int nextX = o.x() + WIDTH - 22;
        Ui.button(context, font, previousX, buttonY, "<", playing, inside(mouseX, mouseY, previousX, buttonY, 18, 13));
        Ui.button(context, font, nextX, buttonY, ">", playing, inside(mouseX, mouseY, nextX, buttonY, 18, 13));
        if (playing) {
            String position = Music.position();
            context.drawText(font, position, o.x() + (WIDTH - font.getWidth(position)) / 2, buttonY + 3, Ui.TEXT, false);
        }
    }

    private static boolean onClick(InventoryScreen screen, double mouseX, double mouseY, int button) {
        Origin o = origin(screen);
        if (!o.contains(mouseX, mouseY)) return false;
        if (button == 0 && Music.isPlaying()) {
            int step = inside(mouseX, mouseY, o.x() + 4, o.y() + 17, 18, 13) ? -1
                    : inside(mouseX, mouseY, o.x() + WIDTH - 22, o.y() + 17, 18, 13) ? 1 : 0;
            if (step != 0) {
                Music.skip(step);
                Sfx.play("ui.button.click", 1f, 0.6f);
            }
        }
        return true; // clicks on the panel never reach the inventory
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
