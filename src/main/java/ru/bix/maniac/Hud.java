package ru.bix.maniac;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

import java.util.List;

final class Hud {
    private static final Identifier SKULL = BixManiacClient.id("textures/gui/skull.png");
    private static final Identifier HAND = BixManiacClient.id("textures/gui/hand.png");
    private static final int RED = 0xFFD00000;
    private static final int DARK_RED = 0xFF700000;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_ALARM = 0xFFFF5555;

    static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        TextRenderer font = client.textRenderer;
        boolean blink = System.currentTimeMillis() / 250 % 2 == 0;

        if (SuperTool.isActive()) superTool(context, player, width, height);
        durability(context, font, player, width, height, blink);

        int top = belowVanillaEffects(player);
        if (Combat.isActive()) {
            top = supplies(context, font, width, top, blink) + 2;
            if (Config.get().enemyEffects) enemyEffects(context, client, font);
        }
        toasts(context, font, width, top);
        fall(context, font, width, height, blink);
    }

    /** Vanilla draws our own effect icons in the top right corner, so we start below them. */
    private static int belowVanillaEffects(ClientPlayerEntity player) {
        int y = 3;
        for (StatusEffectInstance effect : player.getStatusEffects()) {
            if (!effect.shouldShowIcon()) continue;
            y = Math.max(y, effect.getEffectType().value().isBeneficial() ? 28 : 54);
        }
        return y;
    }

    private static int supplies(DrawContext context, TextRenderer font, int width, int y, boolean blink) {
        int w = 94;
        int h = 38;
        int x = width - w - 3;
        Ui.panel(context, x, y, w, h, false);
        for (int i = 0; i < Monitor.SUPPLY_ITEMS.length; i++) {
            int slotX = x + 5 + i * 22;
            boolean low = Monitor.supplies[i] < Monitor.SUPPLY_MIN[i];
            Ui.slot(context, slotX, y + 4, low && blink ? SLOT_ALARM : SLOT);
            context.drawItem(new ItemStack(Monitor.SUPPLY_ITEMS[i]), slotX + 1, y + 5);
            String count = String.valueOf(Monitor.supplies[i]);
            int color = !low ? Ui.TEXT : blink ? RED : DARK_RED;
            context.drawText(font, count, slotX + 9 - font.getWidth(count) / 2, y + 26, color, false);
        }
        return y + h;
    }

    private static void toasts(DrawContext context, TextRenderer font, int width, int y) {
        for (Toasts.Toast toast : Toasts.visible()) {
            int w = Math.max(94, font.getWidth(toast.text()) + 32);
            int x = width - w - 3;
            Ui.panel(context, x, y, w, 24, toast.danger());
            context.drawItem(toast.icon(), x + 5, y + 4);
            context.drawText(font, toast.text(), x + 25, y + 8, toast.danger() ? Ui.WHITE : Ui.TEXT, toast.danger());
            y += 26;
        }
    }

    private static void durability(DrawContext context, TextRenderer font, ClientPlayerEntity player,
                                   int width, int height, boolean blink) {
        List<ItemStack> armor = Monitor.wornArmor(player);
        List<ItemStack> tools = Monitor.hotbarTools(player);
        if (armor.isEmpty() && tools.isEmpty()) return;
        int columns = (armor.isEmpty() ? 0 : 1) + (tools.isEmpty() ? 0 : 1);
        int rows = Math.max(armor.size(), tools.size());
        int w = columns * 47 + 5;
        int h = rows * 18 + 8;
        int x = width - w - 2;
        int y = height - h - 2;
        Ui.panel(context, x, y, w, h, false);
        int columnX = x + 4;
        for (List<ItemStack> column : List.of(armor, tools)) {
            if (column.isEmpty()) continue;
            for (int row = 0; row < column.size(); row++) {
                ItemStack stack = column.get(row);
                int rowY = y + 4 + row * 18;
                boolean low = Monitor.isLow(stack);
                Ui.slot(context, columnX, rowY, low && blink ? SLOT_ALARM : SLOT);
                context.drawItem(stack, columnX + 1, rowY + 1);
                int color = !low ? Ui.TEXT : blink ? RED : DARK_RED;
                String left = String.valueOf(stack.getMaxDamage() - stack.getDamage());
                context.drawText(font, left, columnX + 21, rowY + 5, color, false);
            }
            columnX += 47;
        }
    }

    private static void enemyEffects(DrawContext context, MinecraftClient client, TextRenderer font) {
        List<PlayerEntity> opponents = Combat.opponents(client);
        if (opponents.isEmpty()) return;
        PlayerEntity enemy = opponents.getLast();
        List<RegistryEntry<StatusEffect>> effects = EnemyEffects.of(enemy);
        if (effects.isEmpty()) return;

        String title = enemy.getName().getString();
        int textWidth = font.getWidth(title);
        for (RegistryEntry<StatusEffect> effect : effects) {
            textWidth = Math.max(textWidth, 22 + font.getWidth(effect.value().getName()));
        }
        Ui.panel(context, 3, 3, textWidth + 10, 20 + effects.size() * 20, false);
        context.drawText(font, title, 8, 8, Ui.TEXT, false);
        int y = 19;
        for (RegistryEntry<StatusEffect> effect : effects) {
            Identifier id = Registries.STATUS_EFFECT.getId(effect.value());
            if (id != null) {
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED,
                        Identifier.of(id.getNamespace(), "mob_effect/" + id.getPath()), 7, y, 18, 18);
            }
            context.drawText(font, effect.value().getName(), 29, y + 5, Ui.TEXT, false);
            y += 20;
        }
    }

    private static void fall(DrawContext context, TextRenderer font, int width, int height, boolean blink) {
        if (!FallWarning.showNumber && !FallWarning.showSkull) return;
        int center = width / 2;
        if (FallWarning.showSkull && blink) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, SKULL, center - 16, height - 98, 0f, 0f,
                    32, 32, 32, 32, 0xFFFF3030);
        }
        String text = FallWarning.intoVoid ? "Падение в бездну" : "Высота падения: " + blocks(FallWarning.height);
        context.drawCenteredTextWithShadow(font, text, center, height - 110,
                FallWarning.showSkull ? 0xFFFF5555 : Ui.WHITE);
    }

    /** Russian plural: 1 блок, 2 блока, 5 блоков. */
    private static String blocks(double height) {
        int n = (int) Math.round(height);
        int last = n % 10;
        int lastTwo = n % 100;
        String word = lastTwo >= 11 && lastTwo <= 14 ? "блоков"
                : last == 1 ? "блок"
                : last >= 2 && last <= 4 ? "блока" : "блоков";
        return n + " " + word;
    }

    /** Hotbar slots 1–3 become one wide slot with a hand. */
    private static void superTool(DrawContext context, ClientPlayerEntity player, int width, int height) {
        context.createNewRootLayer();
        int selected = player.getInventory().getSelectedSlot();
        int x = width / 2 - 90;
        int y = height - 21;
        int w = selected == 3 ? 58 : 60; // do not cut into the selection frame of slot 4
        context.fill(x, y, x + w, y + 20, 0xFF373737);
        context.fill(x + 1, y + 1, x + w, y + 20, Ui.WHITE);
        context.fill(x + 1, y + 1, x + w - 1, y + 19, SLOT);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, HAND, x + 22, y, 0f, 0f, 16, 16, 16, 16);
        for (int i = 0; i < 3; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isDamageable()) continue;
            float left = (float) (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
            int color = left > 0.5f ? 0xFF3CD13C : left > 0.2f ? 0xFFE8C53A : 0xFFE0402F;
            int barX = x + 3 + i * 20;
            context.fill(barX, y + 16, barX + 14, y + 18, Ui.BLACK);
            context.fill(barX, y + 16, barX + Math.round(14 * left), y + 17, color);
        }
        if (selected < 3) {
            context.drawStrokedRectangle(x - 2, y - 2, 64, 23, Ui.WHITE);
            context.drawStrokedRectangle(x - 1, y - 1, 62, 21, Ui.WHITE);
        }
    }
}
