package ru.bix.maniac;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Per-tick checks: supplies, durability, the opponent's gear and our own health. */
final class Monitor {
    static final int LOW_DURABILITY = 100;
    static final Item[] SUPPLY_ITEMS = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE};
    static final int[] SUPPLY_MIN = {1, 10, 8, 32};
    static final int[] supplies = new int[4];

    private static final boolean[] supplyWasLow = new boolean[4];
    private static final Set<Item> alarmedItems = new HashSet<>();
    private static final Set<String> enemyGear = new HashSet<>();
    private static boolean lowHealth;

    static void onCombatStart() {
        Arrays.fill(supplyWasLow, false);
        enemyGear.clear();
        lowHealth = false;
    }

    static void reset() {
        onCombatStart();
        alarmedItems.clear();
    }

    static void tick(MinecraftClient client) {
        checkDurability(client.player);
        if (!Combat.isActive()) return;
        checkSupplies(client.player);
        checkEnemies(client);
        checkHealth(client.player);
    }

    private static void checkSupplies(ClientPlayerEntity player) {
        PlayerInventory inventory = player.getInventory();
        Arrays.fill(supplies, 0);
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)) supplies[1] += stack.getCount();
            for (int kind = 0; kind < SUPPLY_ITEMS.length; kind++) {
                if (stack.isOf(SUPPLY_ITEMS[kind])) supplies[kind] += stack.getCount();
            }
        }
        boolean alarm = false;
        for (int kind = 0; kind < supplies.length; kind++) {
            boolean low = supplies[kind] < SUPPLY_MIN[kind];
            if (low && !supplyWasLow[kind]) alarm = true;
            supplyWasLow[kind] = low;
        }
        if (alarm) Sfx.play("block.bell.use", 1.4f, 1f);
    }

    static boolean isLow(ItemStack stack) {
        return stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() < LOW_DURABILITY;
    }

    static List<ItemStack> wornArmor(PlayerEntity player) {
        List<ItemStack> result = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getEquippedStack(slot);
            if (stack.isDamageable()) result.add(stack);
        }
        return result;
    }

    static List<ItemStack> hotbarTools(PlayerEntity player) {
        List<ItemStack> result = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isDamageable()) result.add(stack);
        }
        ItemStack offhand = player.getOffHandStack(); // shields
        if (offhand.isDamageable()) result.add(offhand);
        return result;
    }

    private static void checkDurability(ClientPlayerEntity player) {
        List<ItemStack> all = wornArmor(player);
        all.addAll(hotbarTools(player));
        Set<Item> low = new HashSet<>();
        for (ItemStack stack : all) {
            // Gold and wooden tools never had 100 durability, so they do not sound the alarm.
            if (isLow(stack) && stack.getMaxDamage() >= LOW_DURABILITY) low.add(stack.getItem());
        }
        if (!alarmedItems.containsAll(low)) Sfx.play("entity.item.break", 0.8f, 1f);
        alarmedItems.clear();
        alarmedItems.addAll(low);
    }

    private static void checkEnemies(MinecraftClient client) {
        for (PlayerEntity enemy : Combat.opponents(client)) {
            boolean mace = enemy.getMainHandStack().isOf(Items.MACE) || enemy.getOffHandStack().isOf(Items.MACE);
            boolean elytra = enemy.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
            watch(enemy.getUuid() + ":mace", mace, "Игрок использует булаву", Items.MACE, "block.anvil.land", 0.6f);
            watch(enemy.getUuid() + ":elytra", elytra, "Игрок надел элитры", Items.ELYTRA, "block.note_block.bell", 1f);
        }
    }

    private static void watch(String key, boolean present, String text, Item icon, String sound, float volume) {
        if (!present) {
            enemyGear.remove(key);
        } else if (enemyGear.add(key)) {
            Toasts.add(text, icon, false);
            Sfx.play(sound, 1f, volume);
        }
    }

    private static void checkHealth(ClientPlayerEntity player) {
        boolean low = !player.isDead() && player.getHealth() < player.getMaxHealth() / 2f;
        if (low && !lowHealth) {
            Toasts.add("ОТХИЛ/ЛИВ", Items.SPLASH_POTION, true);
            Sfx.play("block.note_block.pling", 2f, 1f);
            if (Config.get().autoHealPotion) selectHealPotion(player.getInventory());
        }
        lowHealth = low;
    }

    private static void selectHealPotion(PlayerInventory inventory) {
        for (Item kind : new Item[]{Items.SPLASH_POTION, Items.POTION, Items.LINGERING_POTION}) {
            for (int i = 0; i < 9; i++) {
                ItemStack stack = inventory.getStack(i);
                if (stack.isOf(kind) && isHealing(stack)) {
                    inventory.setSelectedSlot(i);
                    Toasts.add("ОТХИЛ/ЛИВ", stack, true);
                    return;
                }
            }
        }
    }

    private static boolean isHealing(ItemStack stack) {
        PotionContentsComponent potion = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (potion == null) return false;
        for (StatusEffectInstance effect : potion.getEffects()) {
            if (effect.getEffectType().matches(StatusEffects.INSTANT_HEALTH)) return true;
        }
        return false;
    }
}
