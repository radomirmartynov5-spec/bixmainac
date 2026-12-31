package ru.bix.maniac;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.BlockPos;

/**
 * Three tools in hotbar slots 1–3 act as one. Nothing is faked for the server:
 * when a block is broken, the mod simply switches to the best of the three real tools.
 */
public final class SuperTool {
    private static final int SIZE = 3;

    private static boolean active;
    private static int source;
    private static int lastSlot;
    private static int missingTicks;

    public static boolean isActive() {
        return active;
    }

    /** True when the selected hotbar slot is one of the three super tool slots. */
    public static boolean isHolding() {
        MinecraftClient client = MinecraftClient.getInstance();
        return active && client.player != null && client.player.getInventory().getSelectedSlot() < SIZE;
    }

    static void reset() {
        active = false;
    }

    static void toggle(MinecraftClient client) {
        if (active) {
            dissolve(client, "Суперинструмент разобран");
            return;
        }
        PlayerInventory inventory = client.player.getInventory();
        int start = findRun(inventory);
        if (start < 0) {
            Toasts.add("Нужны 3 инструмента подряд с прочностью от 100", Items.IRON_PICKAXE, false);
            return;
        }
        if (start != 0) {
            for (int i = 0; i < SIZE; i++) swap(client, start + i, i);
        }
        source = start;
        active = true;
        missingTicks = 0;
        inventory.setSelectedSlot(0);
        lastSlot = 0;
        Sfx.play("block.anvil.use", 1.4f, 0.5f);
        Toasts.add("Суперинструмент собран", Items.NETHERITE_PICKAXE, false);
    }

    /** Prefers the run of three tools that contains the selected slot. */
    private static int findRun(PlayerInventory inventory) {
        int selected = inventory.getSelectedSlot();
        int first = -1;
        for (int start = 0; start <= 9 - SIZE; start++) {
            if (!ready(inventory.getStack(start)) || !ready(inventory.getStack(start + 1))
                    || !ready(inventory.getStack(start + 2))) continue;
            if (selected >= start && selected < start + SIZE) return start;
            if (first < 0) first = start;
        }
        return first;
    }

    private static boolean isTool(ItemStack stack) {
        return stack.isIn(ItemTags.PICKAXES) || stack.isIn(ItemTags.AXES)
                || stack.isIn(ItemTags.SHOVELS) || stack.isIn(ItemTags.HOES);
    }

    private static boolean ready(ItemStack stack) {
        return isTool(stack) && stack.getMaxDamage() - stack.getDamage() >= Monitor.LOW_DURABILITY;
    }

    private static void dissolve(MinecraftClient client, String message) {
        active = false;
        PlayerEntity player = client.player;
        PlayerInventory inventory = player.getInventory();
        boolean intact = isTool(inventory.getStack(0)) && isTool(inventory.getStack(1))
                && isTool(inventory.getStack(2));
        // Put everything back where it was: the same swaps in reverse order.
        if (source != 0 && intact && player.currentScreenHandler == player.playerScreenHandler) {
            for (int i = SIZE - 1; i >= 0; i--) swap(client, source + i, i);
        }
        Sfx.play("block.note_block.bass", 1f, 1f);
        Toasts.add(message, Items.IRON_PICKAXE, false);
    }

    private static void swap(MinecraftClient client, int from, int toHotbar) {
        PlayerEntity player = client.player;
        // In the inventory screen handler, hotbar slot n has the id 36 + n.
        client.interactionManager.clickSlot(player.playerScreenHandler.syncId, 36 + from, toHotbar,
                SlotActionType.SWAP, player);
    }

    /** Keys 2 and 3 also select the super tool. Runs before vanilla reads the keys. */
    static void beforeInput(MinecraftClient client) {
        if (!active || client.player == null) return;
        KeyBinding[] keys = client.options.hotbarKeys;
        boolean pressed = false;
        for (int i = 1; i < SIZE; i++) {
            while (keys[i].wasPressed()) pressed = true;
        }
        if (pressed) client.player.getInventory().setSelectedSlot(0);
    }

    static void tick(MinecraftClient client) {
        PlayerInventory inventory = client.player.getInventory();
        if (active) {
            boolean allTools = true;
            for (int i = 0; i < SIZE; i++) {
                ItemStack stack = inventory.getStack(i);
                if (!isTool(stack)) {
                    allTools = false;
                } else if (!ready(stack)) {
                    dissolve(client, "Прочность < 100: суперинструмент распался");
                    return;
                }
            }
            // Short grace period: the inventory is briefly empty after a portal or respawn.
            missingTicks = allTools ? 0 : missingTicks + 1;
            if (missingTicks > 5) {
                dissolve(client, "Суперинструмент разобран");
                return;
            }
            // Slots 2 and 3 belong to the super tool: the mouse wheel skips over them.
            int selected = inventory.getSelectedSlot();
            if (selected > 0 && selected < SIZE && selected != lastSlot) {
                inventory.setSelectedSlot(selected > lastSlot ? SIZE : 0);
            }
        }
        lastSlot = inventory.getSelectedSlot();
    }

    /** Called right before a block is mined. Returns true if the selected slot changed. */
    public static boolean pickBest(BlockPos pos) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!isHolding() || client.world == null) return false;
        PlayerInventory inventory = client.player.getInventory();
        BlockState state = client.world.getBlockState(pos);
        int selected = inventory.getSelectedSlot();
        int best = selected;
        for (int i = 0; i < SIZE; i++) {
            if (score(inventory.getStack(i), state) > score(inventory.getStack(best), state)) best = i;
        }
        if (best == selected) return false;
        inventory.setSelectedSlot(best);
        lastSlot = best;
        return true;
    }

    private static float score(ItemStack stack, BlockState state) {
        return (stack.isSuitableFor(state) ? 1000f : 0f) + stack.getMiningSpeedMultiplier(state);
    }
}
